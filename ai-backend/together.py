from flask import Flask, Response, request, jsonify
from flask_cors import CORS
import cv2
import numpy as np
import time
import requests
import json
import re
import os
import sys
import threading

# Suppress TensorFlow warnings
os.environ['TF_CPP_MIN_LOG_LEVEL'] = '3'
os.environ['TF_ENABLE_ONEDNN_OPTS'] = '0'

# Add EmotiEffLib to path
EMOTIEFF_PATH = os.path.join(os.path.dirname(os.path.dirname(__file__)), 'EmotiEffLib-main')
if EMOTIEFF_PATH not in sys.path:
    sys.path.insert(0, EMOTIEFF_PATH)

app = Flask(__name__, static_folder=None)
app.config['MAX_CONTENT_LENGTH'] = 16 * 1024

# Camera lock for thread safety
camera_lock = threading.Lock()
cam = None

# Load ONNX model directly (avoid TensorFlow)
model_loaded = False
onnx_session = None
EMOTION_LABELS = ['Anger', 'Contempt', 'Disgust', 'Fear', 'Happy', 'Neutral', 'Sad', 'Surprise']

try:
    import onnxruntime as ort
    ONNX_MODEL_PATH = os.path.join(EMOTIEFF_PATH, 'models', 'affectnet_emotions', 'onnx', 'enet_b0_8_best_vgaf.onnx')
    
    if False and os.path.exists(ONNX_MODEL_PATH):  # Historical inference is retired
        onnx_session = ort.InferenceSession(ONNX_MODEL_PATH, providers=['CPUExecutionProvider'])
        model_loaded = True
        print("✅ ONNX Emotion Detection loaded successfully!")
    else:
        print(f"⚠️ ONNX model not found at: {ONNX_MODEL_PATH}")
except Exception as e:
    print(f"⚠️ ONNX Runtime not available: {e}")
    model_loaded = False

def predict_emotion_onnx(face_img):
    """Predict emotion using ONNX model directly"""
    if onnx_session is None:
        return "Neutral", 0.5
    
    try:
        # Preprocess: resize to 224x224, normalize
        img = cv2.resize(face_img, (224, 224))
        img = cv2.cvtColor(img, cv2.COLOR_BGR2RGB)
        img = img.astype(np.float32) / 255.0
        # Normalize with ImageNet stats
        mean = np.array([0.485, 0.456, 0.406])
        std = np.array([0.229, 0.224, 0.225])
        img = (img - mean) / std
        # NCHW format
        img = np.transpose(img, (2, 0, 1))
        img = np.expand_dims(img, axis=0).astype(np.float32)
        
        # Run inference
        input_name = onnx_session.get_inputs()[0].name
        outputs = onnx_session.run(None, {input_name: img})
        probs = outputs[0][0]
        
        # Softmax
        probs = np.exp(probs) / np.sum(np.exp(probs))
        emotion_idx = np.argmax(probs)
        confidence = float(probs[emotion_idx])
        
        return EMOTION_LABELS[emotion_idx], confidence
    except Exception as e:
        print(f"Prediction error: {e}")
        return "Neutral", 0.5

# Load OpenCV face cascade
face_cascade = None
try:
    face_cascade = cv2.CascadeClassifier(cv2.data.haarcascades + 'haarcascade_frontalface_default.xml')
    print("✅ OpenCV Face Detection loaded")
except Exception as e:
    print(f"⚠️ OpenCV Face Detection not available: {e}")

# Emotion state
max_emotion = "Neutral"
emotion_confidence = 0.5
emotion_history = []
cached_box = None

# OpenRouter API Configuration
OPENROUTER_API_KEY = ''  # Legacy provider disabled
OPENROUTER_API_URL = "https://openrouter.ai/api/v1/chat/completions"
OPENROUTER_MODEL = "google/gemini-2.0-flash-001"

def get_camera():
    """Get or initialize camera"""
    global cam
    with camera_lock:
        if cam is None or not cam.isOpened():
            # Try multiple camera indices
            for idx in [0, 1, 2]:
                cam = cv2.VideoCapture(idx)
                if cam.isOpened():
                    cam.set(cv2.CAP_PROP_FRAME_WIDTH, 640)
                    cam.set(cv2.CAP_PROP_FRAME_HEIGHT, 480)
                    cam.set(cv2.CAP_PROP_FPS, 30)
                    print(f"✅ Camera opened on index {idx}")
                    break
            else:
                print("⚠️ Could not open any camera")
        return cam

def call_openrouter(messages, max_tokens=1000):
    """Legacy arbitrary prompts are never transmitted, even with credentials."""
    return "Legacy AI disabled: credentials are not used; use the authenticated synthetic Java demo."

