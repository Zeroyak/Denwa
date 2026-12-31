package jp.denwa.miccheck;
import android.content.Context;
import android.util.Log;
import java.io.*;
/** Installs bundled assets and initializes each native backend once per process. */
final class ModelLoader {
  private ModelLoader() {}
  static volatile boolean loaded, loading, tinyReady;
  static void install(Context c, String path) throws IOException {
    String[] children = c.getAssets().list(path);
    File f = new File(c.getFilesDir(), path);
    if (children.length > 0) {
      f.mkdirs();
      for (String child : children) install(c, path + "/" + child);
      return;
    }
    if (f.isFile())
      try (android.content.res.AssetFileDescriptor fd = c.getAssets().openFd(path)) {
        if (f.length() == fd.getLength())
          return;
      }
    File tmp = new File(f + ".part");
    try (InputStream in = c.getAssets().open(path); FileOutputStream out = new FileOutputStream(tmp)) {
      byte[] b = new byte[262144];
      int n;
      while ((n = in.read(b)) > 0) out.write(b, 0, n);
    }
    if (!tmp.renameTo(f))
      throw new IOException(path);
  }
  static synchronized void load(Context activity) {
    if (loading || TranslationService.active || loaded)
      return;
    loading = true;
    loaded = false;
    Context c = activity.getApplicationContext();
    TranslationService.status = "Загрузка локальных моделей…";
    new Thread(() -> {
      try {
        long t = Engine.now();
        System.loadLibrary("denwa");
        install(c, "models");
        Engine.root = new File(c.getFilesDir(), "models").toString();
        Engine.init(Engine.root);
        System.loadLibrary("tinydenwa");
        Engine.tiny(Engine.root, null, null);
        tinyReady = true;
        Log.i("DenwaLive", BuildInfo.TAG + " loaded ms=" + (Engine.now() - t));
        loadVoice(c);
        HyTranslator.load(c);
        loaded = true;
        TranslationService.status = "Готово · автономный режим";
      } catch (Throwable e) {
        Log.e("DenwaLive", BuildInfo.TAG + " load", e);
        TranslationService.status = "Ошибка: " + e.getMessage();
      } finally {
        loading = false;
      }
    }).start();
  }
  static void loadVoice(Context c) {
    try {
      File voice = SpeakerFile.verified(c);
      if (voice != null) {
        System.loadLibrary("sherpa-onnx-jni");
        Voices.model = new com.k2fsa.sherpa.onnx.SpeakerEmbeddingExtractor(voice.getPath());
        Log.i("DenwaLive", BuildInfo.TAG + " voices ready");
      } else {
        Log.i("DenwaLive", BuildInfo.TAG + " no optional speaker model");
      }
    } catch (Throwable ex) {
      Log.w("DenwaLive", BuildInfo.TAG + " voices unavailable", ex);
    }
  }
}
