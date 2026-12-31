package jp.denwa.miccheck;
import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.media.*;
import android.media.projection.*;
import android.os.*;
import android.util.Log;
import java.io.*;
import java.util.*;
public class TranslationService extends CaptureService {
  static final boolean batch = false;
  static final String[] modes = {"call", "device", "mic"};
  static void begin(Context c, boolean ignored) {
    begin(c, 0, null);
  }
  static void begin(Context c, int mode, Intent data) {
    if (active || !ModelLoader.loaded)
      return;
    cancelled = false;
    hasText = false;
    try {
      c.startForegroundService(
          new Intent(c, TranslationService.class).putExtra("source", mode).putExtra("consent", data));
    } catch (RuntimeException e) {
      status = "Откройте Denwa и нажмите «Перевести»";
    }
  }
  void configure() {
    int topic;
    boolean useContext, voicesOn;
    SharedPreferences prefs = Ui.prefs(this);
    topic = Math.max(0, Math.min(Conversation.names.length - 1, prefs.getInt("topic24", 0)));
    useContext = prefs.getBoolean("context24", true);
    voicesOn = prefs.getBoolean("voices20", true);
    Ui.names(this);
    engine = new Engine(now());
    engine.mode = modes[source];
    engine.speakers = voicesOn;
    engine.chat.manual = topic;
    engine.chat.enabled = useContext;
    engine.eco = Ui.prefs(this).getBoolean("eco26", false);
    engine.thermal = () -> getSystemService(PowerManager.class).getCurrentThermalStatus();

    if (HyTranslator.ready && prefs.getBoolean("hy", true))
      engine.refine = new HyTranslator(engine);
    engine.sessionToken = new SessionToken();
  }
  void foreground(int type) {
    PendingIntent open =
        PendingIntent.getActivity(this, 0, new Intent(this, Main.class), PendingIntent.FLAG_IMMUTABLE);
    startForeground(7,
        new Notification.Builder(this, "live")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle(
                "Denwa · " + new String[] {"Звонок", "Звук устройства", "Микрофон"}[source])
            .setContentText("Открыть управление субтитрами")
            .setContentIntent(open)
            .setOngoing(true)
            .build(),
        type);
  }
  public int onStartCommand(Intent intent, int flags, int id) {
    if (active)
      return START_NOT_STICKY;
    source = intent.getIntExtra("source", 0);
    consent = intent.getParcelableExtra("consent");

    if (source < 0 || source >= modes.length) {
      stopSelf();
      return START_NOT_STICKY;
    }
    am = getSystemService(AudioManager.class);
    NotificationManager nm = getSystemService(NotificationManager.class);
    nm.createNotificationChannel(
        new NotificationChannel("live", "Субтитры", NotificationManager.IMPORTANCE_LOW));
    try {
      foreground(source == 1 ? ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                             : ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
    } catch (Exception e) {
      Log.e("DenwaLive", "foreground", e);
      status = "Разрешите микрофон и откройте Denwa";
      stopSelf();
      return START_NOT_STICKY;
    }
    active = true;
    new Thread(this::runCall, "DenwaInput").start();
    return START_NOT_STICKY;
  }
  public void onDestroy() {
    if (!finished) {
      stop = true;
      cancelled = true;
      if (engine != null)
        engine.cancel = true;
    }
    super.onDestroy();
  }
  void runCall() {
    AudioRecord a = null;
    try {
      if (!ModelLoader.loaded || SubtitleService.service == null) {
        status = "Проверьте службу Denwa";
        return;
      }
      if (stop || !modeValid()) {
        status = source == 0 ? "Нет активного звонка" : "Завершите вызов";
        return;
      }
      long start = now();
      CaptionHistory.clear();

      configure();
      String model = engine.name();
      int size = Math.max(48000, AudioRecord.getMinBufferSize(16000, 16, 2));
      a = recorder(size);
      a.startRecording();
      if (a.getRecordingState() != 3)
        throw new IOException("mic");
      status = "Идёт перевод · " + model;
      capturing = true;
      Log.i("DenwaLive", BuildInfo.TAG + " input=" + modes[source] + " started");
      SubtitleService.listening(source == 1 ? "Включите видео или музыку…" : "Слушаю…");
      if (source == 0)
        SubtitleService.requestSpeaker(this);
      boolean signal = false, warned = false;
      short[] b = new short[800];
      int offset = 0;
      long total = 0;
      boolean checked = false;
      while (!stop && !cancelled && modeValid() && SubtitleService.service != null) {
        int n = a.read(b, offset, b.length - offset, AudioRecord.READ_NON_BLOCKING);
        if (n < 0)
          throw new IOException("audio " + n);
        offset += n;
        total += n;
        if (offset == 800) {
          if (source == 1 && !signal) {
            for (short v : b)
              if (Math.abs((int) v) > 60) {
                signal = true;
                Log.i("DenwaLive", BuildInfo.TAG + " media signal ms=" + (now() - start));
                SubtitleService.listening("Звук получен · " + model);
                break;
              }
          }
          engine.feed(b);
          b = new short[800];
          offset = 0;
        } else
          SystemClock.sleep(10);
        if (source == 1 && !signal && !warned && now() - start > 8000) {
          warned = true;
          SubtitleService.listening("Нет звука. Включите видео или проверьте, разрешён ли захват.");
          Log.i("DenwaLive", BuildInfo.TAG + " media silent");
        }
        if (source == 0 && !checked && now() - start > 2750) {
          checked = true;
          boolean speaker = isSpeaker();
          if (!speaker)
            SubtitleService.listening("Включите громкую связь в звонилке");
        }
      }
      a.release();
      a = null;
      capturing = false;
      if (stop || cancelled)
        engine.cancel = true;
      engine.finish();
      status = stop || cancelled ? "Перевод остановлен"
          : hasText              ? "Перевод завершён"
                                 : "Речь не распознана";

    } catch (Exception e) {
      status = source == 1 ? "Не удалось захватить звук устройства" : "Проверьте доступ к микрофону";
    } finally {
      if (a != null)
        a.release();
      if (projection != null) {
        projection.unregisterCallback(revoke);
        projection.stop();
      }

      if (engine != null) {
        SessionToken session = engine.sessionToken;
        if (session != null)
          new Handler(Looper.getMainLooper()).post(() -> session.accepting = false);
        engine.close();
      }
      capturing = false;
      Log.i("DenwaLive", BuildInfo.TAG + " input=" + modes[source] + " translated=" + hasText);
      finished = true;
      active = false;
      SubtitleService.done(stop || cancelled);
      stopSelf();
    }
  }
}
