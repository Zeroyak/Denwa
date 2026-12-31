# Changelog

[Русский](CHANGELOG.md) · **English**

## Unreleased

- Added Russian and English documentation and packaged both versions of the third-party notices with the app.
- Created a standalone source tree for the app. The caption window now receives utterance fields directly.
- Added SHA-256 verification of external build inputs and a separate signing step.
- Updated third-party notices and removed local paths from native libraries.

## 0.29

- Separated the speech processing core, Android integration and user interface.
- Moved the Japanese-to-Russian language profile into configuration.
- Kept phone call, device audio and microphone modes, speaker labeling and optional translation refinement.
