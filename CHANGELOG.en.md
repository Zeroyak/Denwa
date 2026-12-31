# Changelog

[Русский](CHANGELOG.md) · **English**

## 0.29.2

- Local build with speaker-only JNI and updated notices. The voice model is unchanged.

## 0.29.1 · First private release

- Signed APK for in-place upgrades from Denwa 0.29 and an [installation guide](INSTALL.md).
- Added Russian and English documentation and packaged both versions of the third-party notices with the app.
- Created a standalone source tree for the app. The caption window now receives utterance fields directly.
- Added SHA-256 verification of external build inputs and a separate signing step.
- Updated third-party notices and removed local paths from native libraries.

## 0.29

- Separated the speech processing core, Android integration and user interface.
- Moved the Japanese-to-Russian language profile into configuration.
- Kept phone call, device audio and microphone modes, speaker labeling and optional translation refinement.