def detect_faces(frame):
    """Detect faces using OpenCV cascade"""
    if face_cascade is None:
        return []
    
    try:
        gray = cv2.cvtColor(frame, cv2.COLOR_BGR2GRAY)
        faces = face_cascade.detectMultiScale(
            gray, 
            scaleFactor=1.1, 
            minNeighbors=5, 
            minSize=(60, 60)
        )
        return faces
    except:
        return []

def detect_emotion_emotieff(face_img):
    """Detect emotion using ONNX model directly"""
    if not model_loaded:
        return "Neutral", 0.5
    
    try:
        emotion, confidence = predict_emotion_onnx(face_img)
        
        # Map emotion names to our standard names
        emotion_map = {
            'Anger': 'Angry',
            'Contempt': 'Contempt',
            'Disgust': 'Disgust',
            'Fear': 'Fear',
            'Happy': 'Happy',
            'Neutral': 'Neutral',
            'Sad': 'Sad',
            'Surprise': 'Surprise'
        }
        
        return emotion_map.get(emotion, emotion), confidence
    except Exception as e:
        print(f"Emotion detection error: {e}")
        return "Neutral", 0.5

def detection():
    """Generator function for video streaming with emotion detection"""
    global max_emotion, emotion_confidence, emotion_history, cached_box
    
    camera = get_camera()
    frame_count = 0
    
    while True:
        with camera_lock:
            if camera is None or not camera.isOpened():
                # Return a placeholder frame
                placeholder = np.zeros((480, 640, 3), dtype=np.uint8)
                cv2.putText(placeholder, "Camera initializing...", (150, 240), 
                           cv2.FONT_HERSHEY_SIMPLEX, 1, (255, 255, 255), 2)
                ret, buffer = cv2.imencode('.jpg', placeholder)
                yield (b'--frame\r\n'
                       b'Content-Type: image/jpeg\r\n\r\n' + buffer.tobytes() + b'\r\n')
                time.sleep(0.5)
                camera = get_camera()
                continue
            
            ret, frame = camera.read()
        
        if not ret or frame is None:
            time.sleep(0.1)
            continue

        frame_count += 1
        display_frame = frame.copy()
        
        # Detect faces and run emotion recognition every 10 frames
        if frame_count % 10 == 0:
            faces = detect_faces(frame)
            
            if len(faces) > 0:
                # Get the largest face
                x, y, w, h = max(faces, key=lambda f: f[2] * f[3])
                cached_box = (x, y, w, h)
                
                if model_loaded:
                    # Extract face region with padding
                    padding = 20
                    y1 = max(0, y - padding)
                    y2 = min(frame.shape[0], y + h + padding)
                    x1 = max(0, x - padding)
                    x2 = min(frame.shape[1], x + w + padding)
                    
                    face_img = frame[y1:y2, x1:x2]
                    
                    if face_img.size > 0:
                        emotion, confidence = detect_emotion_emotieff(face_img)
                        max_emotion = emotion
                        emotion_confidence = confidence
                        
                        # Store in history
                        emotion_history.append({
                            'emotion': max_emotion,
                            'confidence': confidence,
                            'timestamp': time.time()
                        })
                        if len(emotion_history) > 50:
                            emotion_history.pop(0)
            else:
                cached_box = None
        
        # Draw on frame using cached detection results
        if cached_box:
            x, y, w, h = cached_box
            
            # Draw rectangle around face - purple color
            cv2.rectangle(display_frame, (x, y), (x+w, y+h), (138, 43, 226), 2)
            
            # Draw emotion label
            label = f"{max_emotion}: {emotion_confidence*100:.0f}%"
            
            # Label background
            label_size = cv2.getTextSize(label, cv2.FONT_HERSHEY_SIMPLEX, 0.7, 2)[0]
            cv2.rectangle(display_frame, (x, y-30), (x + label_size[0] + 10, y), (138, 43, 226), -1)
            cv2.putText(display_frame, label, (x+5, y-8), cv2.FONT_HERSHEY_SIMPLEX, 0.7, (255, 255, 255), 2)
            
            # Confidence bar
            bar_width = int(w * emotion_confidence)
            cv2.rectangle(display_frame, (x, y+h+5), (x + bar_width, y+h+12), (0, 255, 0), -1)
            cv2.rectangle(display_frame, (x, y+h+5), (x + w, y+h+12), (100, 100, 100), 1)
        
        # Status indicator
        if model_loaded:
            status = f"EmotiEffLib Active | {max_emotion}"
            color = (0, 255, 0)
        else:
            status = "Face Detection Only"
            color = (0, 255, 255)
        
        cv2.putText(display_frame, status, (10, 25), cv2.FONT_HERSHEY_SIMPLEX, 0.6, color, 2)

        # Encode and yield frame
        ret, buffer = cv2.imencode('.jpg', display_frame, [cv2.IMWRITE_JPEG_QUALITY, 85])
        if ret:
            yield (b'--frame\r\n'
                   b'Content-Type: image/jpeg\r\n\r\n' + buffer.tobytes() + b'\r\n')
        
        time.sleep(0.033)  # ~30 FPS

