# Denwa privacy policy

[Русский](PRIVACY.md) · **English** · [Home](README.en.md)

This policy covers the standard Denwa Android app, version 0.29.3, build 34. No account is required. Speech recognition, translation and speaker comparison run on the device. The manifest requests no internet permission. Denwa includes no ads or analytics and sends no reports to the developer.

## During translation

| Source | Access and purpose |
| --- | --- |
| Nearby speech | The microphone sends sound to the local model. It may pick up people nearby. |
| Phone calls | The microphone picks up speech from the phone speaker. Denwa monitors Android audio mode to offer translation. You start translation yourself. People nearby may hear calls on speakerphone. |
| Device audio | With your system approval, Denwa uses Android MediaProjection to capture audio that the other app allows. Denwa does not save screen images. |

The accessibility service displays captions over other apps. It receives window change events from Phone by Google. When speakerphone control is enabled, it can inspect active window elements, identify the dialer and tap the speaker button or choose an audio output. It may restore the previous route when translation stops. Turn off **Громкая связь** (speakerphone) or **Кнопка во время звонка** (call button) under **Перевод** to disable the corresponding behavior.

CAM++ compares voice features within a session and assigns labels А and Б. These labels do not establish a person's identity. Each conversation starts with new speaker profiles. HY-MT processes selected phrases locally.

## What stays on your phone

- Denwa processes audio in memory and does not create conversation recordings. History holds up to 30 recent lines in memory until the next session, process termination or manual clearing under **История → Очистить историю**. Closing the caption overlay alone does not erase history.
- Preferences, speaker names you enter, working model files and imported copies are stored locally. The Android picker lets you select a model for verified local installation. A cloud storage provider may download a selected file over the network.
- Android may retain diagnostic messages about modes, timing, errors, call state and speaker switching. Do not post raw logs, transcripts, phone numbers or screenshots containing personal information.

## Your controls

Stop translation with **×** or **Остановить перевод**. Manage microphone access and the Denwa accessibility service in Android settings. Clearing app storage or uninstalling removes preferences and internal copies. Back up models first. Check original files, Android/media and anything you copied from Denwa separately.

Other people may see captions. Inform participants before translating. For questions about app behavior, [open a GitHub issue](https://github.com/Zeroyak/Denwa/issues/new/choose) without personal data. GitHub stores issues and they may become public.
