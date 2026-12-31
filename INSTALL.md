# Denwa 0.29.3 · Android

[Русский](#русский) · [English](#english)

## Русский

**Требования.** Android 12 или новее, arm64-v8a с ARMv8.2-A, FP16 и DotProd. Перевод с японского на русский работает на телефоне. Основные модели входят в APK. Интерфейс на русском.

1. Возьмите Denwa-0.29.3.apk, INSTALL.md и SHA256SUMS.txt из локальной папки выпуска.
2. Откройте APK. Если Android запросит разрешение на установку из этого источника, предоставьте его на время установки. Версия 0.29.3 подписана новым ключом Denwa Release. Перед заменой старой тестовой версии сохраните нужные данные и внешние модели. Обновление поверх старой тестовой подписи невозможно. Удаление приложения сбрасывает настройки и разрешения.
3. Откройте Denwa, дождитесь загрузки моделей и нажмите **Подключить службу Denwa**. В специальных возможностях включите Denwa. Служба показывает субтитры поверх других приложений и может нажимать кнопку динамика в Google Телефоне. Предоставьте доступ к микрофону при запросе.
4. Для проверки нажмите **Окружающая речь** и произнесите «こんにちは». Должны появиться японский текст и русский перевод. Крестик закрывает окно и останавливает перевод.
5. Для звонка ответьте и нажмите **Перевести** над звонилкой или **Перевести разговор** в приложении. Микрофон улавливает звук динамика. Если нужно, включите громкую связь вручную. Окружающие могут слышать собеседника.
6. Для видео выберите **Звук устройства · видео** и подтвердите запрос Android. Некоторые приложения запрещают захват аудио.

Для определения голосов нужен отдельный файл CAM++ в `Android/media/jp.denwa.jaru/voice.onnx`. Перезапустите приложение после добавления модели.

Если кнопки во время звонка нет, проверьте службу Denwa и настройку «Кнопка во время звонка». Перепроверяйте числа и короткие ответы. Уточнение HY-MT необязательно. Перед отдельной установкой модели ознакомьтесь с [условиями](THIRD_PARTY_NOTICES.md) и [инструкцией](docs/build.md).

## English

**Requirements.** Android 12 or later, arm64-v8a with ARMv8.2-A, FP16 and DotProd. Japanese-to-Russian translation runs on the phone. The APK includes the core models. The interface is in Russian.

1. Locate Denwa-0.29.3.apk, INSTALL.md and SHA256SUMS.txt in the local release folder.
2. Open the APK. If Android asks, allow installs from this source for the installation only. Version 0.29.3 uses the new Denwa Release key. Back up data and external models before replacing a test-signed app. Direct updates from the test certificate are unsupported. Uninstalling clears preferences and permissions.
3. Open Denwa, wait for the models to load and tap **Подключить службу Denwa**. Enable Denwa in Accessibility settings. The service displays captions over other apps and can tap the speakerphone button in Phone by Google. Allow microphone access when prompted.
4. Tap **Окружающая речь** (nearby speech) and say “こんにちは” to try it. Look for Japanese text with a Russian translation. Tap **×** to close the window and stop translation.
5. For a call, answer and tap **Перевести** over the dialer or **Перевести разговор** inside Denwa. The microphone picks up the loudspeaker. Turn on speakerphone manually if needed. People nearby may hear the caller.
6. For video, choose **Звук устройства · видео** and approve Android’s capture request. Some apps block audio capture.

Speaker labels require a separate CAM++ model at `Android/media/jp.denwa.jaru/voice.onnx`. Restart the process after adding the file.

If the call button is missing, check the Denwa accessibility service and the **Кнопка во время звонка** setting. Double-check numbers and short replies. HY-MT refinement is optional. Review the [terms](THIRD_PARTY_NOTICES.en.md) and [setup instructions](docs/build.en.md) before installing it separately.

## Проверка и установка через ADB · Verify and install via ADB

В папке с тремя файлами релиза выполните команды на Mac. Продолжайте только при успешной проверке обеих сумм. Для ADB нужны Android Platform Tools и авторизованное устройство.

On macOS, run these commands in the folder containing all three release files. Continue only if both checksums match. ADB requires Android Platform Tools and an authorized device.

```bash
shasum -a 256 -c SHA256SUMS.txt && adb install -r Denwa-0.29.3.apk
```

**Package** `jp.denwa.jaru` · **versionCode** `33`
**Signing certificate SHA-256**
`66ccfea8e64e1a22fe29bc57dcc7f3f2c0002fb734caf8d3563226164e7105bc`
