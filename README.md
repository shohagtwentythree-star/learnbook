# LEARNBOOK — Native Android Learning Notebook

A Kotlin + Jetpack Compose Android Studio starter project for a long-form, modular learning notebook.

## Requirements
- Android Studio Ladybug or newer
- JDK 17
- Android SDK 35
- Gradle sync with internet access for dependencies

## Open and run
1. Extract this ZIP.
2. Open the `LEARNBOOK` folder in Android Studio.
3. Allow Gradle sync to finish.
4. Run the `app` configuration on an Android device or emulator (Android 8.0 / API 26 or newer).

## Included in this starter
- Premium dark-first Compose interface
- Subject → module → lesson hierarchy
- Create subjects, modules and lessons
- Lesson content editor with Markdown-friendly authoring and quick formatting tokens
- Reader, personal notes and revision-question tabs
- Completion and bookmark flags
- Search lesson titles, lesson text and personal notes
- Home dashboard with library counts and continue-reading entry
- Reading-position field
- Local Room database (offline-first)
- JSON export/import entry points
- Dark appearance toggle

## Important implementation notes
This is a runnable starter project, not a finished commercial release. The first version intentionally keeps lesson authoring lightweight using Markdown-friendly text. A future production iteration should add a rendered Markdown reader, reliable scroll-offset persistence, transactional ID-preserving backup restore, attachment indexing and previews, richer quiz modes, revision scheduling/notifications, data migration tests, accessibility checks and device QA.

The JSON importer restores subjects, modules, lessons, notes, bookmarks, completion state, reading-position values and revision questions while preserving record IDs. Export includes all tables.

## Build APK using GitHub Actions (if Android Studio is not installed)
1. Create a GitHub repository and upload the contents of this project.
2. Open the repository's **Actions** tab.
3. Run **Build LEARNBOOK APK** (or push to the main branch).
4. Open the completed workflow run and download the `LEARNBOOK-debug-apk` artifact.
5. Extract the artifact ZIP to get `app-debug.apk`, then transfer it to your Android phone and install it.
