# Локальная сборка

**Русский** · [English](build.en.md)

Проверенная среда — macOS arm64, Bash, Python 3.10.6, JDK 17, Android SDK Platform 33 и Build Tools 33.0.0. Минимальный API 31, целевой 34. Скрипты работают без Gradle и доступа к сети. Все пути в переменных окружения должны быть абсолютными.

## APK из зафиксированного набора

Задайте JAVA_HOME, ANDROID_HOME и DENWA_RUNTIME. Последняя переменная указывает на локальный runtime-0293.zip. Для этого снимка его SHA-256 равен `309a633258d6431cdb8fc34261f9929c0456968d09a555b2eb068611ec6221fc`. Внутри 8 файлов моделей и 4 библиотеки. Все 12 сверяются с config/runtime.sha256. Допустим также APK с идентичным набором байт. Старый APK до пересборки JNI имеет другие хеши.

```bash
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
export ANDROID_HOME="$HOME/Library/Android/sdk"
export DENWA_RUNTIME="$HOME/denwa-deps/runtime-0293.zip"
bash build.sh
shasum -a 256 build/Denwa-unsigned.apk
```

Для установки нужен подписанный файл. Используйте исходный ключ для обновления или собственный тестовый ключ на отдельном устройстве. Скрипт ожидает одно хранилище с единственной парой ключей и одинаковыми паролями ключа и хранилища. Выполните в Bash.

```bash
export DENWA_KEYSTORE="$HOME/denwa-signing/local.jks"
read -rs -p 'Пароль хранилища ' DENWA_KEYSTORE_PASSWORD
export DENWA_KEYSTORE_PASSWORD
bash build.sh && "$ANDROID_HOME/platform-tools/adb" install -r build/Denwa.apk
unset DENWA_KEYSTORE_PASSWORD
```

Для проверки воспроизводимости соберите два чистых клона с одинаковыми входами и сравните неподписанные файлы через cmp. Подпись меняет байты APK. Смена JDK, Build Tools, Python, zlib или конфигурации NDK может изменить результат.

## Восстановление внешнего набора

Сохраните вне Git исходные зависимости, файлы моделей и контрольный список native-deps.sha256. Для нативной сборки нужны CMake 3.22.1 и NDK 25.0.8775105 из SDK, Rust 1.101.0 с целью aarch64-linux-android, Cargo и patch. Для путей к исходным зависимостям и SDK используйте каталоги без пробелов.

```bash
export DENWA_DEPS="$HOME/denwa-deps/native-deps"
(cd "$DENWA_DEPS" && shasum -a 256 -c ../native-deps.sha256)
bash native/build.sh
export DENWA_SPEAKER_CACHE="$HOME/denwa-deps/speaker"
export DENWA_ORT_WORK="$HOME/denwa-deps/ort-1.17.1"
export DENWA_ORT_DIR="$DENWA_ORT_WORK/dist"
# CMake 4.0.3, NDK 27.2.12479018, macOS arm64
bash native/ort/build.sh --fetch
bash native/speaker/build.sh --fetch
python3 tools/runtime.py "$DENWA_DEPS" "$PWD/build/runtime.zip"
export DENWA_RUNTIME="$PWD/build/runtime.zip"
bash build.sh
```

runtime.py требует новое имя архива. При намеренной смене нативной сборки флаг --propose записывает кандидата build/runtime.sha256. Перед обновлением config/runtime.sha256 проверьте отличия и происхождение библиотек. Флаг не отменяет проверку моделей и sherpa-onnx.

Положите в DENWA_DEPS следующие входы. Точные версии и условия перечислены в [уведомлениях](../THIRD_PARTY_NOTICES.md).

- upstream — Cargo.toml, include, src, README.md и LICENSE TinyASR из ревизии в native/tinyasr/proof.json без патча. Локальный патч применяется к временной копии.
- CTranslate2-4.6.0 — в third_party нужны spdlog 1.14.1, google/ruy с pytorch/cpuinfo в ruy/third_party. В src/thread_pool.cc у set_thread_affinity добавьте `|| defined(__ANDROID__)` к условию `!defined(__linux__)`. Для точного воспроизведения используйте сохранённые деревья ruy и cpuinfo.
- sentencepiece-0.2.0 и llama.cpp-b13747 — распакованные исходники соответствующих версий.
- ja.tzf.gz и silero_vad.onnx.gz — архивы из каталога models на указанной ревизии TinyASR.
- ja_ru — результат конвертации OPUS-MT. Для повторной конвертации используйте Python 3.10, torch 2.7.1, transformers 4.48.3, ctranslate2 4.6.0, sentencepiece и numpy 1.26.4. Из локального снимка выполните `ct2-transformers-converter --model opus --output_dir ja_ru/model --quantization int8`, скопируйте source.spm, target.spm и README.md в ja_ru. Побайтовое совпадение повторной конвертации не проверялось.
Для определения голосов нужен отдельный файл CAM++. Веса в APK не входят. Если у вас есть право использовать эту модель, поместите её в `Android/media/jp.denwa.jaru/voice.onnx` и перезапустите приложение. Denwa сверит SHA-256 с `config/ja-ru.json`. Распознавание и перевод работают и без этого файла.

Модулю голосов нужен NDK 27.2.12479018. Путь можно указать в DENWA_SPEAKER_NDK. После задания переменной кеша один раз выполните `bash native/speaker/build.sh --fetch` для загрузки и проверки четырёх архивов. Дальше сборка работает без сети. Используйте JNI из build/native. Старый готовый JNI содержит синтез речи и для этой сборки не подходит.

## Необязательное уточнение

После ознакомления с условиями Tencent установите файл HY-MT1.5-1.8B-Q4_K_M.gguf отдельно под именем hy15.gguf в Android/media/jp.denwa.jaru на телефоне, затем перезапустите процесс. Требуемый SHA-256 задан в config/ja-ru.json. Без модели остаётся основной переводчик.
