import 'package:http/http.dart' as http;

/// In-memory demo credentials. Never forward a bearer token outside the API origin.
class SessionHttpClient extends http.BaseClient {
  final Uri origin;
  final http.Client inner;
  static String? _token;
  static Uri? _sessionOrigin;

  SessionHttpClient(this.origin, this.inner);

  static bool _sameOrigin(Uri a, Uri b) =>
      a.scheme == b.scheme && a.host == b.host && a.port == b.port;

  static void activate(Uri origin, String token) {
    if (!RegExp(r'^[A-Za-z0-9_-]{43}$').hasMatch(token)) {
      throw ArgumentError('Invalid session token');
    }
    _sessionOrigin = origin;
    _token = token;
  }

  static Uri? get sessionOrigin => _sessionOrigin;

  static void clear() {
    _token = null;
    _sessionOrigin = null;
  }

  @override
  Future<http.StreamedResponse> send(http.BaseRequest request) async {
    if (!_sameOrigin(origin, request.url) || !request.url.path.startsWith('/api/')) {
      throw ArgumentError('Request outside application API');
    }
    request.followRedirects = false;
    request.headers.removeWhere((key, _) => key.toLowerCase() == 'authorization');
    final public = ['/api/auth/login', '/api/auth/register'].contains(request.url.path);
    final token = !public && _sessionOrigin != null && _sameOrigin(origin, _sessionOrigin!) ? _token : null;
    if (token != null) request.headers['Authorization'] = 'Bearer $token';
    final response = await inner.send(request);
    if (response.statusCode == 401 && token != null && _token == token) clear();
    return response;
  }

  @override
  void close() => inner.close();
}
