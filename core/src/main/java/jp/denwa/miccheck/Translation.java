package jp.denwa.miccheck;

import java.util.*;

/** OPUS input preparation, memoization and HY-MT acceptance rules. */
final class Translation {
  private Translation() {}
  interface Translator {
    String translate(String text);
  }
  static final class Result {
    final String text;
    final int hits, parts;
    Result(String text, int hits, int parts) {
      this.text = text;
      this.hits = hits;
      this.parts = parts;
    }
  }
  static final java.util.regex.Pattern boundaries = java.util.regex.Pattern.compile("(?<=[。！？!?])");
  static Result direct(String source, Map<String, String> memo, Translator translator) {
    StringBuilder out = new StringBuilder();
    int hits = 0, parts = 0;
    String normalized = source.replaceAll(
        "(?<=です|ます|した)[、, ]*(?=ありがとう|よろしくお願い|お待ちください)", "。");
    for (String item : boundaries.split(normalized)) {
      String part = item.trim();
      if (part.isEmpty() || part.matches("[。！？!?]+"))
        continue;
      parts++;
      // Give the same complete statement a single OPUS input even before ASR supplies its full stop.
      part = java.text.Normalizer.normalize(part, java.text.Normalizer.Form.NFC)
                 .replace('？', '?')
                 .replace('！', '!');
      if (part.matches(".*(?:です|でした|ます|ました|ません|ください)$"))
        part += "。";
      String rendered = memo.get(part);
      if (rendered == null) {
        rendered = translator.translate(part).trim();
        if (!rendered.isEmpty())
          memo.put(part, rendered);
      } else
        hits++;
      if (out.length() > 0)
        out.append(' ');
      out.append(rendered);
    }
    return new Result(out.toString(), hits, parts);
  }
  static boolean eligible(String ja, String fixed) {
    return fixed == null && !Turns.linked(ja) && ja.length() >= 4 && ja.length() <= 120
        && !ja.matches("[0-9０-９一二三四五六七八九〇十百千万年月日時分円歳。、ー -]+");
  }
  static String prompt(String source, String clue) {
    return clue.isEmpty()
        ? source
        : "Context (" + clue + "). Translate only the following line, no comments.\n" + source;
  }
  static boolean accepts(String source, String ru, String clue, String fixed, String opus) {
    boolean usable =
        !ru.isEmpty() && ru.length() < 320 && ru.matches(".*[А-Яа-яЁё].*") && !ru.contains("�");
    boolean mismatch = Digits.risk(source, ru);
    if (Conversation.extra(ru, clue) || mismatch || Digits.meta(ru) || Digits.suspicious(source, ru))
      usable = false;
    return usable && fixed == null && (opus.isEmpty() || !Digits.protect(source, opus, ru));
  }
}
