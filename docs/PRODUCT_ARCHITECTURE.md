# SloWMotion — Product & Cross-Platform Architecture

## Product direction
SloWMotion is an international AI-assisted video editor for Android, iOS, iPadOS and macOS. The first milestone remains a working Android MVP; cross-platform decisions should avoid locking project data or editing logic to Android.

## Product principles
- Local-first editing: projects and source media remain on the user's device by default.
- Portable projects: a versioned project format stores clips, trims, tracks, text, effects, audio, canvas settings and references to media assets.
- Non-destructive editing: preserve original media; edits are represented as timeline instructions.
- Platform-native media engines: Android uses AndroidX Media3 and platform codecs; Apple platforms use AVFoundation and VideoToolbox. Keep media operations behind interfaces.
- AI as optional services: AI features are modular, disclose when media leaves the device, and never require cloud AI for basic editing.
- Internationalization from the beginning: no hard-coded user-facing strings; start with Russian and English; support locale-aware dates, numbers and text layout.
- Accessibility and responsive layouts across phone, tablet and desktop.

## Target platforms
1. Android — first MVP and initial release.
2. iOS and iPadOS — after the editing core and project format stabilize.
3. macOS — desktop editing workspace and project interchange.
4. Cloud sync and collaboration — later, opt-in and not required for local editing.

## Technical direction
Keep the current Android app in Kotlin and Jetpack Compose while the MVP is being proven. Evolve toward Kotlin Multiplatform for shared domain models, project serialization, timeline calculations, validation and business logic. Use Compose Multiplatform where it is a good fit for shared UI, while keeping platform-specific media playback, decoding, rendering and export behind platform adapters. Do not rewrite the current app before the MVP works.

## Proposed module boundaries
- :shared:core — project model, timeline math, editing commands, validation.
- :shared:serialization — versioned project import/export.
- :shared:design — design tokens, typography and reusable UI where shared UI is practical.
- :app:android — Android entry point, media picker, Media3 integration and Android export.
- :app:apple — iOS/iPadOS/macOS entry points and AVFoundation integration (introduced later).
- :ai:contracts — provider-independent AI feature interfaces and job states.
- :cloud:contracts — future account, sync and storage interfaces; no provider dependency in core.

## Initial milestones
1. Stabilize Android build and deliver a reliable app shell.
2. Import video and images using Android's system picker.
3. Define a versioned, non-destructive project/timeline model.
4. Implement preview, trim, split, reorder and multi-track timeline.
5. Add text, audio, transitions and export.
6. Add Russian/English localization and accessibility.
7. Extract shared Kotlin modules and add Apple platform targets.
8. Add opt-in cloud sync and AI services with privacy controls.

## Architecture constraints
- Never put Android Context, Uri, Media3 types or Android UI types in shared domain models.
- Store media references as app-managed asset IDs plus platform-specific access metadata.
- Keep secrets and AI provider keys out of the mobile app and Git repository.
- Treat project file formats as versioned APIs; provide migrations when schemas change.
- Verify licensing and distribution rights for codecs, fonts, music, models and third-party assets.
