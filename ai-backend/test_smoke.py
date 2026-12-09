import os
import unittest
from unittest.mock import patch

os.environ["OPENROUTER_API_KEY"] = ""
import together


class ServiceSmokeTests(unittest.TestCase):
    def setUp(self):
        self.client = together.app.test_client()

    def test_index(self):
        response = self.client.get("/")
        self.assertEqual(response.status_code, 200)
        self.assertIn("status", response.get_json())

    def test_health_without_camera(self):
        with patch.object(together, "get_camera", return_value=None):
            response = self.client.get("/health")
        self.assertEqual(response.status_code, 200)
        self.assertFalse(response.get_json()["camera_available"])

    def test_missing_credentials_do_not_send_request(self):
        with patch.object(together, "OPENROUTER_API_KEY", ""), patch.object(together.requests, "post") as post:
            message = together.call_openrouter([{"role": "user", "content": "synthetic example"}])
        post.assert_not_called()
        self.assertIn("credentials", message)

    def test_chat_without_credentials(self):
        with patch.object(together, "OPENROUTER_API_KEY", ""), patch.object(together.requests, "post") as post:
            response = self.client.post("/chat", json={"message": "synthetic example", "history": []})
        post.assert_not_called()
        self.assertEqual(response.status_code, 200)
        self.assertIn("bot_message", response.get_json())
