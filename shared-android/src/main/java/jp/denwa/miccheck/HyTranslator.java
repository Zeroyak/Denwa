package jp.denwa.miccheck;
import android.content.Context;
import android.os.SystemClock;
import android.util.Log;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.*;
final class HyTranslator {
  static volatile boolean ready, loading = true;
  static volatile String state = "Проверка модели…";
  static int bump() {
    return Refine.bump();
  }
  volatile int ticket;
  volatile int current;
  volatile int runningId;
  void advance(int id) {
    current = id;
    if (runningId > 0 && id - runningId >= 4) {
      ticket = bump();
      Runnable old;
      while ((old = lane.getQueue().poll()) != null) ((Job) old).clear();
      runningId = 0;
    }
  }
  static void load(Context c) {
    loading = true;
    state = "Проверка модели…";
    new Thread(() -> {
      try {
        File f = new File(c.getFilesDir(), LanguagePair.HY_MODEL);
        if (!f.isFile()) {
          File[] dirs = c.getExternalMediaDirs();
          if (dirs.length == 0 || dirs[0] == null) throw new IOException("no media");
          f = new File(dirs[0], LanguagePair.HY_MODEL);
        }
        if (!f.isFile()) {
          state = "Модель HY-MT не установлена";
          return;
        }
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new FileInputStream(f)) {
          byte[] buf = new byte[262144];
          int n;
          while ((n = in.read(buf)) > 0) digest.update(buf, 0, n);
        }
        StringBuilder hash = new StringBuilder();
        for (byte b : digest.digest())
          hash.append(String.format(java.util.Locale.ROOT, "%02x", b & 255));
        if (!hash.toString().equals(LanguagePair.HY_SHA256))
          throw new IOException("model mismatch");
        System.loadLibrary("denwahy");
        if (!Refine.init(f.toString()))
          throw new IOException("HY init");
        ready = true;
        state = "HY-MT готова";
        Log.i("DenwaLive", BuildInfo.TAG + " HY-MT ready");
      } catch (Throwable t) {
        state = "HY-MT недоступна · работает OPUS";
        Log.w("DenwaLive", "HY-MT init", t);
      } finally {
        loading = false;
      }
    }, "DenwaLoadHY").start();
  }
  final Engine engine;
  final ThreadPoolExecutor lane;
  HyTranslator(Engine engine) {
    this.engine = engine;
    ticket = bump();
    lane = new ThreadPoolExecutor(1, 1, 0, TimeUnit.MILLISECONDS,
        new ArrayBlockingQueue<Runnable>(1),
        r -> new Thread(r, "DenwaHY"), (r, p) -> {
          if (!p.isShutdown()) {
            Runnable old = p.getQueue().poll();
            if (old instanceof Job)
              ((Job) old).clear();
            if (!p.getQueue().offer(r) && r instanceof Job)
              ((Job) r).clear();
            Log.i("DenwaLive", BuildInfo.TAG + " HY replaced pending");
          } else if (r instanceof Job)
            ((Job) r).clear();
        });
  }
  final class Job implements Runnable {
    final int id, at;
    final boolean draft;
    final Runnable work;
    Job(int id, int at, boolean draft, Runnable work) {
      this.id = id;
      this.at = at;
      this.draft = draft;
      this.work = work;
    }
    void clear() {
      SubtitleService.waiting(engine.sessionToken, id, at, draft, false);
    }
    public void run() {
      try {
        work.run();
      } finally {
        clear();
      }
    }
  }
  void stopJobs() {
    for (Runnable job : lane.shutdownNow())
      if (job instanceof Job)
        ((Job) job).clear();
  }
  static String prompt(String source, String clue) {
    return Translation.prompt(source, clue);
  }
  static String translate(String text, int ticket) {
    return new String(
        Refine.decode(text.getBytes(StandardCharsets.UTF_8), ticket), StandardCharsets.UTF_8)
        .replace((char) 10, ' ')
        .trim();
  }
  void submit(int id, int at, String source, String before, long stamp, String who, boolean draft,
      String fixed, String opus, String clue) {
    long q = SystemClock.elapsedRealtime();
    if (source.isEmpty())
      return;
    SubtitleService.waiting(engine.sessionToken, id, at, draft, true);
    lane.execute(new Job(id, at, draft, () -> {
      if (engine.cancel
          || ((current - id >= 4 || SystemClock.elapsedRealtime() - q > 3500)))
        return;
      int wanted = ticket;
      runningId = id;
      try {
        long t = SystemClock.elapsedRealtime();
        String input = prompt(source, clue);
        String ru = translate(input, wanted);
        long elapsed = SystemClock.elapsedRealtime() - t;
        if (engine.cancel || TranslationService.cancelled || ticket != wanted)
          return;
        final boolean accepted = Translation.accepts(source, ru, clue, fixed, opus);
        String updated = accepted
            ? (draft ? "≈ Черновик · " : "") + Digits.check(source, ru) + "\n" + source
            : before;
        SubtitleService a = SubtitleService.service;
        if (a == null)
          return;
        a.h.post(() -> {
          if (ticket != wanted || TranslationService.cancelled || SubtitleService.service != a
              || !engine.sessionToken.accepting)
            return;
          int target = 0;
          if (accepted) {
            CaptionHistory.replaceLine(before, who + "HY · " + updated);
            target = a.refineRow(engine.sessionToken, id, at, draft, updated, who);
          }
          boolean visible = target != 0;
          long lag = SystemClock.elapsedRealtime() - engine.start - stamp;
          Log.i("DenwaLive",
              BuildInfo.TAG + " HY id=" + id + " ms=" + elapsed + " lag=" + lag + " visible=" + visible
                  + " ok=" + accepted);
        });
      } catch (Throwable t) {
        Log.w("DenwaLive", "HY decode", t);
      } finally {
        runningId = 0;
      }
    }));
  }
  void finish() throws InterruptedException {
    lane.shutdown();
    if (engine.cancel) {
      stopJobs();
      return;
    }
    long deadline = SystemClock.elapsedRealtime() + 14000;
    while (!lane.awaitTermination(200, TimeUnit.MILLISECONDS)) {
      if (!engine.cancel && !TranslationService.cancelled && SystemClock.elapsedRealtime() < deadline) {
        continue;
      }
      stopJobs();
      break;
    }
  }
  void close() {
    if (!lane.isTerminated())
      ticket = bump();
    stopJobs();
  }
}
