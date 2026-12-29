import 'package:dio/dio.dart';
import 'package:multipart/multipart.dart';

final class RetryOnce extends Interceptor {
  RetryOnce(this._dio);

  final Dio _dio;

  @override
  Future<void> onError(
    DioException exception,
    ErrorInterceptorHandler handler,
  ) async {
    final options = exception.requestOptions;
    final isBusy = exception.response?.statusCode == 503;
    if (!isBusy || options.extra['isRetried'] == true) {
      return handler.next(exception);
    }
    options.extra['isRetried'] = true;
    try {
      handler.resolve(await _dio.fetch<dynamic>(options));
    } on DioException catch (again) {
      handler.next(again);
    }
  }
}

Dio withoutRedirects() => Dio(BaseOptions(followRedirects: false));

final class Session {
  Session(this.token, this._refresh);

  String token;
  final Future<String> Function() _refresh;
  Future<void>? _refreshing;

  Future<void> refresh() => _refreshing ??= _renew();

  Future<void> _renew() async {
    try {
      token = await _refresh();
    } finally {
      _refreshing = null;
    }
  }
}

final class RefreshOnce extends Interceptor {
  RefreshOnce(this._dio, this._session);

  final Dio _dio;
  final Session _session;

  @override
  Future<void> onError(
    DioException exception,
    ErrorInterceptorHandler handler,
  ) async {
    final options = exception.requestOptions;
    final isRefused = exception.response?.statusCode == 401;
    if (!isRefused || options.extra['isRefreshed'] == true) {
      return handler.next(exception);
    }
    options.extra['isRefreshed'] = true;
    try {
      await _session.refresh();
      options.headers['authorization'] = 'Bearer ${_session.token}';
      handler.resolve(await _dio.fetch<dynamic>(options));
    } on DioException catch (again) {
      handler.next(again);
    }
  }
}

UploadFile counted(UploadFile file, void Function(int sent) onSent) {
  Stream<List<int>> open() {
    var sent = 0;
    return file.open().map((bytes) {
      onSent(sent += bytes.length);
      return bytes;
    });
  }

  return UploadFile(
    open,
    file.length,
    filename: file.filename,
    contentType: file.contentType,
  );
}

Future<Uri> addressAnswering(ApiCall<Object?> call) async =>
    (await call.response).rawResponse.realUri;
