package jp.denwa.miccheck;
import static jp.denwa.miccheck.Ui.*;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.media.AudioManager;
import android.os.*;
import android.view.*;
import android.widget.*;
abstract class BaseMain extends Activity {
  final Handler h = new Handler(Looper.getMainLooper());
  LinearLayout[] pages = new LinearLayout[3];
  TextView[] nav = new TextView[3];
  ScrollView scroll;
  TextView state, info, result, ru, ja;
  LinearLayout sample;
  Button live, end, setup, clear, device, mic;

  TextView hyState, importState;
  Button chooseCam, chooseHy;
  abstract void begin(boolean dial, int mode);
  void begin(boolean dial) {
    begin(dial, 0);
  }
  int tab;
  int pendingMode;
  void editNames() {
    LinearLayout box = column(this, 18);
    EditText[] entries = new EditText[2];
    for (int i = 0; i < 2; i++) {
      text(box, i == 0 ? "Голос А · синий" : "Голос Б · зелёный", 14, muted, 6, true);
      EditText field = entries[i] = new EditText(this);
      field.setSingleLine();
      field.setFilters(new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(18)});
      field.setText(i == 0 ? Voices.first : Voices.second);
      field.setTextColor(ink);
      add(box, field, 0);
    }
    text(box, "Имена относятся к меткам А и Б. В следующем разговоре люди могут поменяться местами.",
        14, muted, 8, false);
    new AlertDialog.Builder(this)
        .setTitle("Имена в диалоге")
        .setView(box)
        .setNegativeButton("Отмена", null)
        .setNeutralButton("Сбросить",
            (d, k) -> {
              p.edit().remove("nameA").remove("nameB").apply();
              names(this);
              SubtitleService.refresh();
            })
        .setPositiveButton("Сохранить",
            (d, k) -> {
              String a = entries[0].getText().toString().trim(),
                     b = entries[1].getText().toString().trim();
              p.edit()
                  .putString("nameA", a.isEmpty() ? "Голос А" : a)
                  .putString("nameB", b.isEmpty() ? "Голос Б" : b)
                  .apply();
              names(this);
              SubtitleService.refresh();
            })
        .show();
  }
  AudioManager audio;
  SharedPreferences p;
  LinearLayout card(LinearLayout parent) {
    LinearLayout c = column(this, 17);
    c.setBackground(bg(this, Color.WHITE, 18));
    add(parent, c, 14);
    return c;
  }
  void choose(int i) {
    tab = i;
    for (int k = 0; k < 3; k++) {
      pages[k].setVisibility(i == k ? 0 : 8);
      nav[k].setTextColor(i == k ? Color.WHITE : muted);
      nav[k].setBackground(bg(this, i == k ? green : 0, 13));
    }
    scroll.scrollTo(0, 0);
  }
  void option(LinearLayout container, String key, String title, String desc) {
    Switch v = new Switch(this);
    v.setText(title);
    v.setTextColor(ink);
    v.setTextSize(16);
    v.setSwitchPadding(dp(this, 8));
    v.setChecked(p.getBoolean(key, !key.equals("eco26") && !key.equals("prompt26")));
    v.setMinHeight(dp(this, 42));
    add(container, v, 2);
    if (!desc.isEmpty())
      text(container, desc, 14, muted, 0, false);
    v.setOnCheckedChangeListener((view, on) -> {
      p.edit().putBoolean(key, on).apply();
      apply();
    });
  }
  void apply() {
    if (sample != null)
      style(sample, ru, ja);
    SubtitleService.refresh();
  }
  void slider(LinearLayout container, String key, String name, int lo, int hi, int def, String unit) {
    TextView description = text(container, "", 15, ink, 12, true);
    SeekBar s = new SeekBar(this);
    s.setMax(hi - lo);
    s.setProgress(p.getInt(key, def) - lo);
    add(container, s, 6);
    description.setText(name + "   " + (lo + s.getProgress()) + unit);
    s.setProgressTintList(android.content.res.ColorStateList.valueOf(green));
    s.setThumbTintList(android.content.res.ColorStateList.valueOf(green));
    s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
      public void onProgressChanged(SeekBar v, int n, boolean byUser) {
        p.edit().putInt(key, n + lo).apply();
        description.setText(name + "   " + (n + lo) + unit);
        apply();
      }
      public void onStartTrackingTouch(SeekBar v) {}
      public void onStopTrackingTouch(SeekBar v) {}
    });
  }
  public void onCreate(Bundle b) {
    super.onCreate(b);
    audio = getSystemService(AudioManager.class);
    p = prefs(this);
    getWindow().setStatusBarColor(ink);
    getWindow().setNavigationBarColor(ink);
    LinearLayout root = column(this, 0);
    root.setBackgroundColor(paper);
    setContentView(root);
    LinearLayout top = new LinearLayout(this);
    pad(top, 20, 16);
    top.setGravity(Gravity.CENTER_VERTICAL);
    root.addView(top, -1, -2);
    ImageView icon = new ImageView(this);
    icon.setImageDrawable(getApplicationInfo().loadIcon(getPackageManager()));
    top.addView(icon, dp(this, 37), dp(this, 37));
    TextView name = new TextView(this);
    name.setText("  " + getApplicationInfo().loadLabel(getPackageManager()));
    name.setTextSize(19);
    name.setSingleLine();
    name.setEllipsize(android.text.TextUtils.TruncateAt.END);
    name.setTextColor(ink);
    name.setTypeface(Typeface.DEFAULT_BOLD);
    top.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
    TextView badge = new TextView(this);
    badge.setText("ОФЛАЙН   " + BuildInfo.VERSION);
    badge.setTextSize(11);
    badge.setTextColor(green);
    badge.setTypeface(Typeface.DEFAULT_BOLD);
    pad(badge, 10, 6);
    badge.setBackground(bg(this, 0xffd6efe4, 12));
    top.addView(badge);
    LinearLayout tabs = new LinearLayout(this);
    pad(tabs, 16, 0);
    root.addView(tabs, -1, -2);
    String[] labels = {"Перевод", "Субтитры", "История"};
    for (int k = 0; k < 3; k++) {
      final int i = k;
      TextView n = nav[k] = new TextView(this);
      n.setText(labels[k]);
      n.setTextSize(15);
      n.setTypeface(Typeface.create("sans-serif-medium", 0));
      n.setGravity(Gravity.CENTER);
      n.setOnClickListener(v -> choose(i));
      tabs.addView(n, new LinearLayout.LayoutParams(0, dp(this, 44), 1));
    }
    scroll = new ScrollView(this);
    root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
    LinearLayout stack = column(this, 0);
    pad(stack, 16, 4);
    scroll.addView(stack);
    for (int k = 0; k < 3; k++) {
      pages[k] = column(this, 0);
      add(stack, pages[k], 0);
    }
    buildTranslationPage();
    buildCaptionPage();
    buildHistoryPage();
    choose(b == null ? 0 : b.getInt("tab"));
  }
  private void buildTranslationPage() {
    LinearLayout a = pages[0], box = card(a);
    box.setBackground(bg(this, ink, 22));
    text(box, LanguagePair.DISPLAY_NAME, 25, Color.WHITE, 2, true);
    state = text(box, "Подготовка…", 15, mint, 10, true);
    info = text(box, "", 15, 0xffe3efed, 14, false);
    text(box,
        "TinyASR · Черновики во время речи и сверка всей фразы. Перевод OPUS работает на телефоне.", 14,
        0xffcfebe3, 3, false);
    setup = action(box, "Подключить службу " + getApplicationInfo().loadLabel(getPackageManager()),
        mint, ink,
        v -> startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)));
    live = action(box, "Перевести разговор", mint, ink, v -> begin(false));
    device = action(box, "Звук устройства · видео", mint, ink, v -> begin(false, 1));
    mic = action(box, "Окружающая речь", 0xffd7e9e3, green, v -> begin(false, 2));
    end = action(box, "Остановить перевод", 0xffffd8cd, 0xff7c3025, v -> {
      SubtitleService overlay = SubtitleService.service;
      boolean returnToCall = TranslationService.capturing && overlay != null && overlay.speaker != null
          && overlay.speaker.route.owned;
      TranslationService.stopNow(this);
      if (returnToCall)
        moveTaskToBack(true);
    });
    LinearLayout extras = card(a);
    option(extras, "voices20", "Различать два голоса · β",
        "А и Б назначаются заново в каждом сеансе. Знак ? означает мало речи или неуверенное совпадение. На коротких и одновременных репликах возможны ошибки. Изменения действуют со следующего запуска перевода.");
    option(extras, "hy", "Выборочное уточнение HY-MT",
        "HY проверяет подозрительный перевод OPUS, включая расхождения в числах. В истории ≈ означает сохранённый черновик. Настройки применятся со следующего запуска перевода.");
    Button topic =
        action(extras, "Тема · " + Conversation.names[p.getInt("topic24", 0)], 0xffd7e9e3, green, v -> {
          new AlertDialog.Builder(this)
              .setTitle("Тема со следующего запуска")
              .setSingleChoiceItems(Conversation.names, p.getInt("topic24", 0),
                  (d, n) -> {
                    p.edit().putInt("topic24", n).apply();
                    ((Button) v).setText("Тема · " + Conversation.names[n]);
                    d.dismiss();
                  })
              .show();
        });
    option(extras, "context24", "Учитывать вопрос собеседника",
        "Для коротких ответов учитываются тема вопроса и смена говорящего. Локальные правила работают отдельно от HY-MT.");
    option(extras, "eco26", "Экономичный режим",
        "В обычном разговоре HY-MT проверяет только короткие сомнительные фразы с числами или вопросом. При нагреве уточнения приостанавливаются.");
    hyState = text(extras, "", 14, green, 8, true);
    LinearLayout models = card(a);
    text(models, "Дополнительные модели", 18, ink, 0, true);
    text(models, "Выберите свой файл. Denwa проверит его и сохранит копию на телефоне. "
        + "Для перевода обе модели необязательны.", 14, muted, 6, false);
    chooseCam = action(models, "Голоса · CAM++ (.onnx)", 0xffd7e9e3, green,
        v -> ModelImport.pick(this, ModelImport.CAM));
    text(models, "CAM++ advanced · 28 МБ · японская речь и перевод работают и без меток голосов.",
        14, muted, 5, false);
    chooseHy = action(models, "Уточнения · HY-MT (.gguf)", 0xffd7e9e3, green,
        v -> ModelImport.pick(this, ModelImport.HY));
    text(models, "HY-MT1.5-1.8B-Q4_K_M · 1,13 ГБ. Проверьте условия лицензии Tencent перед использованием.",
        14, muted, 5, false);
    importState = text(models, "", 14, green, 8, true);
    LinearLayout opts = card(a);
    text(opts, "Телефонные звонки", 18, ink, 0, true);
    option(opts, "offer", "Кнопка во время звонка",
        "После ответа нажмите «Перевести» поверх звонилки. Если кнопки нет, откройте приложение.");
    option(opts, "speaker", "Громкая связь",
        "При запуске перевода служба ищет кнопку динамика в Google Телефоне и нажимает её. Разговор могут услышать окружающие. Если остановить перевод крестиком на экране звонка, Denwa попробует вернуть прежний динамик.");
    text(a,
        "Обычные разговоры не сохраняются. При расхождении чисел появляется предупреждение. Даты, время и другие важные детали лучше уточнить у собеседника.",
        14, muted, 10, false);
  }
  private void buildCaptionPage() {
    LinearLayout l = pages[1];
    sample = card(l);
    text(sample, LanguagePair.SHORT_LABEL + "    ✓", 13, mint, 0, true);
    ru = text(sample, "Проверка подключения завершена. Спасибо.", 19, Color.WHITE, 10, true);
    ja = text(sample, "接続試験は終了です。ありがとうございました。", 15, 0xffbee7dd, 8, false);
    style(sample, ru, ja);
    names(this);
    LinearLayout controls = card(l);
    option(controls, "dialog21", "Диалог поверх приложений",
        "От двух до шести реплик. Синие слева, зелёные справа. HY обновляет перевод на месте. При нехватке места видны только последние строки.");
    action(controls, "Имена собеседников", 0xffd7e9e3, green, v -> editNames());
    slider(controls, "rows22", "Реплик в диалоге", 2, 6, 4, "");
    text(controls,
        "HY … — уточнение в очереди или в работе. Золотая рамка — перевод только что обновился.", 14,
        muted, 6, false);
    slider(controls, "size", "Размер текста", 14, 30, 19, " sp");
    slider(controls, "opacity", "Непрозрачность фона", 40, 100, 94, "%");
    option(controls, "original", "Японский оригинал", "");
    action(l, "Показать окно на 10 секунд", green, Color.WHITE, v -> {
      if (SubtitleService.service != null && !TranslationService.active && audio.getMode() == 0)
        SubtitleService.example();
      else
        Toast.makeText(this, "Подключите службу и завершите звонок", Toast.LENGTH_SHORT).show();
    });
    action(l, "Вернуть окно на место", 0xffd7e9e3, green, v -> {
      p.edit().remove("x").remove("y").remove("bx").remove("by").apply();
      SubtitleService s = SubtitleService.service;
      if (s != null && !TranslationService.active) {
        s.hide();
        s.sync();
      }
      Toast.makeText(this, "Позиция сброшена", Toast.LENGTH_SHORT).show();
    });
    text(l,
        "Перетащите окно за заголовок или текст. Многоточие означает черновик, галочка — подтверждённый перевод. Крестик останавливает перевод.",
        14, muted, 14, false);
  }
  private void buildHistoryPage() {
    LinearLayout hist = card(pages[2]);
    text(hist, "Последний перевод", 21, ink, 0, true);
    text(hist,
        "До 30 реплик, новые сверху. Хранятся в памяти до следующего перевода, очистки или закрытия процесса.",
        14, muted, 10, false);
    clear = action(hist, "Очистить историю", 0xffe1eeea, green, v -> CaptionHistory.clear());
    result = text(hist, "", 17, ink, 18, false);
    result.setTextIsSelectable(true);
  }
  public void onSaveInstanceState(Bundle b) {
    super.onSaveInstanceState(b);
    b.putInt("tab", tab);
  }
  void put(TextView v, String s) {
    if (!s.contentEquals(v.getText()))
      v.setText(s);
  }
  final Runnable update = new Runnable() {
    public void run() {
      boolean connected = SubtitleService.service != null, active = TranslationService.active,
              call = audio.getMode() == 2;
      boolean ok = connected && ModelLoader.loaded && !active;
      put(state,
          connected ? TranslationService.status
                    : "Нужна служба " + getApplicationInfo().loadLabel(getPackageManager()));
      put(info,
          !connected ? "Включите " + getApplicationInfo().loadLabel(getPackageManager())
                  + " в специальных возможностях для показа субтитров."
              : active ? "Перевод можно остановить здесь или крестиком на окне."
              : call
              ? "Для перевода нужен звук из динамика."
              : "Для видео разрешите захват звука Android. Изображение не записывается. Для звонка нажмите «Перевести» после ответа.");
      boolean canImport = ModelLoader.loaded && !active && !HyTranslator.loading && !ModelImport.busy;
      chooseCam.setEnabled(canImport);
      chooseHy.setEnabled(canImport);
      String message = ModelImport.status;
      if (!ModelImport.busy && !canImport)
        message = active ? "Для импорта остановите перевод." : "Загрузка моделей…";
      put(importState, message);
      importState.setVisibility(message.isEmpty() ? View.GONE : View.VISIBLE);
      put(hyState,
          HyTranslator.state
              + (Voices.model != null ? " · CAM++ готова" : " · без меток голосов"));
      device.setVisibility(ok && !call ? 0 : 8);
      mic.setVisibility(ok && !call ? 0 : 8);
      setup.setVisibility(connected ? 8 : 0);
      live.setVisibility(ok && call ? 0 : 8);
      end.setVisibility(active ? 0 : 8);
      String items = CaptionHistory.history;
      clear.setVisibility(items.isEmpty() ? 8 : 0);
      put(result, items.isEmpty() ? "Здесь появятся завершённые реплики." : items);
      h.postDelayed(this, 400);
    }
  };
  public void onResume() {
    super.onResume();
    ModelLoader.load(this);
    update.run();
  }
  public void onPause() {
    h.removeCallbacks(update);
    super.onPause();
  }
}
