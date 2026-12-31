package jp.denwa.miccheck;

import java.util.function.IntSupplier;
import java.util.function.LongSupplier;

/** Decoder text state belongs to one recognizer lane. */
final class RecognitionText {
  static String trimOverlap(String prev, String next) {
    String a = prev.replaceAll("[。！？、,.!?]+$", "");
    for (int n = Math.min(12, Math.min(a.length(), next.length() - 1)); n >= 2; n--)
      if (a.endsWith(next.substring(0, n)))
        return next.substring(n).replaceFirst("^[、。]", "");
    return next;
  }
  int draftId;
  String draft = "";
  long lastDraft;
  static final java.util.regex.Pattern LOOP = java.util.regex.Pattern.compile("(.{3,24}?)\\1{2,}");
  static String clean(String text) {
    text = text.replace('\n', ' ').trim();
    java.util.regex.Matcher m = LOOP.matcher(text);
    if (m.find())
      return text.substring(0, m.start()) + m.group(1);
    int n = text.length();
    if (n >= 12 && n % 2 == 0 && text.regionMatches(0, text, n / 2, n / 2))
      return text.substring(0, n / 2);
    return text;
  }
  static boolean unfinished(String t) {
    return t.matches(".*[、，,のをがにへでとやはもてし]$");
  }
  boolean stable(int i, String text, int pause, long time) {
    String before = i == draftId ? draft : "";
    draft = text;
    draftId = i;
    if (text.length() < 3 && !Turns.useful(text))
      return false;
    int common = 0;
    while (common < Math.min(text.length(), before.length())
        && text.charAt(common) == before.charAt(common))
      common++;
    if (pause < 100 && (common < 2 || time - lastDraft < 540))
      return false;
    lastDraft = time;
    return true;
  }
  static String remember(String context, String current) {
    if (current.length() < 3 || current.length() > 85 || context.endsWith(current))
      return context;
    String next = context + current;
    return next.substring(
        next.offsetByCodePoints(0, Math.max(0, next.codePointCount(0, next.length()) - 56)));
  }

  interface Decoder {
    String recognize(short[] pcm, String hint) throws Exception;
    String push(int id, short[] pcm, boolean done, String hint) throws Exception;
    void reset();
  }

  static final class Hypothesis {
    final String text, original;
    final boolean fallback, checked;
    Hypothesis(String text, String original, boolean fallback, boolean checked) {
      this.text = text;
      this.original = original;
      this.fallback = fallback;
      this.checked = checked;
    }
  }

  private final Decoder decoder;
  private final LongSupplier clock;
  private String context = "", lastFinal = "", previousJa = "";
  private long contextAt;
  private int lastFinalId, previousId;

  RecognitionText(Decoder decoder, LongSupplier clock) {
    this.decoder = decoder;
    this.clock = clock;
  }

  Hypothesis decode(int i, short[] b, boolean done, boolean overlapped, long stamp, boolean call,
      Conversation chat, long queued, IntSupplier thermal, boolean eco) throws Exception {
    if (stamp - contextAt > 10500)
      context = "";
    String hint = call ? "電話での通話、接続試験。" + context : context;
    String candidate = "";
    if (done) {
      candidate = decoder.recognize(b, hint);
      if (!candidate.isEmpty())
        decoder.reset();
    }
    boolean fallback = done && candidate.isEmpty();
    if (candidate.isEmpty())
      candidate = decoder.push(i, b, done, hint);
    String cleaned = clean(candidate);
    String initial = cleaned;
    boolean checked = false;
    if (done && b.length <= 64000 && Conversation.apartment(lastFinal)
        && Conversation.uncertain(cleaned)) {
      String agreed = "";
      for (int pad : new int[] {1600, 3200, 800}) {
        short[] shifted = new short[b.length + pad];
        System.arraycopy(b, 0, shifted, pad, b.length);
        String alt = clean(decoder.recognize(shifted, "部屋番号、号室。"));
        String number = Conversation.room(alt);
        if (number.isEmpty())
          continue;
        if (agreed.equals(number)) {
          cleaned = alt;
          break;
        }
        if (!agreed.isEmpty())
          break;
        agreed = number;
      }
    }
    // At most one extra decode for a doubtful short phrase, outside the room-number path.
    if (done && b.length <= 72000 && clock.getAsLong() - queued < 850 && thermal.getAsInt() < 2 && !eco
        && !Conversation.apartment(lastFinal)) {
      int topic = chat.manual > 0 ? chat.manual : chat.topic;
      String lex = chat.vocabulary();
      if (Conversation.suspect(topic, cleaned) || cleaned.isEmpty()) {
        checked = true;
        short[] shifted = new short[b.length + 2400];
        System.arraycopy(b, 0, shifted, 1600, b.length);
        String alt = clean(decoder.recognize(shifted, lex));
        if (!alt.isEmpty() && !Conversation.suspect(topic, alt) && !alt.equals(lex)
            && (cleaned.isEmpty()
                || Conversation.confidence(alt, lex) > Conversation.confidence(cleaned, lex)
                    && Digits.scan(alt).equals(Digits.scan(cleaned))))
          cleaned = alt;
      }
    }
    String raw = overlapped && lastFinalId + 1 == i ? trimOverlap(lastFinal, cleaned) : cleaned;
    if (done) {
      lastFinal = raw;
      lastFinalId = i;
    }
    return new Hypothesis(raw, initial.equals(cleaned) ? null : initial, fallback, checked);
  }

  boolean publish(int i, String raw, boolean done, int pauseMs, long time, long stamp) {
    if (raw.isEmpty())
      return false;
    if (!done && !stable(i, raw, pauseMs, time))
      return false;
    if (!done && previousId == i && raw.equals(previousJa))
      return false;
    if (done) {
      context = remember(context, raw);
      contextAt = stamp;
    }
    previousJa = raw;
    previousId = i;
    return true;
  }
}
