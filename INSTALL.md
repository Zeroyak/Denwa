# Denwa 0.29.2 · Android

[Русский](#русский) · [English](#english) · [GitHub Release](https://github.com/Zeroyak/Denwa/releases/tag/v0.29.2)

## Русский

**Требования.** Android 12 или новее, arm64-v8a с ARMv8.2-A, FP16 и DotProd. Перевод с японского на русский работает на телефоне. Основные модели входят в APK. Интерфейс на русском.

1. Для приватного релиза войдите в GitHub с доступом к репозиторию. В разделе **Assets** релиза скачайте **Denwa-0.29.2.apk**. Архивы Source code предназначены для разработки.
2. Откройте APK. Если Android запросит разрешение на установку из этого источника, предоставьте его на время установки. Для обновления Denwa 0.29 или 0.29.1 выберите «Обновить». Удалять приложение не нужно. При конфликте подписей остановитесь и проверьте источник старой версии.
3. Откройте Denwa, дождитесь загрузки моделей и нажмите **Подключить службу Denwa**. В специальных возможностях включите Denwa. Служба показывает субтитры поверх других приложений и может нажимать кнопку динамика в Google Телефоне. Предоставьте доступ к микрофону при запросе.
4. Для проверки нажмите **Окружающая речь** и произнесите «こんにちは». Должны появиться японский текст и русский перевод. Крестик закрывает окно и останавливает перевод.
5. Для звонка ответьте и нажмите **Перевести** над звонилкой или **Перевести разговор** в приложении. Микрофон улавливает звук динамика. Если нужно, включите громкую связь вручную. Окружающие могут слышать собеседника.
6. Для видео выберите **Звук устройства · видео** и подтвердите запрос Android. Некоторые приложения запрещают захват аудио.

Если кнопки во время звонка нет, проверьте службу Denwa и настройку «Кнопка во время звонка». Перепроверяйте числа и короткие ответы. Уточнение HY-MT необязательно. Перед отдельной установкой модели ознакомьтесь с [условиями](https://github.com/Zeroyak/Denwa/blob/v0.29.2/THIRD_PARTY_NOTICES.md) и [инструкцией](https://github.com/Zeroyak/Denwa/blob/v0.29.2/docs/build.md).

## English

**Requirements.** Android 12 or later, arm64-v8a with ARMv8.2-A, FP16 and DotProd. Japanese-to-Russian translation runs on the phone. The APK includes the core models. The interface is in Russian.

1. For a private release, sign in to GitHub with repository access. Under **Assets**, download **Denwa-0.29.2.apk**. The Source code archives are for development.
2. Open the APK. If Android asks, allow installs from this source for the installation only. Choose **Update** if Denwa 0.29 or 0.29.1 is installed. Keep the existing app installed. If signatures conflict, stop and check where the installed copy came from.
3. Open Denwa, wait for the models to load and tap **Подключить службу Denwa**. Enable Denwa in Accessibility settings. The service displays captions over other apps and can tap the speakerphone button in Phone by Google. Allow microphone access when prompted.
4. Tap **Окружающая речь** (nearby speech) and say “こんにちは” to try it. Look for Japanese text with a Russian translation. Tap **×** to close the window and stop translation.
5. For a call, answer and tap **Перевести** over the dialer or **Перевести разговор** inside Denwa. The microphone picks up the loudspeaker. Turn on speakerphone manually if needed. People nearby may hear the caller.
6. For video, choose **Звук устройства · видео** and approve Android’s capture request. Some apps block audio capture.

If the call button is missing, check the Denwa accessibility service and the **Кнопка во время звонка** setting. Double-check numbers and short replies. HY-MT refinement is optional. Review the [terms](https://github.com/Zeroyak/Denwa/blob/v0.29.2/THIRD_PARTY_NOTICES.en.md) and [setup instructions](https://github.com/Zeroyak/Denwa/blob/v0.29.2/docs/build.en.md) before installing it separately.

## Проверка и установка через ADB · Verify and install via ADB

В папке с тремя файлами релиза выполните команды на Mac. Продолжайте только при успешной проверке обеих сумм. Для ADB нужны Android Platform Tools и авторизованное устройство.

On macOS, run these commands in the folder containing all three release files. Continue only if both checksums match. ADB requires Android Platform Tools and an authorized device.

```bash
shasum -a 256 -c SHA256SUMS.txt && adb install -r Denwa-0.29.2.apk
```

**Package** `jp.denwa.jaru` · **versionCode** `32`
**Signing certificate SHA-256**
`a1f2c4dc86302f53a16960356799b5aa935f87290d5d8bd8bce27d33b17a7c79`
