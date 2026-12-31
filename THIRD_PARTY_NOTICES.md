# Компоненты Denwa

**Русский** · [English](THIRD_PARTY_NOTICES.en.md)

Лицензия [Apache-2.0](LICENSE) относится к собственному коду Denwa. Права на компоненты остаются у их авторов. Копии условий и уведомлений находятся в [notices](notices/) и в assets/notices внутри APK. Полные комплекты уведомлений инструментов могут упоминать и библиотеки, которые в приложение не входят.

## Распознавание и голоса

| Компонент | Условия и изменения |
| --- | --- |
| [TinyASR](https://github.com/dkaraush/tinyasr/tree/c2e03f26442ab2e4b9e14c3919a85eede2f86d84) и [японские веса](https://huggingface.co/TelegramMessenger/TinyASR/tree/0b8ad96c026b90e3d47e20fa2b3d7b0c87a68239) | Apache-2.0. Патч Denwa добавляет независимый детектор речи в src/ffi.rs. Ревизии и SHA-256 архивов указаны в native/tinyasr/proof.json. |
| [Silero VAD](https://github.com/snakers4/silero-vad) | MIT, Silero Team. Для silero.onnx действуют отдельные условия. |
| [CAM++](https://modelscope.cn/models/iic/speech_campplus_sv_zh_en_16k-common_advanced) | Для определения голосов нужен отдельный файл CAM++. Веса в APK не входят. Если у вас есть право использовать эту модель, поместите её в `Android/media/jp.denwa.jaru/voice.onnx` и перезапустите приложение. Denwa сверит SHA-256 с `config/ja-ru.json`. Распознавание и перевод работают и без этого файла. |
| [sherpa-onnx 1.12.23](https://github.com/k2-fsa/sherpa-onnx/tree/v1.12.23) | Apache-2.0. Denwa собирает только модуль голосовых признаков с собственным потоком и фабрикой CAM++. Синтез речи и встроенная диаризация исключены. Статическая библиотека [ONNX Runtime 1.17.1](https://github.com/microsoft/onnxruntime/tree/v1.17.1) поставляется под MIT с отдельными уведомлениями. Собрана из исходников через native/ort с EIGEN_MPL2_ONLY. См. notices/ORT-source-dependencies.txt. |
| Признаки голоса | Kaldi Native Fbank 1.22.3 (Apache-2.0), Kiss FFT (BSD-3-Clause), неизменённые [исходники Eigen 3.4.0](https://gitlab.com/libeigen/eigen/-/archive/3.4.0/eigen-3.4.0.tar.gz) под MPL-2.0 и разрешительными лицензиями с EIGEN_MPL2_ONLY. Источники и авторы указаны в notices/Denwa-speaker.txt. |

## Перевод

- [OPUS-MT ja-ru](https://huggingface.co/Helsinki-NLP/opus-mt-ja-ru/tree/a6c096d3caf5f4506aaf7e8a398f5f59c773a522) от Helsinki-NLP, Apache-2.0. Конвертация в CTranslate2 INT8. Исходная карточка модели включена в APK.
- [CTranslate2 4.6.0](https://github.com/OpenNMT/CTranslate2/tree/v4.6.0), MIT. Для Android отключён pthread_setaffinity_np в thread_pool.cc. Использованы ruy (Apache-2.0), cpuinfo (BSD-2-Clause), spdlog 1.14.1 и fmt (MIT). Дополнительно сохранены уведомления [BS thread pool](https://github.com/bshoshany/thread-pool) (MIT) и neon_mathfun (zlib).
- [SentencePiece 0.2.0](https://github.com/google/sentencepiece/tree/v0.2.0), Apache-2.0. Приложены условия Abseil, Darts-clone, esaxx и Protobuf Lite.
- [llama.cpp b13747](https://github.com/ggml-org/llama.cpp/tree/b13747), MIT, включая ggml. Отдельно приложена лицензия nlohmann/json. Уведомления Rust std и Android NDK включены для статически встроенных компонентов.
- [HY-MT1.5-1.8B-GGUF](https://huggingface.co/tencent/HY-MT1.5-1.8B-GGUF) доступна отдельно. [Tencent HY Community License](https://huggingface.co/tencent/HY-MT1.5-1.8B-GGUF/raw/main/License.txt) исключает ЕС, Великобританию и Южную Корею из территории действия. Япония входит в территорию. Соглашение также содержит ограничения использования и требования к распространению. Веса HY-MT отсутствуют в репозитории, наборе сборки и APK. Установка модели требует самостоятельного принятия применимых условий.

## Перед выпуском

Сверьте версии и происхождение бинарных файлов, перечень транзитивных зависимостей, условия на веса и все обязательные уведомления. Внутренняя проверка исходников не означает разрешения распространять любой комплект моделей. При обновлении библиотек пересмотрите notices и контрольные суммы.
