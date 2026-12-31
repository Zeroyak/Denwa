package jp.denwa.miccheck;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.*;
final class Digits {
  static final String K = "〇一二三四五六七八九";
  static final Pattern NUM = Pattern.compile("[0-9〇一二三四五六七八九十百千万億]+");
  static String value(String token) {
    StringBuilder ascii = new StringBuilder();
    for (char c : token.toCharArray()) {
      int i = K.indexOf(c);
      if (i < 0)
        ascii.append(c);
      else
        ascii.append(i);
    }
    if (ascii.toString().matches("[0-9]+"))
      return ascii.toString();
    long total = 0, part = 0, n = 0;
    for (char c : ascii.toString().toCharArray()) {
      if (c >= '0' && c <= '9') {
        n = n * 10 + (c - '0');
        continue;
      }
      if (c == '万' || c == '億') {
        total += Math.max(1, part + n) * (c == '万' ? 10000L : 100000000L);
        part = 0;
      } else
        part += Math.max(1, n) * (c == '十' ? 10 : c == '百' ? 100 : 1000);
      n = 0;
    }
    return Long.toString(total + part + n);
  }
  static final Map<String, Integer> RU = new HashMap<>();
  static {
    String[] words =
        "ноль один два три четыре пять шесть семь восемь девять десять одиннадцать двенадцать тринадцать четырнадцать пятнадцать шестнадцать семнадцать восемнадцать девятнадцать"
            .split(" ");
    for (int i = 0; i < words.length; i++) RU.put(words[i], i);
    int v = 20;
    for (String w :
        "двадцать тридцать сорок пятьдесят шестьдесят семьдесят восемьдесят девяносто".split(" ")) {
      RU.put(w, v);
      v += 10;
    }
    v = 100;
    for (String w :
        "сто двести триста четыреста пятьсот шестьсот семьсот восемьсот девятьсот".split(" ")) {
      RU.put(w, v);
      v += 100;
    }
    RU.put("одна", 1);
    RU.put("одно", 1);
    RU.put("две", 2);
    RU.put("нуль", 0);
    RU.put("тысяча", 1000);
    RU.put("тысячи", 1000);
    RU.put("тысяч", 1000);
  }
  static String spoken(String s) {
    if (!s.matches("(?s).*[А-Яа-яЁё].*"))
      return s;
    Matcher m = Pattern.compile("[А-Яа-яЁё]+").matcher(s);
    int offset = 0, end = 0, high = 0, part = 0, prev = -1;
    StringBuilder out = new StringBuilder();
    while (m.find()) {
      Integer v = RU.get(m.group().toLowerCase(Locale.ROOT));
      if (v == null)
        continue;
      boolean join = prev > 0 && s.substring(end, m.start()).matches("[ -]+") && v > 0
          && ((v == 1000 && high == 0) || (prev == 1000 && v < 1000) || (prev >= 100 && v < 100)
              || (prev >= 20 && prev < 100 && v < 10));
      if (!join) {
        if (prev >= 0) {
          out.append(high + part);
          offset = end;
        }
        out.append(s, offset, m.start());
        high = part = 0;
      }
      if (v == 1000) {
        high = Math.max(1, part) * 1000;
        part = 0;
      } else
        part += v;
      prev = v;
      end = m.end();
    }
    if (prev < 0)
      return s;
    return out.append(high + part).append(s.substring(end)).toString();
  }
  static final String N = "([0-9〇零一二三四五六七八九十百千万億]+)";
  static String age(int a) {
    return a
        + ((a % 100 >= 11 && a % 100 <= 14)  ? " лет"
                : a % 10 == 1                ? " год"
                : a % 10 >= 2 && a % 10 <= 4 ? " года"
                                             : " лет");
  }
  // Only rewrite complete, unambiguous numeric answers. Leave free text to MT.
  static String exact(String ja, String prev) {
    String s = Normalizer.normalize(ja, Normalizer.Form.NFKC)
                   .replaceAll("(?<=[0-9])[,](?=[0-9]{3}(?:円|,))", "")
                   .replaceAll("[ 。、!！]", "")
                   .replace('零', '〇');
    if (prev.matches(".*(?:年齢|何歳|何才|いくつ).*")) {
      s = s.replaceFirst("^(?:はい|えっと|ええと)", "")
              .replaceFirst("(?<=[0-9])度もうすぐ", "でもうすぐ");
    }
    if (s.matches("(?:朝の|夜の)?[0-9]{1,2}:[0-9]{2}(?:です|になります)?")) {
      String[] hm = s.replaceAll("[^0-9:]", "").split(":");
      int hr = Integer.parseInt(hm[0]), min = Integer.parseInt(hm[1]);
      if (hr < 24 && min < 60)
        return String.format(
            Locale.ROOT, "%02d:%02d", s.startsWith("夜") && hr < 12 ? hr + 12 : hr, min);
    }
    Matcher home =
        Pattern
            .compile(
                N + "(?:歳|才)?の(内気な)?(妹|弟|姉|兄)と(?:二|2|ふた)人(?:暮らし|ぐらし)(?:だ|です)?")
            .matcher(s);
    if (home.matches()) {
      String n = value(home.group(1));
      if (n.matches("[1-9][0-9]?|1[01][0-9]")) {
        String who = home.group(3);
        boolean girl = who.equals("妹") || who.equals("姉");
        String attr = home.group(2) == null ? "" : girl ? "застенчивой " : "застенчивым ";
        return "Живут вдвоём с " + attr + n + (girl ? "-летней " : "-летним ")
            + (girl ? (who.equals("妹") ? "младшей" : "старшей") + " сестрой"
                    : (who.equals("弟") ? "младшим" : "старшим") + " братом")
            + ".";
      }
    }
    Matcher m = Pattern.compile(N + "(?:歳|才)?でもうすぐ" + N + "(?:歳|才)?になります").matcher(s);
    try {
      if (m.matches()) {
        int a = Integer.parseInt(value(m.group(1))), b = Integer.parseInt(value(m.group(2)));
        if (a >= 0 && b == a + 1 && b <= 125)
          return "Сейчас " + age(a) + ", скоро " + age(b) + ".";
      }
      m = Pattern.compile(N + "(歳|才)?(?:です|になります|の)?").matcher(s);
      if (m.matches() && (m.group(2) != null || prev.matches(".*(?:年齢|何歳|何才|いくつ).*"))) {
        int a = Integer.parseInt(value(m.group(1)));
        if (a <= 125)
          return age(a) + ".";
      }
      m = Pattern.compile(N + "円(?:です|になります)?").matcher(s);
      if (m.matches())
        return value(m.group(1)) + " ¥.";
      m = Pattern.compile("(午前|午後)?" + N + "時(?:" + N + "分|半)?(?:です|になります)?").matcher(s);
      if (m.matches()) {
        int h = Integer.parseInt(value(m.group(2))),
            min =
                m.group(3) == null ? (s.contains("半") ? 30 : 0) : Integer.parseInt(value(m.group(3)));
        if (h > 23 || min > 59 || (m.group(1) != null && (h > 12 || h == 0)))
          return null;
        if (m.group(1) != null)
          h = h % 12 + ("午後".equals(m.group(1)) ? 12 : 0);
        return String.format(Locale.ROOT, "%02d:%02d", h, min);
      }
      m = Pattern.compile("(?:" + N + "年)?" + N + "月" + N + "日(?:です|になります)?").matcher(s);
      if (m.matches()) {
        int y = m.group(1) == null ? 2000 : Integer.parseInt(value(m.group(1)));
        if (y < 1000 || y > 9999)
          return null;
        java.time.LocalDate d = java.time.LocalDate.of(
            y, Integer.parseInt(value(m.group(2))), Integer.parseInt(value(m.group(3))));
        return d.format(java.time.format.DateTimeFormatter.ofPattern(
            m.group(1) == null ? "dd.MM" : "dd.MM.yyyy", Locale.ROOT));
      }
    } catch (NumberFormatException | java.time.DateTimeException ex) {
      return null;
    }
    return null;
  }
  static String phrase(String ja) {
    String k = Normalizer.normalize(ja, Normalizer.Form.NFKC).replaceAll("[、。！？?! ,\\s]", "");
    if (k.matches("(?:結婚当初から)?(?:旦那さん|夫|主人)が浮気症(?:で|です)?"))
      return (k.startsWith("結婚当初") ? "С самого начала брака муж" : "Муж") + " постоянно изменяет.";
    if (k.matches("(?:荷物を|お荷物を)?(?:玄関|ドア)の前に(?:置いて|おいて)(?:ください|下さい)"))
      return "Оставьте, пожалуйста, у двери.";
    if (k.matches("(?:その時間(?:帯)?は|その時は)?仕事で家に(?:いません|居ません|おりません)"))
      return (k.startsWith("仕事") ? "Я на работе, меня нет дома."
                                   : "В это время я на работе, меня нет дома.");
    if (k.matches("(?:お届け先|配送先)の住所を確認しても(?:よろしいですか|いいですか)"))
      return "Можно уточнить адрес доставки?";
    switch (k) {
      case "はいありがとうございます":
        return "Да, спасибо.";
      case "はいお願いします":
        return "Да, пожалуйста.";
      case "すみません":
        return "Извините.";
      case "大丈夫です":
        return "Всё в порядке.";
      case "はい大丈夫です":
        return "Да, всё в порядке.";
      case "女房もない":
        return "И жены нет.";
      case "お世話になっております":
        return "Благодарю за сотрудничество.";
      case "少々お待ちいただけますか":
        return "Подождите немного, пожалуйста.";
      case "聞こえますか":
        return "Меня слышно?";
      case "お間違いないですか":
        return "Всё верно?";
      case "お部屋番号は何番ですか":
      case "マンションの部屋番号は何番ですか":
        return "Какой номер квартиры?";
      case "玄関の前に置いてください":
        return "Оставьте у входной двери, пожалуйста.";
      case "ありがとうございます失礼します":
        return "Спасибо, всего доброго.";

      case "結婚してます":
      case "結婚しています":
        return "Я в браке.";
      case "ご主人何歳ですか":
      case "ご主人は何歳ですか":
        return "Сколько лет вашему мужу?";
      case "今結婚してますお一人ですか":
        return "Вы сейчас в браке или живёте одни?";
      case "はい":
        return "Да.";
      case "いいえ":
        return "Нет.";
      case "もしもし":
        return "Алло.";
      case "はいもしもし":
        return "Да, алло.";
      case "ありがとうございます":
      case "ありがとうございました":
        return "Спасибо.";
      case "失礼します":
      case "失礼いたします":
        return "Всего доброго.";
      case "よろしくお願いします":
      case "よろしくお願いいたします":
        return "Заранее спасибо.";
      case "わかりました":
      case "分かりました":
      case "承知しました":
        return "Понятно.";
      case "はい分かりました":
      case "はいわかりました":
      case "はい承知しました":
        return "Да, понятно.";
      case "もう一度お願いします":
      case "もう一度言ってください":
        return "Повторите, пожалуйста.";
      case "少々お待ちください":
      case "ちょっと待ってください":
        return "Подождите немного, пожалуйста.";
      case "お名前を教えてください":
        return "Назовите ваше имя, пожалуйста.";
      case "お電話番号を教えてください":
      case "電話番号を教えてください":
        return "Назовите ваш номер телефона.";
      case "ご住所を教えてください":
      case "住所を教えてください":
        return "Назовите ваш адрес.";
      case "確認します":
      case "確認いたします":
        return "Сейчас проверю.";
      case "ご確認ください":
        return "Проверьте, пожалуйста.";
      case "間違いありません":
      case "はいそうです":
        return "Да, всё верно.";
      case "間違いないですか":
      case "よろしいですか":
        return "Всё верно?";
      case "どんな相談ですか":
      case "どんなご相談ですか":
        return "Какой вопрос вы хотите обсудить?";
      case "お子さんは":
      case "お子様は":
        return "А дети?";
      case "何歳ですか":
      case "年齢を教えてください":
        return "Сколько вам лет?";
      case "最初に年齢を教えてください":
        return "Сначала назовите ваш возраст, пожалуйста.";
      case "接続試験は終了です":
        return "Проверка соединения завершена.";
      case "接続試験は終了ですありがとうございました":
        return "Проверка соединения завершена. Спасибо.";
      case "今お時間よろしいですか":
        return "Вам сейчас удобно говорить?";
      case "折り返しお電話します":
        return "Я перезвоню.";
    }
    Matcher room = Pattern.compile("(" + N + ")号室(?:です)?").matcher(k);
    if (room.matches())
      return "Квартира " + value(room.group(1)) + ".";
    Matcher m =
        Pattern.compile("(?:電話番号は|お電話番号は|電話番号|お電話番号)([0-9ー-]{9,15})(?:です)?")
            .matcher(k);
    if (m.matches() && m.group(1).replaceAll("[ー-]", "").matches("[0-9]{9,11}"))
      return "Телефон " + m.group(1).replace('ー', '-') + ".";
    m = Pattern.compile("(?:住所は|ご住所は)(.{1,35}?)([0-9]+)丁目([0-9]+)番(?:地)?([0-9]+)号(?:です)?")
            .matcher(k);
    if (m.matches())
      return "Адрес " + m.group(1) + " " + m.group(2) + "-" + m.group(3) + "-" + m.group(4) + ".";
    m = Pattern.compile("(?:本日|今日|明日|明後日|昨日)(?:の)?((?:午前|午後)?" + N + "時.*)")
            .matcher(k);
    if (m.matches()) {
      String t = exact(m.group(1), "");
      if (t != null)
        return (k.startsWith("明後日")        ? "Послезавтра"
                       : k.startsWith("明日") ? "Завтра"
                       : k.startsWith("昨日") ? "Вчера"
                                              : "Сегодня")
            + " в " + t;
    }
    return null;
  }
  static String normalizeSpeech(String ja) {
    // Context guards avoid rewriting ordinary uses of ショー, 高座 or 仕様.
    if (ja.matches(".*(?:旦那|夫|彼氏|妻|結婚|浮気癖).*"))
      ja = ja.replace("浮気ショー", "浮気症").replace("浮気性で", "浮気症で");
    if (ja.matches(".*(?:銀行|振込|振り込|預金).*"))
      ja = ja.replace("高座番号", "口座番号");
    if (ja.matches(".*(?:荷物|宅配|配達|配送).*"))
      ja = ja.replace("再拝達", "再配達").replace("不在表", "不在票");
    if (ja.matches(".*(?:病院|診察|予約).*"))
      ja = ja.replace("診察犬", "診察券");
    if (ja.matches(".*(?:宅配|お荷物|配送|配達|受け取り).*"))
      ja = ja.replace("再配立", "再配達")
               .replace("配達自国", "配達時刻")
               .replace("着払いの両金", "着払いの料金");
    if (ja.matches(".*(?:病院|診察|受診|クリニック).*"))
      ja = ja.replace("保険商", "保険証")
               .replace("保険症", "保険証")
               .replace("診察料の支払胃", "診察料の支払い");
    if (ja.matches(".*(?:振込|銀行|預金|引き落とし).*"))
      ja = ja.replace("高座名義", "口座名義")
               .replace("普通余金", "普通預金")
               .replace("振り込み先の高座", "振り込み先の口座");
    if (ja.matches(".*(?:住所|郵便|マンション|宅配).*"))
      ja = ja.replace("郵便番ごう", "郵便番号").replace("号質です", "号室です");
    return ja;
  }
  static boolean economical(String s) {
    return s.length() <= 32 && (!scan(s).isEmpty() || s.matches(".*(?:[?？]|ですか。|ますか。)$"));
  }
  static boolean protect(String ja, String opus, String hy) {
    String base = opus.toLowerCase(Locale.ROOT), next = hy.toLowerCase(Locale.ROOT);
    String neg = "(?s).*\\b(?:не|нет|нельзя|невозможно|без|отказываюсь|отказаться)\\b.*";
    boolean minus = base.matches(neg), other = next.matches(neg);
    if (minus != other) {
      boolean negative = ja.matches(".*(?:ません|ない|なく|いいえ|結構です|不要|なかった).*");
      boolean correction =
          minus && !negative && ja.contains("宿泊") && next.matches(".*(?:ночлег|проживан|размещен).*");
      if (!correction)
        return true;
    }
    if (base.endsWith("?") && !next.endsWith("?") && ja.matches(".*(?:[?？]|か。)$"))
      return true;
    if (ja.contains("電車") && base.contains("поезд") && next.contains("трамва"))
      return true;
    if (!ja.contains("どこ") && !base.contains("где") && next.contains("когда и где"))
      return true;
    if (ja.length() > 14 || suspicious(ja, opus))
      return false;
    String old = opus.trim().toLowerCase(Locale.ROOT), alt = hy.trim().toLowerCase(Locale.ROOT);
    if (old.equals(alt))
      return true;
    if (old.endsWith("?") && !alt.endsWith("?") && ja.matches(".*[?？]$"))
      return true;
    if (!ja.matches(".*(?:私|僕|俺|わたし|あたし|自分).*")
        && !old.matches("(?s).*\\b(?:я|меня|мне|мой|моя|мы|нас)\\b.*")
        && alt.matches("(?s).*\\b(?:я|меня|мне|мой|моя|мы|нас)\\b.*"))
      return true;
    return ja.length() <= 9 && old.length() <= 32 && alt.length() > Math.max(34, old.length() * 3);
  }
  static boolean meta(String s) {
    return s.toLowerCase(Locale.ROOT)
        .matches(
            "(?s).*(?:предыдущ|текущ|прошл|исходн|настоящ)[а-яё ]{0,25}:.*|(?s).*(?:previous|current|translation|перевод|диалог|контекст|ранее|оригинал|русский|ответ|翻訳|原文)\\s*[:：].*");
  }
  static boolean suspicious(String ja, String ru) {
    return risk(ja, ru) || !ru.matches("(?s).*[А-Яа-яЁё0-9].*") || ru.matches("(?s).*[ぁ-ヿ一-龯�].*")
        || ru.matches("(?is).*(.{5,24})\\1\\1.*") || ru.length() > Math.max(48, ja.length() * 6)
        || (ja.length() >= 14 && ru.length() < ja.length() / 2);
  }
  static List<String> scan(String text) {
    String s = Normalizer.normalize(text, Normalizer.Form.NFKC)
                   .replace('零', '〇')
                   .replaceAll("(?<=\\d)[, ](?=\\d{3}(?:\\D|$))", "")
                   .replaceAll("一(緒|応|般|番|度も|方|致|体|切|人前|律|倍|生懸命)", "$1");
    List<String> result = new ArrayList<>();
    Matcher m = NUM.matcher(spoken(s));
    while (m.find()) result.add(value(m.group()));
    return result;
  }
  static boolean risk(String ja, String ru) {
    if (ru.equals(exact(ja, "")) || ru.equals(phrase(ja)))
      return false;
    List<String> a = scan(ja), b = scan(ru);
    if (ja.matches(".*(?:二|2|２|ふた)人(?:暮らし|ぐらし).*")) {
      if (ru.matches("(?iu).*(?:одиночку|одиноко|втро[её]м|одиночестве).*"))
        return true;
      if (ru.matches("(?iu).*(?:вдво[её]м|на двоих).*")) {
        String rest = ja.replaceFirst("(?:二|2|２|ふた)人(?:暮らし|ぐらし)", "");
        if (scan(rest).equals(b))
          return false;
      }
    }
    if (ja.matches(".*(?:時半|時[0-9一二三四五六七八九十]+分|午前|午後).*")) {
      Matcher tm =
          Pattern
              .compile("(?:午前|午後)?[0-9一二三四五六七八九十]+時(?:半|[0-9一二三四五六七八九十]+分)?")
              .matcher(ja);
      StringBuffer canonical = new StringBuffer();
      while (tm.find()) {
        String t = exact(tm.group(), "");
        if (t != null)
          tm.appendReplacement(canonical, t);
      }
      tm.appendTail(canonical);
      if (scan(canonical.toString())
              .equals(scan(ru.replaceAll("(?<![0-9])([0-9]):([0-5][0-9])", "0$1:$2"))))
        return false;
    }
    if (a.equals(b))
      return false;
    // A phone number can be grouped differently. Preserve leading zeros.
    String x = String.join("", a), y = String.join("", b);
    return !(
        x.length() >= 7 && x.equals(y) && ja.matches(".*(?:電話|番号|[0-9０-９][-ー－][0-9０-９]).*"));
  }
  static String check(String ja, String ru) {
    if (!risk(ja, ru))
      return ru;
    String s = String.join(" · ", scan(ja));
    return (s.isEmpty() ? "⚠ Проверьте числа" : "⚠ Сверьте числа · " + s) + "\u2028" + ru;
  }
}
