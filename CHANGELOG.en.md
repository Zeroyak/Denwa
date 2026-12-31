# Changelog

[Русский](CHANGELOG.md) · **English**

## 0.29.3

- Build 34 adds an Android file picker for optional CAM++ and HY-MT models, verifies SHA-256 before replacing files and preserves existing media-folder installations.

- Build ONNX Runtime 1.17.1 from source. Load optional CAM++ weights from local storage after SHA-256 verification. Switch to the Denwa Release signing certificate.

## 0.29.2

- Rebuilt sherpa-onnx for CAM++ voice embeddings only. Removed speech synthesis and the built-in diarization module. Denwa still labels speakers using its own algorithm.
- Reduced APK size by 1.48 MB compared with 0.29.1. The speech, translation and speaker models are unchanged.
- Expanded third-party notices and added build checks for the speaker library.
- The signed APK supports [in-place upgrades from 0.29.1](INSTALL.md).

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
