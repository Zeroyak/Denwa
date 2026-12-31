package jp.denwa.miccheck;
import java.util.*;
import java.util.regex.*;
final class Conversation {
  static final String[] names = {
      "Авто", "Доставка", "Клиника", "Быт", "Деловой разговор", "Ресторан", "Ремонт", "Гостиница"};
  static final String[] days = {"月", "火", "水", "木", "金", "土", "日"};
  static final String[] daysRu = {
      "понедельник", "вторник", "среду", "четверг", "пятницу", "субботу", "воскресенье"};
  static final String[] vocab = {"", "配達、何時、住所、部屋番号", "診察、予約、空き、駐車場",
      "駅、到着、買い物", "担当者、見積、会議", "予約、何名様、窓側、満席、禁煙",
      "修理、電源、出張費、部品、エラー", "宿泊、予約、朝食、料金、正面入口"};
  int manual;
  volatile int topic;
  String vocabulary() {
    return vocab[manual > 0 ? manual : topic];
  }
  static int confidence(String s, String words) {
    int n = 0;
    for (String word : words.split("、"))
      if (!word.isEmpty() && s.contains(word))
        n += 2;
    if (s.matches(".*(?:でしょうか|ですか|ますか|ませんか|ください|よろしいですか)[?？。]*"))
      n++;
    return n;
  }
  static boolean suspect(int topic, String s) {
    return topic > 0
        && s.matches(
            ".*(?:宗教費|窓川|土曜薬|何なよう|年間は歩|年はしました|[ぁ-ん]{6,}席|[0-9]+枠|指吹|午前中は言いました|分で聞きます).*");
  }
  boolean enabled = true;
  static final Pattern[] signals = {null,
      Pattern.compile("配達|宅配|荷物|配送|不在票|届け先|号室|部屋番号"),
      Pattern.compile("クリニック|診察|病院|受診|保険証|医師|歯科"),
      Pattern.compile("買い物|晩ご飯|牛乳|家に帰|駅の[東西南北]口|兄さん|妹と"),
      Pattern.compile("株式会社|担当者|見積|商談|会議|取引先|請求書|御社"),
      Pattern.compile("席を予約|満席|何名様|窓側|レストラン|テーブル"),
      Pattern.compile("修理|洗濯機|故障|電源|出張費|給湯器"),
      Pattern.compile("宿泊|チェックイン|ホテル|朝食|何泊|泊だけ")};
  int detect(String ja, boolean done) {
    if (manual > 0)
      return manual;
    for (int i = 1; i < signals.length; i++)
      if (signals[i].matcher(ja).find()) {
        if (done || topic == 0)
          topic = i;
        return i;
      }
    return topic;
  }
  static String fold(String s) {
    return Turns.key(s)
        .replace("分かり", "わかり")
        .replace("たまご", "卵")
        .replace("入り口", "入口")
        .replace("置いて", "おいて")
        .replace("一本", "1本")
        .replace("二本", "2本")
        .replace("三本", "3本");
  }
  static boolean repeated(String draft, String full) {
    String a = fold(draft), b = fold(full);
    if (a.equals("おでんはありがとうございます") && b.startsWith("お電話ありがとうございます"))
      return true;
    if (a.length() >= 3 && b.startsWith(a))
      return true;
    return a.matches("なんで届(?:け|き)ます") && b.matches("何(日|時).*届.*")
        && draft.matches(".*[?？]$") && full.matches(".*[?？]$");
  }
  static boolean apartment(String s) {
    return s.matches(".*(?:部屋番号|何号室|お部屋の番号).*");
  }
  static boolean uncertain(String s) {
    return Turns.key(s).matches(
        "[0-9一二三四五六七八九十百千]{1,7}(?:年筆|鉛筆|年室|秒.*|号質|号筆|ドル)(?:です)?");
  }
  static String room(String s) {
    Matcher m = Pattern.compile(Digits.N + "号室(?:です)?").matcher(Turns.key(s));
    return m.matches() ? Digits.value(m.group(1)) : "";
  }
  static String correct(int topic, String s) {
    if (topic == 5)
      s = s.replace("窓川の席", "窓側の席");
    if (topic == 6)
      s = s.replace("宗教費は", "出張費は");
    if (topic == 7)
      s = s.replace("土曜薬の名前", "ご予約のお名前");
    if (topic == 2 && s.contains("クリニック"))
      return s.replaceFirst("^おでんはありがとうございます", "お電話ありがとうございます");
    if (topic == 3 && s.matches(".*バンドハンドは何人分.*"))
      return s.replace("バンドハンドは何人分", "晩ご飯は何人分");
    return s;
  }
  static String day(String d) {
    return daysRu[Arrays.asList(days).indexOf(d)];
  }
  static String bottles(int n) {
    return n
        + (n % 100 >= 11 && n % 100 <= 14    ? " бутылок"
                : n % 10 == 1                ? " бутылку"
                : n % 10 >= 2 && n % 10 <= 4 ? " бутылки"
                                             : " бутылок");
  }
  static String countMilk(String n) {
    int v = Integer.parseInt(n);
    return (v == 1 ? "одной бутылки" : n + " бутылок") + " молока";
  }
  static String rule(int topic, String ja, String prev, boolean reply) {
    String k = fold(ja);
    if (k.matches("(?:では|それでは)?(?:朝食|夕食|昼食)は結構です"))
      return (k.contains("朝食")          ? "Завтрак"
                     : k.contains("夕食") ? "Ужин"
                                          : "Обед")
          + " не нужен, спасибо.";
    if (k.matches("(?:ご予約の)?お名前を(?:お願いします|伺ってもよろしいですか)"))
      return k.contains("ご予約") ? "На чьё имя бронь?" : "Как вас зовут?";
    if (k.matches("何名様ですか|何人ですか"))
      return "Сколько человек?";
    if (k.equals("電源は入りますか"))
      return "Питание включается?";
    if (k.equals("朝食は料金に含まれていますか"))
      return "Завтрак включён в стоимость?";
    if (k.matches("駐車場はありますか"))
      return "Есть ли парковка?";
    Matcher cost = Pattern.compile("(出張費は|お[1一]人様|料金は)" + Digits.N + "円です").matcher(k);
    if (cost.matches())
      return (k.startsWith("出張")        ? "Выезд мастера — "
                     : k.startsWith("お") ? "С человека — "
                                          : "Стоимость — ")
          + Digits.value(cost.group(2)) + " иен.";
    Matcher head = Pattern.compile("大人" + Digits.N + "人と子供" + Digits.N + "人です").matcher(k);
    if (head.matches())
      return "Взрослых — " + Digits.value(head.group(1)) + ", детей — " + Digits.value(head.group(2))
          + ".";
    Matcher interval =
        Pattern.compile("(午前|午後)?" + Digits.N + "時から" + Digits.N + "時(?:まで)?の間です")
            .matcher(k);
    if (interval.matches())
      return (interval.group(1) == null                 ? ""
                     : interval.group(1).equals("午後") ? "После полудня, "
                                                        : "До полудня, ")
          + "с " + Digits.value(interval.group(2)) + " до " + Digits.value(interval.group(3)) + " ч.";
    if (topic == 2 && prev.matches(".*(?:お名前|氏名).*") && k.matches("[一-龯ぁ-んァ-ヶ]{1,5}です")) {
      String name = k.substring(0, k.length() - 2);
      if (name.equals("田中"))
        return "Меня зовут Танака.";
      if (name.equals("佐藤"))
        return "Меня зовут Сато.";
      if (name.equals("鈴木"))
        return "Меня зовут Судзуки.";
    }
    if (apartment(prev) && uncertain(ja))
      return "⚠ Номер квартиры распознан неуверенно. Уточните номер.";
    if (apartment(prev) && k.matches("[0-9]{1,5}です"))
      return "Квартира " + k.replace("です", "") + ".";
    if (reply
        && prev.matches(".*(?:お兄さん|お姉さん|ご主人|お父さん|お母さん).*(?:来ない|来ます|来られ).*")
        && k.matches("(?:はい)?(?:今日|明日)?は?仕事で(?:来られません|来れません|来ないです)")) {
      String who = prev.matches(".*(?:お兄さん|ご主人|お父さん).*") ? "Он" : "Она";
      return who
          + (k.contains("今日")        ? " сегодня"
                  : k.contains("明日") ? " завтра"
                                       : "")
          + " не сможет прийти из-за работы.";
    }
    Matcher range = Pattern
                        .compile("(今日|明日|明後日)の(午前|午後)" + Digits.N + "時から" + Digits.N
                            + "時まで(?:の間)?です")
                        .matcher(k);
    if (range.matches()) {
      String start = Digits.exact(range.group(2) + range.group(3) + "時", ""),
             end = Digits.exact(range.group(2) + range.group(4) + "時", "");
      if (start != null && end != null && start.compareTo(end) < 0)
        return (range.group(1).equals("今日")          ? "Сегодня"
                       : range.group(1).equals("明日") ? "Завтра"
                                                       : "Послезавтра")
            + " с " + start + " до " + end + ".";
    }
    Matcher offer =
        Pattern.compile("((?:午前|午後)" + Digits.N + "時(?:半|" + Digits.N + "分)?)はいかがですか")
            .matcher(k);
    if (offer.matches()) {
      String t = Digits.exact(offer.group(1), "");
      if (t != null)
        return "Вам подойдёт " + t + "?";
    }
    if (topic == 2) {
      Matcher slot =
          Pattern.compile("([月火水木金土日])曜日の(午前中|午後)は空いて(いません|います)(.*)")
              .matcher(k);
      if (slot.matches()) {
        String tail = slot.group(4).isEmpty() ? "" : rule(0, slot.group(4), "", false);
        if (tail != null)
          return (slot.group(1).equals("火") ? "Во " : "В ") + day(slot.group(1))
              + (slot.group(2).equals("午前中") ? " утром" : " после обеда")
              + (slot.group(3).equals("います") ? " есть свободное время." : " свободного времени нет.")
              + (tail.isEmpty() ? "" : " " + tail);
      }
      if (k.matches("(?:来週の)?[月火水木金土日]曜日の午前中は言いました")) {
        String d = k.substring(k.indexOf("曜日") - 1, k.indexOf("曜日"));
        return "⚠ Уточните время. Речь про " + day(d) + " утром"
            + (k.startsWith("来週") ? " на следующей неделе." : ".");
      }
      if (k.equals("お電話ありがとうございます駅前クリニックです"))
        return "Спасибо за звонок. Это клиника у станции.";
      Matcher m =
          Pattern
              .compile(
                  "([月火水木金土日])曜日(?:なら|の|は)((?:午前|午後)?[0-9一二三四五六七八九十]+時(?:半|[0-9一二三四五六七八九十]+分)?)に(?:診察の)?予約(?:が)?できます")
              .matcher(k);
      if (m.matches()) {
        String t = Digits.exact(m.group(2), "");
        if (t != null)
          return "Можно записаться на приём " + (m.group(1).equals("火") ? "во " : "в ")
              + day(m.group(1)) + " в " + t + ".";
      }
      if (k.matches("お電話ありがとうございます.{0,18}クリニックです"))
        return "Спасибо за звонок. Клиника «"
            + k.substring("お電話ありがとうございます".length(), k.length() - 2) + "».";
      if (k.matches("ご希望の(?:日にち|日付)はいつですか"))
        return "На какую дату вы хотели бы записаться?";
      if (k.equals("診察の予約をお願いします"))
        return "Хочу записаться на приём.";
      if (k.equals("その時間でお願いします"))
        return "Запишите меня на это время, пожалуйста.";
      if (k.matches(".{1,8}さんですね保険証をお持ちください"))
        return k.substring(0, k.indexOf("さん")).replace("田中", "Танака")
            + ", верно? Возьмите с собой страховую карточку.";
    }
    Matcher returning =
        Pattern.compile("(?:それなら|では)?([0-9]{1,2}):([0-5][0-9])に家に帰ります").matcher(k);
    if (returning.matches() && Integer.parseInt(returning.group(1)) < 24)
      return "Вернусь домой в " + returning.group(1) + ":" + returning.group(2) + ".";
    if (k.equals("鍵を忘れないでくださいね") || k.equals("鍵を忘れないでください"))
      return "Не забудьте ключи, пожалуйста.";
    if (k.matches("駅の[東西南北]口で待っています")) {
      String side = new String[] {
          "восточного", "западного", "южного", "северного"}["東西南北".indexOf(k.charAt(2))];
      return "Жду у " + side + " выхода со станции.";
    }
    if (topic == 4 && k.equals("担当者におつなぎします"))
      return "Соединяю с ответственным сотрудником.";
    if (topic == 1 && k.matches("何時に届きますか"))
      return "Во сколько доставят?";
    if (k.matches("(?:晩ご飯|夕食)は何人分ですか"))
      return "На сколько человек готовить ужин?";
    Matcher milk = Pattern.compile("牛乳を([0-9]{1,3})本買います").matcher(k);
    if (milk.matches())
      return "Куплю " + bottles(Integer.parseInt(milk.group(1))) + " молока.";
    milk = Pattern.compile("牛乳は([0-9]{1,3})本で大丈夫です(卵もお願いします)?").matcher(k);
    if (milk.matches())
      return "Достаточно " + countMilk(milk.group(1)) + "."
          + (milk.group(2) == null ? "" : " И яйца, пожалуйста.");
    if (topic == 3 && k.matches("お兄さんは来ないんですか"))
      return "А ваш брат не придёт?";
    if (k.matches("今日は妹と(?:二|2)人です"))
      return "Сегодня мы вдвоём с младшей сестрой.";
    return null;
  }
  static String hint(int topic, String prev, String ja, boolean reply) {
    if (!reply || ja.length() > 19 || !prev.matches(".*(?:[?？]|ですか。|ますか。)$"))
      return "";
    String kind = prev.matches(".*(?:何歳|年齢).*")                 ? "age"
        : prev.matches(".*(?:何時|いつ|何日|時間).*")               ? "time"
        : prev.matches(".*(?:ご主人|お兄さん|お姉さん|お子さん).*") ? "family"
        : apartment(prev)                                           ? "apartment"
                                                                    : "";
    return kind.isEmpty() ? ""
                          : new String[] {"general", "delivery", "clinic", "home", "business",
                                "restaurant", "repair", "hotel"}[topic]
            + "/reply/" + kind;
  }
  static boolean extra(String ru, String hint) {
    if (hint.isEmpty())
      return false;
    return ru.contains(": ")
        || ru.matches(
            "(?is).*(?:general|delivery|clinic|home|business|reply|only the following|no comments|переведите|тема:|переводите).*")
        || ru.contains("\n")
        || ru.matches(
            "(?iu).*(?:topic|reply|question|context|говорящий|контекст|вопрос:|реплика|перевод:|отвечает:|ответ:|собеседник).*");
  }
}
