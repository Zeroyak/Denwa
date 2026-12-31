package jp.denwa.miccheck;
import static jp.denwa.miccheck.RecognitionText.*;
import static jp.denwa.miccheck.Translation.*;

import android.os.*;
import android.util.Log;
import java.util.*;
import java.util.concurrent.*;

final class Engine extends SpeechSession {
  static native String init(String dir);
  static native long newGate();
  static native float probability(long gate, short[] frame);
  static native void freeGate(long gate);
  static synchronized native String stream(short[] b, int offset, boolean last, String context);
  static String root;

  static synchronized native String tiny(String dir, short[] b, String hint);
  static String recognize(short[] b, String hint) throws Exception {
    org.json.JSONArray groups = new org.json.JSONArray(tiny(root, b, hint));
    StringBuilder out = new StringBuilder();
    for (int i = 0; i < groups.length(); i++) {
      org.json.JSONArray words = groups.getJSONArray(i);
      for (int k = 0; k < words.length(); k++) out.append(words.getJSONObject(k).getString("text"));
    }
    return out.toString().trim().replace("。.", "。");
  }
  static native String translate(String ja);
  static long now() {
    return SystemClock.elapsedRealtime();
  }
  // Session methods
  @Override
  long elapsedMs() {
    return now() - start;
  }
  @Override
  float speechProbability(short[] frame) {
    return probability(gate, frame);
  }
  boolean eco, promptOn;
  java.util.function.IntSupplier thermal = () -> 0;
  int lastDraftVoice, lastVoiceId;
  String agePrompt = "";
  int ageAt = -10000;
  boolean allowHy(String s) {
    int level = thermal.getAsInt();
    if (level >= 3)
      return false;
    return !(eco || level >= 2) || Digits.economical(s);
  }
  final SpeakerProfiles voices = Voices.profiles();
  String name() {
    return "TinyASR";
  }
  long gate;
  SessionToken sessionToken;
  HyTranslator refine;
  final RecognitionText recognition = new RecognitionText(new Stream(), Engine::now);
  final long start;
  static ExecutorService worker() {
    return new ThreadPoolExecutor(1, 1, 0, TimeUnit.MILLISECONDS, new ArrayBlockingQueue<Runnable>(4),
        new ThreadPoolExecutor.DiscardOldestPolicy());
  }
  final ExecutorService pool = worker(), mt;
  final Map<String, String> cache = new LinkedHashMap<String, String>(128, 0.75f, true) {
    protected boolean removeEldestEntry(Map.Entry<String, String> item) {
      return size() > 128;
    }
  };
  volatile boolean cancel;
  Engine(long start) {
    this.start = start;
    gate = newGate();
    mt = worker();
  }
  void feed(short[] frame) {
    feed(frame, 0);
  }
  void feed(short[] frame, int feedLateMs) {
    acceptFrame(frame, feedLateMs);
  }
  void finish() throws InterruptedException {
    if (voice >= 6 && !cancel)
      submit(true);
    pool.shutdown();
    if (!pool.awaitTermination(20, TimeUnit.SECONDS)) {
      close();
      return;
    }
    mt.shutdown();
    if (!mt.awaitTermination(12, TimeUnit.SECONDS))
      close();
    if (refine != null)
      refine.finish();
  }
  void close() {
    cancel = true;
    voices.clear();
    pool.shutdownNow();
    mt.shutdownNow();
    if (refine != null)
      refine.close();
    stream(null, 0, true, "");
    if (gate != 0) {
      freeGate(gate);
      gate = 0;
    }
  }
  // Only the translation worker publishes results, in recognition order.
  final Conversation chat = new Conversation();
  int previousSpeaker;
  final Map<Integer, String> contexts = new HashMap<>();
  String old = "";
  void submit(boolean done) {
    final int beginMs = firstSpeech;
    final int voiced = voice, i = id, len = last, pauseMs = quiet * 50, audioMs = (frames - quiet) * 50;
    final long stamp = at, q = now();
    if (done)
      finalQueued = i;
    final boolean overlapped = overlapId == i;
    final short[] b = Arrays.copyOf(audio, (done ? Math.min(count, last + 4) : last) * 800);
    pool.execute(() -> {
      try {
        if (cancel || (!done && (finalQueued >= i || now() - q > 600)))
          return;
        if (done && finalQueued > i && now() - q > 1800) {
          Log.i("DenwaLive", BuildInfo.TAG + " dropped stale ASR " + i);
          return;
        }
        RecognitionText.Hypothesis h = recognition.decode(
            i, b, done, overlapped, stamp, mode.equals("call"), chat, q, thermal, eco);
        long a = now();
        if (cancel || !recognition.publish(i, h.text, done, pauseMs, a, stamp))
          return;
        Cue cue = new Cue(i, done, h.text, audioMs);
        cue.startMs = beginMs;
        if (speakers) {
          cue.speaker = voices.match(b, len * 800, audioMs, voiced);
          cue.voiceMs = now() - a;
        }
        mt.execute(() -> render(cue, stamp, a + cue.voiceMs));
      } catch (Throwable err) {
        Log.e("DenwaLive", BuildInfo.TAG + " recognition", err);
      }
    });
  }
  static final class Cue {
    final int id, at;
    final boolean done;
    final String ja;
    int startMs, speaker;
    long voiceMs;
    Cue(int id, boolean done, String ja, int at) {
      this.id = id;
      this.done = done;
      this.ja = ja;
      this.at = at;
    }
  }
  String prior = "";
  final Map<Integer, Long> stamps = new HashMap<>();
  final Map<Integer, String> rules = new HashMap<>();
  void saveTurn(int id, int at, String ja, String text, long stamp, boolean draft, boolean suspicious) {
    if (at - lastTurn > 10500)
      prior = "";
    String who = Voices.label(labels.getOrDefault(at, 0));
    String before = who + (draft ? "≈ Черновик · " : "") + text;
    CaptionHistory.save(before);
    if (!draft)
      lastSaved = before;
    String ctx = who;
    prior = ja.length() <= 56
        ? ja
        : ja.substring(ja.offsetByCodePoints(0, Math.max(0, ja.codePointCount(0, ja.length()) - 56)));
    lastTurn = at;
    previousSpeaker = labels.getOrDefault(at, 0);
    if (refine != null && allowHy(ja) && eligible(ja, rules.get(at)) && (!draft || suspicious)
        && suspicious)
      refine.submit(id, at, ja, before, stamp, ctx, draft, rules.get(at), text.split("\\n", 2)[0],
          promptOn ? contexts.getOrDefault(at, "") : "");
  }
  String lastSaved;
  int joinAt, joinStart, joinVoice;
  String joinText = "";