def get_system_prompt(current_mood):
    """Get appropriate system prompt based on detected emotion"""
    base_prompt = """You are Serenity, a compassionate Mental Health Assistant. Your role is to:
- Provide emotional support and therapeutic conversations
- Listen with empathy and validate feelings
- Offer practical coping strategies and wellness tips
- Encourage healthy habits and medication adherence
- Never provide medical diagnoses or replace professional help
- ONLY answer questions related to mental health, wellness, emotions, and wellbeing
- If asked about non-health topics (like coding, math, history, etc.), politely say: "I'm Serenity, your mental health companion. I'm here to support your emotional wellbeing. Is there something about your mental health or feelings you'd like to discuss?"

Guidelines:
- Keep responses concise (60-100 words)
- Be warm and caring
- Avoid using asterisks or special formatting
- Be conversational and human-like
- Stay focused on mental health and wellness topics only"""

    mood_specific = {
        'Happy': "\n\nThe user is happy. Celebrate their positive mood!",
        'Sad': "\n\nThe user seems sad. Approach with extra empathy and offer comfort.",
        'Angry': "\n\nThe user seems frustrated. Stay calm and acknowledge their feelings.",
        'Fear': "\n\nThe user seems anxious. Provide reassurance and calming techniques.",
        'Surprise': "\n\nThe user seems surprised. Engage curiously.",
        'Disgust': "\n\nThe user seems uncomfortable. Approach with understanding.",
        'Neutral': "\n\nThe user is calm. Check in on their overall wellbeing.",
        'Contempt': "\n\nThe user seems dismissive. Stay patient and non-judgmental.",
    }
    
    return base_prompt + mood_specific.get(current_mood, mood_specific['Neutral'])

def clean_text(text):
    """Clean the response text"""
    text = text.replace('*', '').replace('_', '')
    text = re.sub(r'\n{3,}', '\n\n', text)
    text = re.sub(r' +', ' ', text)
    return text.strip()

def bot_answer(question, current_mood, conversation_history=None):
    """Generate bot response using OpenRouter"""
    system_prompt = get_system_prompt(current_mood)
    
    messages = [{"role": "system", "content": system_prompt}]
    
    if conversation_history:
        for msg in conversation_history[-10:]:
            messages.append({
                "role": msg.get('role', 'user'),
                "content": msg.get('content', '')
            })
    
    messages.append({"role": "user", "content": question})
    
    response = call_openrouter(messages)
    return clean_text(response)

# Explicit local-only public status and retired historical routes.
@app.route('/')
def index():
    return jsonify({'status': 'Local AI engineering demo', 'emotion_model': 'disabled', 'camera': False})

@app.route('/health', methods=['GET'])
def health_check():
    return jsonify({'status': 'healthy', 'model_loaded': False, 'model_type': 'disabled', 'camera_available': False})

@app.route('/video')
def video():
    return jsonify({'error': 'Camera streaming disabled'}), 410

@app.route('/emotion', methods=['GET'])
def get_emotion():
    return jsonify({'error': 'Emotion inference disabled'}), 410

@app.route('/chat', methods=['POST'])
def chat():
    return jsonify({'error': 'Use authenticated synthetic Java relay'}), 410

@app.route('/motivation', methods=['POST'])
def get_motivation():
    return jsonify({'error': 'Use authenticated synthetic Java relay'}), 410

@app.route('/analyze-text', methods=['POST'])
def analyze_text():
    return jsonify({'error': 'Personal text analysis disabled'}), 410

if __name__ == '__main__':
    print("\n" + "="*50)
    print("🚀 Starting Adhesion AI Backend with EmotiEffLib...")
    print(f"📸 Emotion Detection: {'✅ EmotiEffLib Active' if model_loaded else '❌ Face Detection Only'}")
    print("="*50 + "\n")
    app.run(host=os.environ.get('AI_HOST', '127.0.0.1'), port=int(os.environ.get('AI_PORT', '5000')), debug=False, threaded=True)

