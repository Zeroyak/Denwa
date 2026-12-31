package jp.denwa.miccheck;

import java.util.*;

/**
 * One session per audio source. The caller supplies 50 ms mono frames at 16 kHz.
 * submit must snapshot the active samples before returning to the capture thread.
 */
abstract class SpeechSession {
  abstract long elapsedMs();
  abstract float speechProbability(short[] frame);
  abstract void submit(boolean done);

  int firstSpeech, low;
  volatile int gapId, gapFrames;
  boolean joined;

  boolean speech, internalPause;
  int overlapId;
  final ArrayDeque<short[]> pre = new ArrayDeque<>();
  final short[] audio = new short[160 * 800];
  volatile int questionId, roomQuestionId = -1;
  int count, voice, quiet, prev, last, id = 1;
  long at;
  volatile int finalQueued;
  long preceding, tail, quietPeak;
  int pauseFrames() {
    // Compare the last two speech frames with the quiet tail. A hard cut can be an internal gap.
    boolean fade = preceding > tail * 3 && tail < 800L * 850 * 850;
    if (!fade)
      return prev == 0 ? 3 : 6;
    if (quietPeak < 800L * 135 * 135)
      return 2;
    if (quietPeak < 800L * 180 * 180)
      return 3;
    return 5;
  }
  boolean speakers;
  String mode = "call";
  int frames;
  final Turns turns = new Turns();

  final void acceptFrame(short[] frame, int feedLateMs) {
    frames++;
    long energy = 0;
    for (short v : frame) energy += v * v;
    float p = speechProbability(frame);
    boolean loud = p<0 ? energy> 40000L * 800 : p >= (speech ? 0.19f : 0.40f);
    // VAD hangover can span an entire short pause. Use the noise floor only in a dialogue.
    boolean dialog = speakers && turns.twoVoices && !mode.equals("device");
    if (count == 0 && energy == 0)
      loud = false;
    if (dialog && voice >= 6 && energy < 800L * 45 * 45) {
      low++;
      loud = false;
    } else
      low = 0;
    speech = loud;
    if (count == 0 && !loud) {
      pre.add(frame);
      if (pre.size() > 11)
        pre.remove();
      return;
    }
    while (!pre.isEmpty()) System.arraycopy(pre.remove(), 0, audio, count++ * 800, 800);
    System.arraycopy(frame, 0, audio, count++ * 800, 800);
    if (loud) {
      if (voice == 0)
        firstSpeech = (frames - 1) * 50;
      if (quiet >= 4)
        internalPause = true;
      if (quiet >= 3 && voice > 0)
        joined = true;
      preceding = quiet == 0 ? tail : 0;
      tail = energy;
      quietPeak = 0;
      voice++;
      last = count;
      at = Math.max(0, elapsedMs() - feedLateMs);
      quiet = 0;
    } else {
      quiet++;
      quietPeak = Math.max(quietPeak, energy);
    }
    // Both passes cut at the same audio cues, independent of recognition speed.
    boolean split = count >= 160;
    // 350 ms after a short turn or clean fade, 500 ms otherwise.
    // Long speech gets a chance to break at the next 250 ms gap.
    int gap = count >= 108 ? 5 : (voice <= 44 || pauseFrames() <= 3 ? 7 : 10);
    // A telephone announcement with internal pauses benefits from more context.
    if (mode.equals("call") && internalPause && count < 108)
      gap = 13;
    // Hold a continuation in the same decoder and subtitle row until its clause ends.
    if (dialog && voice >= 6) {
      gap = gapId == id ? gapFrames : (questionId == id ? 4 : voice <= 12 ? 5 : 6);
      if (count >= 145)
        gap = Math.min(gap, 5);
    }
    if (roomQuestionId == id && !mode.equals("device"))
      gap = Math.min(gap, 4);
    boolean end = quiet >= gap || split;
    // Wait for a short intra-word gap to close before decoding an extension.
    int pause = pauseFrames();
    if (voice >= 6
        && (end || (last - prev >= 8 && loud)
            || (quiet == pause && voice >= 18 && last - prev >= 10))) {
      submit(end);
      prev = last;
    }
    if (end) {
      if (voice >= 6)
        id++;
      if (split && quiet < 5) {
        overlapId = id;
        for (int k = count - 7; k < count; k++)
          pre.add(Arrays.copyOfRange(audio, k * 800, (k + 1) * 800));
      } else {
        for (int k = count - Math.min(quiet, 5); k < count; k++)
          pre.add(Arrays.copyOfRange(audio, k * 800, (k + 1) * 800));
      }
      joined = false;
      internalPause = false;
      count = voice = quiet = prev = last = 0;
      preceding = tail = quietPeak = 0;
    }
  }
}
