# ShopVisitTracker

ShopVisitTracker is a small Android application for field agents to record shop visits during the day. It is built with Kotlin and Jetpack Compose and follows an offline-first approach: visits are saved locally first, then synchronized in the background when a network connection is available.

## Features

- View visits recorded today.
- Add a visit with a shop name, outcome, and optional note.
- Store visits locally with Room so they remain available after the app is closed or the device is offline.
- Show each visit's sync state as **Pending** or **Synced**.
- Queue background synchronization with WorkManager when the device has a connected network.
- Retry failed synchronization attempts automatically.

## Technologies

- Kotlin
- Jetpack Compose and Material 3
- Room for local persistence
- WorkManager for persistent background work and retries
- Kotlin coroutines and Flow
- KSP for Room code generation
- Gradle Kotlin DSL and a version catalog

## Offline-first architecture

Room is the source of truth for the visit list. When an agent saves a visit, the app inserts it into the local database with `isSynced = false`. The Today's Visits screen observes a Room `Flow`, so it can display locally stored data without waiting for a server.

Synchronization is handled separately by WorkManager. The worker reads pending visits from Room and, after the fake API reports a successful upload, updates that row to `isSynced = true`. A failed upload leaves the visit pending.

```text
Compose screen -> Repository -> Room database
                                  |
                            Pending visits
                                  v
                    WorkManager sync worker -> Fake API
                                  |
                         Update Room on success
```

## Build and run

1. Open this project in Android Studio and allow Gradle to sync.
2. Make sure an Android SDK matching the project's `compileSdk` (API 37) is installed.
3. Select an emulator or connected Android device and run the `app` configuration.

You can also build a debug APK from the project root:

```bash
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Synchronization and retry behavior

The app enqueues a one-time WorkManager request after saving a visit and when the app opens. The request requires `NetworkType.CONNECTED`, so it waits while there is no connected network. When connectivity becomes available, WorkManager can run the worker.

The current fake API simulates a short upload and sometimes throws an `IOException` to exercise the failure path. On success, the worker marks the visit as synced in Room. On failure, it returns `Result.retry()` and WorkManager retries with exponential backoff. Because pending visits remain in the database, they are available for a later attempt.

## Future improvements

- Replace the fake API with a real service client and add authentication.
- Add server-side IDs and idempotency to prevent duplicate uploads after retries.
- Add clearer error details and a manual retry action for agents.
- Add visit history, filtering, and editing.
- Add automated tests for the repository, sync worker, and offline behavior.
- Improve form validation and use a controlled outcome list.
