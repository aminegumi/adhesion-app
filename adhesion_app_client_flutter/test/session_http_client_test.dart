import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:adhesion_app_client_flutter/core/session_http_client.dart';

void main() {
  final base = Uri.parse('http://localhost:8082');
  final token = List.filled(43, 'a').join();
  tearDown(SessionHttpClient.clear);
  test('token is scoped to the API and omitted from login', () async {
    SessionHttpClient.activate(base, token);
    final client = SessionHttpClient(base, MockClient((req) async {
      if (req.url.path == '/api/auth/login') {
        expect(req.headers['authorization'], isNull);
      } else {
        expect(req.headers['authorization'], 'Bearer $token');
      }
      return http.Response('{}', 200);
    }));
    await client.get(base.resolve('/api/users/1'));
    await client.post(base.resolve('/api/auth/login'));
    await expectLater(client.get(Uri.parse('https://example.invalid/api/users/1')), throwsArgumentError);
    client.close();
  });
  test('expired session is removed after 401', () async {
    SessionHttpClient.activate(base, token);
    final client = SessionHttpClient(base, MockClient((_) async => http.Response('{}',401)));
    await client.get(base.resolve('/api/users/1'));
    expect(SessionHttpClient.sessionOrigin,isNull);
    client.close();
  });
}