  final Set<Integer> risky = new HashSet<>();
  final Map<Integer, Integer> labels = new HashMap<>();
  int lastTurn;
  void render(Cue x, long stamp, long ready) {
    try {
      int i = x.id;
      boolean done = x.done;
      if (cancel || (!done && (finalQueued >= i || now() - ready > 750)))
        return;
      String split = turns.separate(i, x.ja, x.speaker, labels);
      // A room hypothesis immediately before the final often has an extra zero.
      if (!done && Conversation.apartment(prior)
          && (!Conversation.room(split).isEmpty() || Conversation.uncertain(split)))
        return;
      int topic = chat.detect(split, done);
      String ja = Conversation.correct(topic, Digits.normalizeSpeech(split));
      if (!done) {
        boolean change =
            lastVoiceId == i && x.speaker > 0 && lastDraftVoice > 0 && lastDraftVoice != x.speaker;
        gapFrames = Turns.gap(ja, change);
        gapId = i;
        if (x.speaker > 0) {
          lastDraftVoice = x.speaker;
          lastVoiceId = i;
        }
      }
      if (ja.matches(".{3,}(?:[?？]|ですか。|ますか。)$"))
        questionId = i;
      if (questionId == i && Conversation.apartment(ja))
        roomQuestionId = i;
      int inferred = turns.infer(x.at, ja, x.speaker);
      int speaker = turns.lock(i, x.at, ja, inferred, labels);

      int replaced = 0;
      if (done && joinAt > 0 && x.startMs >= joinAt && x.startMs - joinAt <= 650
          && x.at - joinStart <= 7000 && speaker > 0 && speaker == joinVoice && !Turns.shortAnswer(ja)
          && !ja.startsWith(joinText) && (turns.segment != i || turns.drafts.isEmpty())) {
        replaced = joinAt;
        ja = joinText + ja;
      }
      if (refine != null)
        refine.advance(i);
      String prev = prior;
      for (Turns.Item item : turns.drafts)
        if (turns.segment == i && item.at < x.at)
          prev = item.ja;
      int whoBefore = previousSpeaker;
      if (turns.segment == i && !turns.drafts.isEmpty())
        whoBefore = labels.getOrDefault(turns.drafts.get(turns.drafts.size() - 1).at, 0);
      if (x.at - lastTurn > 10500 && turns.segment != i)
        prev = "";
      if (whoBefore == speaker && previousSpeaker != speaker
          && prior.matches(".*(?:[?？]|ですか。|ますか。)$") && x.at - lastTurn <= 6500) {
        whoBefore = previousSpeaker;
        prev = prior;
      }
      if (chat.enabled && x.at >= ageAt && x.at - ageAt < 5500
          && Turns.key(ja).matches(
              "(?:はい|えっと|ええと)?[0-9一二三四五六七八九十]+(?:度?でもうすぐ|度もうすぐ|歳|才|です|$).*"))
        prev = agePrompt;
      if (done) {
        if (ja.matches(".*(?:年齢|何歳|何才|いくつ).*")) {
          ageAt = x.at;
          agePrompt = ja;
        } else if (!Turns.key(ja).matches("はい|えっと|ええと|ええ|あの"))
          ageAt = -10000;
      }
      boolean reply = chat.enabled && whoBefore > 0 && speaker > 0 && whoBefore != speaker;
      String fixed = Conversation.rule(topic, ja, prev, reply);
      if (fixed == null)
        fixed = Digits.exact(ja, prev);
      if (fixed != null && prev.matches(".*(?:何歳|何才|年齢).*")
          && Turns.key(ja).matches("[0-9一二三四五六七八九十]+(?:歳|才)?(?:です)?") && turns.twoVoices
          && whoBefore > 0 && speaker == whoBefore) {
        speaker = 3 - whoBefore;
      }
      String clue = Conversation.hint(topic, prev, ja, reply);
      boolean turnCut = turns.boundary(i, x.at, ja, speaker, labels);
      if (fixed == null)
        fixed = Digits.phrase(ja);
      Result r =
          fixed != null ? new Result(fixed, 0, 0) : direct(ja, cache, Engine::translate);
      String ru = fixed != null ? fixed : r.text;
      if (cancel || ru.isEmpty() || (!done && finalQueued >= i))
        return;
      boolean suspicious = fixed == null && Digits.suspicious(ja, ru);
      String text = (fixed == null ? Digits.check(ja, ru) : ru) + "\n" + ja;
      if (!done && text.equals(old) && !turnCut)
        return;
      if (!text.equals(old)) {
        old = text;
      }
      TranslationService.hasText = true;
      stamps.put(x.at, stamp);
      contexts.put(x.at, clue);
      if (fixed != null)
        rules.put(x.at, fixed);
      turns.show(i, ja, text, x.at, done);
      if (done && turns.finalAt < x.at && labels.getOrDefault(turns.finalAt, 0) > 0)
        speaker = labels.get(turns.finalAt);
      labels.put(x.at, speaker);
      if (suspicious)
        risky.add(x.at);
      int revisedAt = turns.revisit(x.at, ja, speaker);
      if (revisedAt > 0 && lastSaved != null && lastSaved.startsWith(Voices.label(-1))) {
        CaptionHistory.replaceLine(lastSaved,
            Voices.label(turns.pendingVoice) + lastSaved.substring(Voices.label(-1).length()));
      }
      if (done)
        turns.observe(x.at, ja, speaker);
      SubtitleService.caption(Voices.label(speaker) + TranslationService.stage + name() + " · " + i
              + (done ? "   ✓" + (turns.saved > 0 ? "  ≈ " + turns.saved : "") : "   …") + "\n" + text,
          i, x.at, done ? turns.finalAt : x.at, speaker, done, turns.times, turnCut, revisedAt,
          turns.pendingVoice, replaced, sessionToken);
      if (done) {
        if (replaced > 0)
          CaptionHistory.discard(lastSaved);
        joinAt = turns.kept.isEmpty() && Turns.linked(ja) && !ja.matches(".*[?？]$") && speaker > 0
                && ja.length() <= 24
            ? x.at
            : 0;
        joinStart = replaced > 0 ? joinStart : x.startMs;
        joinVoice = speaker;
        joinText = ja.replaceFirst("[、。,.]+$", "");
        boolean placed = false;
        for (Turns.Item k : turns.kept) {
          if (!placed && turns.finalAt < k.at) {
            saveTurn(i, x.at, ja, text, stamp, false, suspicious);
            placed = true;
          }
          saveTurn(i, k.at, k.ja, k.text, stamps.get(k.at), true, risky.contains(k.at));
        }
        if (!placed)
          saveTurn(i, x.at, ja, text, stamp, false, suspicious);
        old = "";
        contexts.clear();
        stamps.clear();
        risky.clear();
        rules.clear();
        labels.clear();
      }
    } catch (Throwable err) {
      Log.e("DenwaLive", BuildInfo.TAG + " translation", err);
    }
  }
}
