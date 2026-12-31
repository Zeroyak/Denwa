# Architecture

[Русский](architecture.md) · **English**

| Layer | Responsibilities |
| --- | --- |
| `app` | Manifest, resources, permissions and the lifecycle of `TranslationService`. |
| `shared-android` | Model loading, audio capture, caption overlay, recognition and translation queues. |
| `core` | Speech segmentation, phrase merging, dialogue, numbers, context and history. Depends only on `java.base`. |
| `native` | JNI build script and TinyASR patch. The entry points are in `tiny.cpp`, `offline.cpp` and `hy.cpp`. |
| `config` | Japanese-to-Russian language profile and dependency checksums. |

`TranslationService` feeds audio to `Engine`. Silero detects speech. TinyASR produces candidate transcripts and voice profiles help assign speaker labels. `Conversation` and `Digits` handle context and numbers. Rules or OPUS-MT produce the first translation. When HY-MT is available, a separate queue handles selected refinements. Power saving and thermal limits can reduce these requests.

`SubtitleService` receives each utterance’s fields directly. `SessionToken` rejects late results after a session ends. Speaker labels apply only to the current conversation. `CaptionHistory` holds up to 30 lines in process memory.

JNI symbols use the internal package name `jp.denwa.miccheck`. Changing the application ID leaves those symbols unchanged. A new language pair requires changes to the native loaders, rules and configuration.
