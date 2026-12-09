FROM python:3.12-slim
WORKDIR /app/ai-backend
ENV PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1 AI_HOST=0.0.0.0 AI_PORT=5000
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt && useradd --create-home appuser
COPY together.py .
USER appuser
EXPOSE 5000
CMD ["python", "together.py"]
