/// Address of the backend.
///
/// The Android emulator reaches the computer that runs it at 10.0.2.2.
/// To use another address (for example, a real phone on the same Wi-Fi):
///
///     flutter run --dart-define=API_URL=http://192.168.1.20:8080
const String apiUrl = String.fromEnvironment(
  'API_URL',
  defaultValue: 'http://10.0.2.2:8080',
);
