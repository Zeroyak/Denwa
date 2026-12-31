# Denwa

![Android 12+](https://img.shields.io/badge/Android-12%2B-3DDC84?logo=android&logoColor=white)
[![License Apache 2.0](https://img.shields.io/badge/License-Apache_2.0-blue)](LICENSE)
![Offline 100%](https://img.shields.io/badge/Offline-100%25-success)
![Built with OpenAI Codex](https://img.shields.io/badge/Built_with-OpenAI_Codex-412991)
![Handwritten code 0%](https://img.shields.io/badge/Handwritten_code-0%25-orange)

[Русский](README.md) · **English**

Denwa displays live Japanese speech and its Russian translation over phone calls, videos and in-person conversations. Speech recognition and translation run on your Android device. No root access or server is required.

**Version 0.29.3** · Android 12+ · arm64-v8a · ARMv8.2-A with FP16 and DotProd · package `jp.denwa.jaru`

CAM++ and HY-MT are optional. [Import your own files](INSTALL.md#optional-models) in the app. The APK includes neither model.

[Installation](INSTALL.md#english) · [Privacy](PRIVACY.en.md) · [Report an issue](https://github.com/Zeroyak/Denwa/issues/new/choose)

## Screenshots

Xiaomi 11T Pro · Android 14 · Denwa 0.29.3 (34)

| Translate Japanese speech | Adjust the caption window | Import optional models |
| :---: | :---: | :---: |
| <img src="docs/screenshots/home.png" width="240" alt="Translate Japanese speech"> | <img src="docs/screenshots/captions.png" width="240" alt="Adjust the caption window"> | <img src="docs/screenshots/models.png" width="240" alt="Import optional models"> |

## Getting started

1. [Install the signed APK](INSTALL.md) or [build it locally](docs/build.en.md). Open Denwa and wait for the models to load.
2. Allow microphone access and enable Denwa’s accessibility service. It displays captions and can operate the speakerphone button in Phone by Google.
3. Choose an audio source. The app interface is in Russian.

| Source | How to use it |
| --- | --- |
| Phone call · Звонок | Answer the call and tap **Перевести** (Translate). The microphone picks up the other person’s voice through the loudspeaker. You can turn off automatic speakerphone switching. |
| Device audio · Звук устройства | Approve Android’s capture request. Captions may be unavailable if the other app blocks audio capture. |
| Microphone · Микрофон | Place the phone near the speakers and start translating. |

Drag the caption window to move it. An ellipsis marks a draft and a check mark confirms a line. Tap **×** to stop. Speaker labels **А** and **Б** reset each session. History holds up to 30 recent lines.

## Limitations and privacy

- Call quality depends on the phone, firmware, audio routing and background noise. People nearby may hear the caller. Check the speakerphone setting manually if needed.
- Rapid changes of speaker, short replies and numbers can lead to recognition errors. Double-check amounts, dates and addresses.
- The app manifest requests no `INTERNET` permission. Denwa keeps conversation history in memory and preferences on the device. The accessibility service receives window events from Phone by Google. Remember that people nearby may see the captions.
- OPUS-MT provides the initial translation. HY-MT is an optional, separate download. Review the [third-party terms](THIRD_PARTY_NOTICES.en.md) before installing it.

## 🤖 How Denwa was built

Denwa started with the idea of showing translated captions during phone calls. Later versions added captions for videos and in-person conversations, along with speaker labels.

The app was developed with OpenAI Codex. Each version was tested on Android for speech recognition accuracy, translation quality and caption latency. The results guided model selection and interface improvements.

## Development

[Build guide](docs/build.en.md) · [Architecture](docs/architecture.en.md) · [Changelog](CHANGELOG.en.md) · [Contributing](CONTRIBUTING.en.md)

Denwa’s own code uses the [Apache-2.0 license](LICENSE). This repository contains source code and notices. The build requires external files with pinned SHA-256 checksums.
