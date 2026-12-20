# TraceGuard Android

The Android app is a native Kotlin application using Jetpack Compose, Material 3,
MVVM, Hilt, Retrofit, Kotlin coroutines/Flow, DataStore, and AWS Amplify Kotlin
Auth for Cognito. Authentication and the backend client are kept behind
repository interfaces so they can be tested independently.

## Prerequisites

- Android Studio with support for Android Gradle Plugin 8.13.2.
- JDK 17 (set `JAVA_HOME` or choose the embedded JDK 17 in Android Studio).
- Android SDK Platform 36 and Build Tools 36.0.0.
- An Android emulator or device for Compose instrumentation tests.
- Gradle 8.13, provided through the checked-in Gradle wrapper.

Open the `android/` directory in Android Studio and allow Gradle sync to finish.
Install the SDK components from SDK Manager if prompted.

## Build and test

From this directory:

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

The last command requires a running emulator or connected Android device.
The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Cognito configuration

The app does not provide demo credentials or a fake authentication path. Without
Cognito configuration, sign-in and registration report that configuration is
required and do not claim to authenticate.

1. Configure an existing Cognito User Pool with email sign-in and the desired
   email verification flow.
2. Create a public/mobile app client without a client secret.
3. Copy `amplify_outputs.example.json` as
   `app/src/main/res/raw/amplify_outputs.json`.
4. Replace its example User Pool ID, AWS region, and app client ID with the
   values for your User Pool.

The real outputs file is ignored by Git. Amplify Auth owns the persisted
Cognito session and token handling. The app only obtains the access token when
making an authenticated API request; it never stores or logs passwords or
tokens.

## Backend URL

Set the API base URL in `gradle.properties` or in the environment:

```properties
traceguardApiBaseUrl=https://your-api.example.com/
```

Alternatively:

```bash
TRACEGUARD_API_BASE_URL=https://your-api.example.com/ ./gradlew assembleDebug
```

The URL must end in `/`. HTTPS is required except in debug builds when using
the Android emulator host `http://10.0.2.2:8080/`. For a physical device, use a
reachable HTTPS endpoint or a development LAN setup with a properly trusted
TLS certificate. Release builds never allow HTTP. The OkHttp client uses
finite connect, read, write, and total-call timeouts and does not log request
headers or response bodies.

## Local backend development

Start the repository's Docker Compose backend from the repository root using
the instructions in the root README. The Android emulator reaches the host
machine using `10.0.2.2`, so configure:

```properties
traceguardApiBaseUrl=http://10.0.2.2:8080/
```

The app calls the existing `/health` endpoint and the `/api/v1` device,
location, and incident endpoints. Backend authentication must be configured
for Cognito; local development bearer-token behavior is not used as an Android
authentication fallback.

## Security and scope

- A random app-specific UUID is encrypted with Android Keystore-backed AES-GCM
  and stored through Preferences DataStore. It is not a hardware identifier
  and cannot locate a phone.
- Device registration uses the backend-assigned device ID and its existing
  request fields. The local installation UUID is not sent as a device ID.
- The app does not request location permissions or implement background
  location tracking in this milestone.
- No AWS credentials, passwords, bearer tokens, or real Cognito outputs should
  be committed.
- API errors and connectivity failures are surfaced to the user. Authentication
  headers and sensitive API payloads are not logged.

## Known limitations

- Cognito sign-in, registration, email confirmation, and session restoration
  require a valid User Pool and `amplify_outputs.json`.
- Additional Cognito sign-in challenges such as MFA and password reset are not
  implemented in this milestone; configure the pool accordingly.
- Dashboard device registration requires a reachable backend and a valid
  Cognito-backed API session.
- The initial dashboard displays registered devices and connection state; it
  does not yet expose the location-history and incident workflows.
- No lost-device notification, location collection, or recovery workflow is
  included. Those belong to a later milestone and require explicit permission
  and backend policy decisions.
