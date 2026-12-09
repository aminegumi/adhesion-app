import unittest
from unittest.mock import patch
import together

class ServiceSmokeTests(unittest.TestCase):
    def setUp(self):
        self.client = together.app.test_client()

    def test_exact_route_inventory(self):
        actual = {(m, r.rule) for r in together.app.url_map.iter_rules()
                  for m in r.methods if m not in ('HEAD', 'OPTIONS')}
        self.assertEqual(actual, {('GET','/'), ('GET','/health'), ('GET','/video'),
            ('GET','/emotion'), ('POST','/chat'), ('POST','/motivation'), ('POST','/analyze-text')})

    def test_status_and_health_do_not_open_camera(self):
        with patch.object(together, 'get_camera') as camera:
            for path in ('/', '/health'):
                response = self.client.get(path)
                self.assertEqual(response.status_code, 200)
                self.assertIn('status', response.get_json())
            camera.assert_not_called()
        self.assertFalse(self.client.get('/health').get_json()['camera_available'])

    def test_every_legacy_route_is_retired_without_network_or_camera(self):
        with patch.object(together, 'OPENROUTER_API_KEY', 'synthetic-key'), \
             patch.object(together.requests, 'post') as post, \
             patch.object(together, 'get_camera') as camera:
            for path in ('/video', '/emotion'):
                self.assertEqual(self.client.get(path).status_code, 410)
            for path in ('/chat', '/motivation', '/analyze-text'):
                self.assertEqual(self.client.post(path, json={'text':'synthetic fixture'}).status_code, 410)
            self.assertIn('disabled', together.call_openrouter([]))
            post.assert_not_called()
            camera.assert_not_called()

    def test_unlisted_route_rejected(self):
        self.assertEqual(self.client.get('/unknown').status_code, 404)
