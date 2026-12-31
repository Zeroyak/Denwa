package jp.denwa.miccheck;

import android.app.Activity;
import android.content.*;
import android.net.Uri;
import java.io.*;
import java.security.GeneralSecurityException;

final class ModelImport {
  static final int CAM = 41, HY = 42;
  static volatile boolean busy;
  static volatile String status = "";

  static void pick(Activity activity, int request) {
    Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT)
        .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
    try {
      activity.startActivityForResult(picker, request);
    } catch (ActivityNotFoundException e) {
      status = "На устройстве нет приложения для выбора файлов.";
    }
  }

  static synchronized void start(Context context, int request, Uri uri) {
    if (busy) return;
    if (TranslationService.active || ModelLoader.loading || HyTranslator.loading) {
      status = "Дождитесь загрузки и остановите перевод перед импортом.";
      return;
    }
    Context app = context.getApplicationContext();
    boolean cam = request == CAM;
    String name = cam ? "CAM++" : "HY-MT";
    busy = true;
    status = "Проверяем " + name + "…";
    new Thread(() -> {
      File dir = app.getFilesDir();
      File target = new File(dir, cam ? LanguagePair.SPEAKER_MODEL : LanguagePair.HY_MODEL);
      try (InputStream in = app.getContentResolver().openInputStream(uri)) {
        // A process killed during an earlier import may have left a partial file.
        File[] stale = dir.listFiles((parent, file) ->
            file.startsWith("denwa-import-") && file.endsWith(".part"));
        if (stale != null)
          for (File part : stale) part.delete();
        if (in == null) throw new IOException();
        VerifiedImport.copy(in, target, cam ? 28281165L : 1133080512L,
            cam ? LanguagePair.SPEAKER_SHA256 : LanguagePair.HY_SHA256,
            n -> status = name + " · импорт " + n + "%");
        if (cam && Voices.model == null) ModelLoader.loadVoice(app);
        if (!cam && !HyTranslator.ready) HyTranslator.load(app);
        status = name + " · файл проверен и установлен";
      } catch (GeneralSecurityException e) {
        status = "Файл не подходит для " + name + ". Проверьте версию и SHA-256.";
      } catch (IOException | RuntimeException e) {
        status = "Импорт не удался. Проверьте доступ к файлу и свободное место.";
      } finally {
        busy = false;
      }
    }, "DenwaImport").start();
  }
}
