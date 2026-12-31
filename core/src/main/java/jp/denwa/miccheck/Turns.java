package jp.denwa.miccheck;
import java.util.*;

// Owned by the translation worker. Keep tentative evidence separate from ASR finals.
final class Turns {
  static class Item {
    final String ja, text, key;
    final int at;
    Item(String ja, String text, int at) {
      this.ja = ja;
      this.text = text;
      this.at = at;
      key = key(ja);
    }
  }
  static String key(String s) {
    return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFKC)
        .replaceAll("[、。,.！？!?\\s]", "");
  }
  static boolean useful(String s) {
    return s.matches(
               ".*(?:です|ます|ました|でした|ください|ません|ありがとう|もしもし|はい|いいえ|歳|円|時|分|人)[。！!]*$")
        || s.matches(".{2,}[?？]$") || s.matches("[0-9０-９一二三四五六七八九〇十ー-]+[。]?")
        || (s.length() >= 5 && s.endsWith("。") && !Digits.scan(s).isEmpty());
  }
  static boolean linked(String s) {
    String k = key(s);
    return k.matches(
               ".*(?:を|の|て|ので|から|けど|ですが|仕事で|なら|それでは|えっと|それで|時まで|について|もうすぐ)$")
        || (k.endsWith("は") && !k.endsWith("こんにちは") && !s.matches(".*[?？]$"));
  }
  static boolean shortAnswer(String s) {
    return key(s).matches("はい|いいえ|まだです|そうです|ええ|うん|結構です|わかりました|分かりました");
  }
  static int gap(String s, boolean change) {
    if (change)
      return 3;
    if (s.matches(".*(?:[?？]|ですか。?|ますか。?|しょうか。?)$"))
      return 4;
    if (shortAnswer(s))
      return 5;
    if (linked(s))
      return 10;
    if (!Digits.scan(s).isEmpty())
      return 9;
    return 6;
  }
  static boolean numberUpdate(Item x, String full, int at) {
    if (at < x.at || at - x.at > 2200)
      return false;
    List<String> a = Digits.scan(x.ja), b = Digits.scan(full);
    if (a.isEmpty() || b.isEmpty() || a.equals(b))
      return false;
    String k = key(full);
    if (x.key.contains("もうすぐ") && k.contains("もうすぐ") && a.get(0).equals(b.get(0)))
      return true;
    String clock =
        "(?:今日|明日)?(?:の)?(?:朝|夜|午前|午後)?の?[0-9一二三四五六七八九十]+(?:時|:)[0-9一二三四五六七八九十半]*分?(?:です|になります)?";
    if (x.key.matches(clock) && k.matches(clock) && a.get(0).equals(b.get(0)))
      return true;
    String shape = "(?:円|月|日|時|号室|分)";
    return x.key.matches(".*" + shape + "(?:です)?")
        && Digits.NUM.matcher(x.key).replaceAll("#").equals(Digits.NUM.matcher(k).replaceAll("#"))
        && at - x.at < 1000;
  }
  static boolean sameNumber(String a, String b) {
    List<String> numbers = Digits.scan(a);
    return !numbers.isEmpty() && numbers.equals(Digits.scan(b));
  }
  static boolean covered(Item x, String s) {
    String k = key(s);
    return Conversation.repeated(x.ja, s) || k.contains(x.key)
        || (x.ja.matches(".*[0-9０-９].*") && sameNumber(x.ja, s) && x.key.length() <= 7);
  }
  static boolean revision(Item x, Item y) {
    int n = 0;
    while (n < Math.min(x.key.length(), y.key.length()) && x.key.charAt(n) == y.key.charAt(n)) n++;
    return n >= 2 && n * 2 >= Math.min(x.key.length(), y.key.length()) && y.at - x.at <= 2400;
  }
  // Only split when the first part was already heard as a complete turn.
  String separate(int id, String ja, int voice, Map<Integer, Integer> labels) {
    if (id != segment)
      return ja;
    for (int j = drafts.size() - 1; j >= 0; j--) {
      Item x = drafts.get(j);
      int prior = labels.getOrDefault(x.at, 0);
      String start = x.ja.replaceAll("[。！？!?、]+$", "");
      if (!ja.startsWith(start))
        continue;
      if (start.matches("はい|いいえ|まだです|そうです|大丈夫です") && prior > 0 && voice > 0
          && prior != voice) {
        String other = ja.substring(start.length()).replaceFirst("^[、。！？!?, ]+", "");
        if (other.length() >= 3) {
          exchanged.add(x.at);
          return other;
        }
      }
      if (start.length() < 3)
        continue;
      String tail = ja.substring(start.length());
      if (!tail.matches("[、。！？!?,].{2,}")) {
        if (prior > 0 && voice > 0 && prior != voice && atLeastAnswer(start)
            && tail.matches("(?:では|それでは|次に|お名前|お子|ご主人|何時|いつ|どこ|部屋番号).{1,}"))
          return tail;
        continue;
      }
      if ((voice > 0 && prior > 0 && voice != prior)
          || (start.matches(".*(?:ます|です|ました|ません)$")
              && tail.matches(".*(?:ですか|ますか|[?？])[。?？]*$")))
        return tail.replaceFirst("^[、。！？!?, ]+", "");
    }
    return ja;
  }
  int lock(int id, int at, String ja, int voice, Map<Integer, Integer> labels) {
    if (segment != id)
      return voice;
    String k = key(ja);
    for (Item x : seen) {
      int old = labels.getOrDefault(x.at, 0);
      if (old <= 0 || at - x.at > 4000)
        continue;
      if (x.key.equals(k) || (sameNumber(x.ja, ja) && k.length() <= 8 && x.key.length() <= 8)
          || (x.key.length() >= 5 && k.startsWith(x.key) && at - x.at < 1600))
        return old;
    }
    return voice;
  }
  static boolean atLeastAnswer(String s) {
    return s.matches(".*(?:ます|です|ました|ません|はい|いいえ|ください)$");
  }
  final Set<Integer> exchanged = new HashSet<>();
  boolean boundary(int id, int at, String ja, int voice, Map<Integer, Integer> labels) {
    if (segment != id || seen.isEmpty())
      return false;
    Item x = seen.get(seen.size() - 1);
    int prev = labels.getOrDefault(x.at, 0);
    if (covered(x, ja) || revision(x, new Item(ja, "", at)))
      return false;
    boolean flip = voice > 0 && prev > 0 && voice != prev;
    if (flip && useful(x.ja))
      exchanged.add(x.at);
    return useful(x.ja) && (flip || at - x.at >= 650);
  }
  int questionAt = -10000, asker, answerAt = -10000;
  volatile boolean twoVoices;
  int infer(int at, String ja, int voice) {
    String k = key(ja);
    boolean asks = ja.matches(".*[?？]$") || k.endsWith("ですか") || k.endsWith("ますか");
    if (voice > 0) {
      if (previousVoice > 0 && previousVoice != voice)
        twoVoices = true;
      if (asker > 0 && voice != asker)
        twoVoices = true;
      if (asks) {
        questionAt = at;
        asker = voice;
        answerAt = -10000;
      } else if (asker > 0 && voice != asker && at - questionAt <= 3500
          && k.matches("[0-9一二三四五六七八九十百]+(?:歳|号室)?(?:です)?"))
        answerAt = at;
      else if (at > answerAt && answerAt >= questionAt)
        questionAt = answerAt = -10000;
    }
    if (voice > 0 && !asks && asker > 0 && voice != asker && at - questionAt <= 3500
        && Conversation.uncertain(ja))
      answerAt = at;
    // Only assign a short response after a known invitation, question or name request.
    if (voice == -1 && twoVoices && previousVoice > 0 && at > previousAt && at - previousAt <= 2400) {
      if (previousQuestion
          && k.matches(
              "はい|いいえ|まだです|ええ|そうですね|大丈夫です|結構です|わかりました|分かりました"))
        return 3 - previousVoice;
      if (previousKey.matches(".*(?:予約できます|いかがですか|よろしいですか)")
          && k.matches("はい|いいえ|お願いします"))
        return 3 - previousVoice;
      if (previousKey.matches(".*(?:お名前|氏名).*(?:教えてください|お願いします)")
          && k.matches("[一-龯ァ-ヶ]{1,5}です"))
        return 3 - previousVoice;
    }
    if (voice != -1 || !twoVoices || asker == 0 || at - questionAt > 3000 || at <= questionAt || asks)
      return voice;
    if (answerAt > questionAt && at > answerAt)
      return at - answerAt <= 1500 && k.equals("はい") ? asker : voice;
    if (k.matches(
            "はい|いいえ|そうです|結婚してます|結婚しています|大丈夫です|[0-9一二三四五六七八九十百]+(?:歳|号室)?(?:です)?"))
      return 3 - asker;
    return voice;
  }
  int previousVoice, previousAt, pendingAt, pendingVoice;
  boolean previousQuestion, pendingReply;
  String previousKey = "";
  // A short unresolved continuation can be labelled once the next turn arrives.
  int revisit(int at, String ja, int voice) {
    int revised = 0;
    if (pendingAt > 0 && at > pendingAt && at - pendingAt <= 3200 && voice > 0
        && (pendingReply || voice == pendingVoice))
      revised = pendingAt;
    if (pendingAt > 0 && pendingVoice == 0 && voice > 0 && at > pendingAt && at - pendingAt <= 2350
        && !ja.matches(".*[?？]$")) {
      pendingVoice = voice;
      revised = pendingAt;
    }
    if (voice > 0)
      pendingAt = 0;
    return revised;
  }
  void observe(int at, String ja, int voice) {
    String k = key(ja);
    pendingAt = 0;
    pendingReply = false;
    if (twoVoices && voice == -1 && previousVoice > 0 && previousQuestion && at > previousAt
        && at - previousAt <= 2300
        && k.matches("ええ|うん|そうですね|お願いします|わかりました|分かりました|はい|いいえ")) {
      pendingAt = at;
      pendingVoice = 3 - previousVoice;
      pendingReply = true;
    }
    if (voice == -1 && previousVoice > 0 && at > previousAt && at - previousAt <= 1800
        && k.length() >= 2 && k.length() <= 6
        && (previousKey.endsWith(k)
            || (k.endsWith("は") && previousKey.endsWith(k.substring(0, k.length() - 1) + "が")))
        && k.matches(".*[がはのでをとに]")) {
      pendingAt = at;
      pendingVoice = previousVoice;
    }
    if (twoVoices && voice == -1 && pendingAt == 0 && !previousKey.equals(k)
        && k.matches("それでは|それなら|では|えっと|今日は|はい|いいえ|あの")) {
      pendingAt = at;
      pendingVoice = 0;
    }
    previousQuestion = ja.matches(".*[?？]$") || k.endsWith("ですか") || k.endsWith("ますか");
    previousKey = k;
    previousAt = at;
    previousVoice = voice;
  }
  int finalAt;
  final List<Item> kept = new ArrayList<>(), seen = new ArrayList<>();
  int segment, eligible, missing, saved, numberSaved;
  String times = "-";
  final List<Item> drafts = new ArrayList<>();
  void show(int id, String ja, String text, int at, boolean done) {
    if (segment != id) {
      drafts.clear();
      exchanged.clear();
      seen.clear();
      kept.clear();
      segment = id;
    }
    eligible = missing = saved = numberSaved = 0;
    times = "-";
    if (!done) {
      seen.add(new Item(ja, text, at));
      if (!useful(ja))
        return;
      Item y = new Item(ja, text, at);
      for (int j = drafts.size() - 1; j >= 0; j--) {
        Item x = drafts.get(j);
        if (covered(x, ja) || (!exchanged.contains(x.at) && revision(x, y)))
          drafts.remove(j);
        else if (x.key.contains(y.key))
          return;
      }
      drafts.add(y);
      return;
    }
    finalAt = at;
    for (Item x : seen)
      if (x.key.equals(key(ja)) || (!Digits.scan(ja).isEmpty() && sameNumber(x.ja, ja))) {
        finalAt = x.at;
        break;
      }
    eligible = drafts.size();
    ArrayList<String> recovered = new ArrayList<>();
    for (Item x : drafts) {
      if (covered(x, ja))
        continue;
      if (!exchanged.contains(x.at) && numberUpdate(x, ja, at)) {
        eligible--;
        continue;
      }
      // A different ending to the same utterance is a correction, not a lost turn.
      if (!exchanged.contains(x.at)
          && !(x.key.matches("はい|いいえ|まだです|そうです") && at - x.at >= 600)
          && ((at - x.at <= 750 && Digits.scan(x.ja).isEmpty() && !x.ja.matches(".*[?？]$"))
              || revision(x, new Item(ja, text, at)))) {
        eligible--;
        continue;
      }
      missing++;
      kept.add(x);
      if (!Digits.scan(x.ja).isEmpty())
        numberSaved++;
      saved++;
      recovered.add(Integer.toString(x.at));
    }
    if (saved > 0)
      times = String.join(",", recovered);
    drafts.clear();
  }
}
