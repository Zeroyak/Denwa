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
abstract class CaptureService extends Service {
  static volatile boolean active, ready, capturing, cancelled, hasText;
  static volatile String status = "Подготовка…";
  static volatile String stage = "", timer = "";
  static volatile int source;
  static void stopNow(Context c) {
    cancelled = true;
    c.stopService(new Intent(c, TranslationService.class));
  }
  volatile Engine engine;
  volatile boolean stop, finished;
  Intent consent;
  volatile MediaProjection projection;
  final MediaProjection.Callback revoke = new MediaProjection.Callback() {
    public void onStop() {
      if (!finished && projection != null) {
        stop = true;
        cancelled = true;
        if (engine != null)
          engine.cancel = true;
      }
    }
  };
  AudioRecord recorder(int size) {
    if (source != 1)
      return new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, 16000, 16, 2, size);
    projection =
        getSystemService(MediaProjectionManager.class).getMediaProjection(Activity.RESULT_OK, consent);
    if (projection == null)
      throw new IllegalStateException("projection");
    projection.registerCallback(revoke, new Handler(Looper.getMainLooper()));
    AudioPlaybackCaptureConfiguration config = new AudioPlaybackCaptureConfiguration.Builder(projection)
                                                   .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                                                   .addMatchingUsage(AudioAttributes.USAGE_GAME)
                                                   .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                                                   .build();
    return new AudioRecord.Builder()
        .setAudioFormat(new AudioFormat.Builder()
                            .setSampleRate(16000)
                            .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .build())
        .setAudioPlaybackCaptureConfig(config)
        .setBufferSizeInBytes(size)
        .build();
  }
  boolean modeValid() {
    return am.getMode() == (source == 0 ? AudioManager.MODE_IN_CALL : AudioManager.MODE_NORMAL);
  }

  AudioManager am;
  public IBinder onBind(Intent i) {
    return null;
  }
  boolean isSpeaker() {
    AudioDeviceInfo device = am.getCommunicationDevice();
    return device != null && device.getType() == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER;
  }
  long now() {
    return SystemClock.elapsedRealtime();
  }
}
