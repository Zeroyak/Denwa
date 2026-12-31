package jp.denwa.miccheck;
import static jp.denwa.miccheck.Ui.*;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.*;
import android.graphics.*;
import android.media.*;
import android.os.*;
import android.util.Log;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.widget.*;
public class SubtitleService extends AccessibilityService {
  static volatile SubtitleService service;
  Speaker speaker;
  static void requestSpeaker(TranslationService call) {
    SubtitleService a = service;
    if (a == null)
      return;
    a.h.post(() -> {
      if (service != a || call.stop || call.finished || !TranslationService.capturing
          || TranslationService.cancelled)
        return;
      if (a.speaker != null)
        a.h.removeCallbacks(a.speaker);
      if (!prefs(a).getBoolean("speaker", true)) {
        Log.i("DenwaLive", BuildInfo.TAG + " speaker disabled");
        return;
      }
      a.speaker = new Speaker(a, call);
      a.speaker.schedule(250);
    });
  }
  final Handler h = new Handler(Looper.getMainLooper());
  final Runnable hideTimer = this::hide;
  WindowManager wm;
  AudioManager audio;
  WindowManager.LayoutParams params;
  LinearLayout panel;
  TextView ru, ja, title, prior, toggle, close, clockLine;
  boolean expanded, mini, ignored, preview, inCall;
  String latest = "", label = "";
  int width() {
    return getResources().getDisplayMetrics().widthPixels;
  }
  int height() {
    return getResources().getDisplayMetrics().heightPixels;
  }
  final AudioManager.OnCommunicationDeviceChangedListener devices = d -> {
    if (speaker != null)
      speaker.device(d);
  };
  final AudioManager.OnModeChangedListener modes = m -> {
    if (m != AudioManager.MODE_IN_CALL && speaker != null)
      speaker.route.ended();
    sync();
  };
  final BroadcastReceiver screen = new BroadcastReceiver() {
    public void onReceive(Context c, Intent i) {
      if (Intent.ACTION_SCREEN_OFF.equals(i.getAction())) {
        if (TranslationService.active && TranslationService.batch)
          TranslationService.stopNow(SubtitleService.this);
        hide();
      } else
        sync();
    }
  };
  boolean locked() {
    return getSystemService(KeyguardManager.class).isKeyguardLocked()
        || !getSystemService(PowerManager.class).isInteractive();
  }
  protected void onServiceConnected() {
    if (service == this)
      return;
    service = this;
    wm = getSystemService(WindowManager.class);
    audio = getSystemService(AudioManager.class);
    audio.addOnModeChangedListener(getMainExecutor(), modes);
    audio.addOnCommunicationDeviceChangedListener(getMainExecutor(), devices);
    IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_OFF);
    f.addAction(Intent.ACTION_USER_PRESENT);
    f.addAction(Intent.ACTION_SCREEN_ON);
    registerReceiver(screen, f);
    sync();
    Log.i("DenwaLive", BuildInfo.TAG + " call listener ready");
  }
  void sync() {
    if (service != this)
      return;
    int mode = audio.getMode();
    boolean call = mode == AudioManager.MODE_IN_CALL;
    if (mode == AudioManager.MODE_RINGTONE && prefs(this).getBoolean("offer", true)) {
      Log.i("DenwaLive", BuildInfo.TAG + " ringing");
      ModelLoader.load(this);
    }
    if (call != inCall) {
      ignored = false;
      inCall = call;
      Log.i("DenwaLive", BuildInfo.TAG + " cellular=" + call);
    }
    if (locked()) {
      hide();
      return;
    }
    if (TranslationService.active) {
      if (TranslationService.capturing && panel == null)
        render(latest.isEmpty() ? "Слушаю…" : latest, label, false);
      return;
    }
    if (call && !ignored && prefs(this).getBoolean("offer", true)) {
      if (panel == null || !mini) {
        render("", "", true);
        Log.i("DenwaLive", BuildInfo.TAG + " offer shown=" + (panel != null));
      }
    } else if (mini)
      hide();
  }
  void hide() {
    h.removeCallbacks(fade);
    h.removeCallbacks(hideTimer);
    if (panel != null)
      try {
        wm.removeView(panel);
      } catch (Exception ignored) {
      }
    panel = null;
    preview = false;
    mini = false;
    expanded = false;
  }
  void detach() {
    if (service != this)
      return;
    speaker = null;
    service = null;
    audio.removeOnModeChangedListener(modes);
    audio.removeOnCommunicationDeviceChangedListener(devices);
    unregisterReceiver(screen);
    h.removeCallbacksAndMessages(null);
    hide();
    if (TranslationService.active)
      TranslationService.stopNow(this);
  }
  public void onDestroy() {
    detach();
    super.onDestroy();
  }
  public boolean onUnbind(Intent i) {
    detach();
    return super.onUnbind(i);
  }
  public void onAccessibilityEvent(AccessibilityEvent event) {}
  public void onInterrupt() {
    hide();
  }
  static void refresh() {
    SubtitleService s = service;
    if (s != null)
      s.h.post(() -> {
        if (s.panel != null && !s.mini) {
          style(s.panel, s.ru, s.ja);
          s.ru.setVisibility(View.VISIBLE);
          s.paint();
          s.updatePrior();
        }
        s.sync();
      });
  }
  static void example() {
    SubtitleService s = service;
    if (s == null || TranslationService.active || s.inCall)
      return;
    s.hide();
    s.clearRows();
    s.preview = true;
    s.dialogue.add(1, 100, 100, 1, true, "-", false, "Сколько лет вашему мужу?\nご主人は何歳ですか？");
    s.dialogue.add(2, 200, 200, 2, true, "-", false, "34 года.\n34歳です。");
    s.dialogue.add(3, 300, 300, 1, true, "-", false, "А дети?\nお子さんは？");
    s.dialogue.add(4, 400, 400, 2, false, "-", false, "Четыре года и один год.\n4歳と1歳です。");
    s.dialogue.history.get(1).hy = true;
    s.dialogue.history.get(1).flashUntil = SystemClock.elapsedRealtime() + 1800;
    s.dialogue.history.get(2).waiting = true;
    s.render("Проверка подключения завершена. Спасибо.\n接続試験は終了です。ありがとうございました。",
        "Пример", false);
    s.h.postDelayed(s.hideTimer, 10000);
  }
  void launch() {
    if (!inCall || TranslationService.active)
      return;
    hide();
    Log.i("DenwaLive", BuildInfo.TAG + " offer tapped");
    try {
      startActivity(new Intent(this, Start.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    } catch (Exception e) {
      Log.w("DenwaLive", "start", e);
    }
    h.postDelayed(this::sync, 2200);
  }
  TextView chip(LinearLayout row, String name, int color, int weight) {
    TextView v = new TextView(this);
    v.setText(name);
    v.setTextColor(color);
    v.setTextSize(14);
    v.setTypeface(Typeface.DEFAULT_BOLD);
    v.setGravity(Gravity.CENTER);
    pad(v, 7, 3);
    row.addView(v, new LinearLayout.LayoutParams(weight > 0 ? 0 : -2, dp(this, 42), weight));
    return v;
  }
  void position(int x, int y) {
    if (panel == null)
      return;
    int gap = dp(this, 6);
    params.x = Math.max(gap, Math.min(width() - params.width - gap, x));
    params.y = Math.max(gap, Math.min(height() - panel.getHeight() - dp(this, 72), y));
  }
  void move() {
    if (panel != null && panel.isAttachedToWindow()) {
      position(params.x, params.y);
      wm.updateViewLayout(panel, params);
    }
  }
  void drag(TextView target) {
    target.setOnTouchListener(new OverlayDragListener(this));
  }
  void make(boolean compact) {
    mini = compact;
    panel = column(this, 0);
    pad(panel, compact ? 4 : 14, compact ? 3 : 7);
    panel.setBackground(bg(this, 0xfa083e3f, 18));
    LinearLayout row = new LinearLayout(this);
    add(panel, row, 0);
    title = chip(row, compact ? "⠿  Перевести" : "⠿  " + LanguagePair.SHORT_LABEL, mint, 1);
    drag(title);
    if (compact)
      title.setOnClickListener(v -> launch());
    else {
      toggle = chip(row, "История", mint, 0);
      toggle.setOnClickListener(v -> {
        expanded = !expanded;
        updatePrior();
      });
    }
    close = chip(row, "✕", 0xffffcfbc, 0);
    close.setMinWidth(dp(this, 42));
    close.setContentDescription(compact ? "Скрыть до следующего звонка" : "Остановить перевод");
    close.setOnClickListener(v -> {
      if (inCall)
        ignored = true;
      if (!mini && !preview && TranslationService.active)
        TranslationService.stopNow(this);
      hide();
    });
    if (!compact) {
      clockLine = text(panel, "", 14, mint, 2, true);
      showTimer(TranslationService.timer);
      bubbles = column(this, 0);
      add(panel, bubbles, 0);
      prior = text(panel, "", 14, 0xffc2e5df, 0, false);
      prior.setMaxLines(5);
      prior.setVisibility(View.GONE);
      ru = text(panel, "", 19, Color.WHITE, 2, true);
      ja = text(panel, "", 15, 0xffbee7dd, 6, false);
      pad(ja, 0, 3);
      ru.setMaxLines(7);
      ja.setMaxLines(4);
      ru.setEllipsize(android.text.TextUtils.TruncateAt.END);
      ja.setEllipsize(android.text.TextUtils.TruncateAt.END);
      drag(ru);
      drag(ja);
    }
    int w = Math.min(width() - dp(this, 24), dp(this, compact ? 194 : 338));
    params = new WindowManager.LayoutParams(w, -2,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
        PixelFormat.TRANSLUCENT);
    params.gravity = Gravity.TOP | Gravity.LEFT;
    SharedPreferences p = prefs(this);
    position(p.getInt(compact ? "bx" : "x", compact ? width() - w - dp(this, 14) : (width() - w) / 2),
        p.getInt(compact ? "by" : "y", dp(this, compact ? 138 : 48)));
    wm.addView(panel, params);
    panel.post(this::move);
  }
  void showTimer(String line) {
    if (panel == null || mini || clockLine == null)
      return;
    clockLine.setVisibility(line.isEmpty() ? View.GONE : View.VISIBLE);
    clockLine.setText(line);
  }
  final Dialogue dialogue = new Dialogue();
  final java.util.ArrayList<Dialogue.Row> displayed = new java.util.ArrayList<>();
  LinearLayout bubbles;
  boolean dialogMode() {
    return prefs(this).getBoolean("dialog21", true);
  }
  final Runnable fade = () -> {
    if (panel != null && !mini && dialogMode() && (this.lastSessionToken != null || preview))
      paint();
  };
  void clearRows() {
    dialogue.clear();
    displayed.clear();
  }
  static void waiting(SessionToken sessionToken, int id, int at, boolean draft, boolean on) {
    SubtitleService a = service;
    if (a == null)
      return;
    a.h.post(() -> {
      if (a.lastSessionToken != sessionToken || !sessionToken.accepting)
        return;
      Dialogue.Row r = a.dialogue.find(id, at, draft);
      if (r == null || r.hy || r.waiting == on)
        return;
      r.waiting = on;
      if (a.displayed.contains(r) && a.dialogMode())
        a.paint();
    });
  }
  void paint() {
    if (panel == null || mini || bubbles == null)
      return;
    bubbles.removeAllViews();
    displayed.clear();
    boolean chat = dialogMode() && !dialogue.rows(1).isEmpty() && (preview || lastSessionToken != null);
    bubbles.setVisibility(chat ? View.VISIBLE : View.GONE);
    if (!chat) {
      return;
    }
    ru.setVisibility(View.GONE);
    ja.setVisibility(View.GONE);
    prior.setVisibility(View.GONE);
    toggle.setText(expanded ? "Диалог" : "Одна");
    title.setText("⠿  " + (preview ? "Пример" : TranslationService.stage + LanguagePair.SHORT_LABEL));
    int size = prefs(this).getInt("size", 19);
    boolean original = prefs(this).getBoolean("original", true);
    int limit = Math.max(2, Math.min(6, prefs(this).getInt("rows22", 4)));
    java.util.List<Dialogue.Row> rows = dialogue.rows(expanded ? 1 : limit);
    long now = SystemClock.elapsedRealtime(), next = Long.MAX_VALUE;
    int available =
        Math.max(dp(this, 106), Math.min((int) (height() * 0.58), height() - dp(this, 176)));
    int used = 0;
    for (int i = rows.size() - 1; i >= 0; i--) {
      Dialogue.Row r = rows.get(i);
      boolean newest = i == rows.size() - 1, right = r.voice == 2;
      int tone = right ? 0xff99f4cf : r.voice == 1 ? 0xffacd4ff : 0xffffd993;
      LinearLayout bubble = column(this, 0);
      pad(bubble, 11, 7);
      boolean fresh = r.flashUntil > now;
      android.graphics.drawable.GradientDrawable surface = bg(this,
          fresh              ? 0xff54502b
              : right        ? 0xff115145
              : r.voice == 1 ? 0xff183e5b
                             : 0xff30474b,
          14);
      if (fresh) {
        surface.setStroke(dp(this, 2), 0xffffd870);
        next = Math.min(next, r.flashUntil);
      }
      bubble.setBackground(surface);
      String name = Voices.name(r.voice);
      TextView badge = text(bubble,
          name
              + (r.hy               ? "   HY ✓"
                      : r.waiting   ? "   HY …"
                      : r.confirmed ? "   ✓"
                                    : "   …"),
          12, fresh ? 0xffffe69b : tone, 0, true);
      badge.setSingleLine(true);
      badge.setEllipsize(android.text.TextUtils.TruncateAt.END);
      String[] lines = r.text.split("\\n", 2);
      TextView trans =
          text(bubble, lines[0], newest ? size : Math.max(14, size - 2), Color.WHITE, 3, newest);
      trans.setMaxLines(newest ? (height() > width() ? 5 : 2) : 2);
      trans.setEllipsize(android.text.TextUtils.TruncateAt.END);
      if (original && lines.length == 2) {
        TextView src = text(bubble, lines[1], Math.max(12, size - 5), tone, 3, false);
        src.setMaxLines(newest && height() > width() ? 2 : 1);
        src.setEllipsize(android.text.TextUtils.TruncateAt.END);
      }
      int offset = dp(this, 18);
      int w = params.width - panel.getPaddingLeft() - panel.getPaddingRight() - offset;
      bubble.measure(View.MeasureSpec.makeMeasureSpec(Math.max(1, w), View.MeasureSpec.EXACTLY),
          View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
      used += bubble.getMeasuredHeight() + dp(this, 5);
      if (!newest && used > available)
        break;
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
      lp.setMargins(right ? offset : 0, dp(this, 5), right ? 0 : offset, 0);
      bubbles.addView(bubble, 0, lp);
      displayed.add(0, r);
      drag(trans);
      drag(badge);
    }
    h.removeCallbacks(fade);
    if (next < Long.MAX_VALUE)
      h.postDelayed(fade, Math.max(16, next - now));
    panel.post(this::move);
  }
  int refineRow(SessionToken sessionToken, int id, int at, boolean draft, String updated, String who) {
    if (lastSessionToken != sessionToken)
      return 0;
    Dialogue.Row r = dialogue.refine(id, at, draft, updated);
    if (r == null)
      return 0;
    r.flashUntil = SystemClock.elapsedRealtime() + 1800;
    boolean current = !draft && lastId == id && lastOriginal == latest;
    if (current) {
      latest = updated;
      label = who + TranslationService.stage + "HY · " + id + " ✓";
    }
    if (panel == null || mini || locked() || !panel.isShown())
      return 0;
    if (dialogMode()) {
      if (!displayed.contains(r))
        return 0;
      boolean earlier = displayed.indexOf(r) < displayed.size() - 1;
      paint();
      return displayed.contains(r) ? (earlier ? 2 : 1) : 0;
    }
    if (current) {
      render(updated, label, false);
      return 1;
    }
    return 0;
  }
  void updatePrior() {
    if (panel == null || mini)
      return;
    if (dialogMode() && !dialogue.rows(1).isEmpty()) {
      paint();
      return;
    }
    toggle.setText(expanded ? "Скрыть" : "История");
    prior.setText(expanded ? CaptionHistory.recent(3) : "");
    prior.setVisibility(expanded ? View.VISIBLE : View.GONE);
    panel.post(this::move);
  }
  void render(String value, String heading, boolean compact) {
    if (locked() || service != this)
      return;
    try {
      h.removeCallbacks(hideTimer);
      if (panel != null && mini != compact)
        hide();
      if (panel == null)
        make(compact);
      if (compact)
        return;
      title.setText("⠿  " + heading);
      ru.setVisibility(View.VISIBLE);
      bubbles.setVisibility(View.GONE);
      int split = value.indexOf('\n');
      ru.setText(split < 0 ? value : value.substring(0, split));
      ja.setText(split < 0 ? "" : value.substring(split + 1));
      style(panel, ru, ja);
      if (split < 0)
        ja.setVisibility(View.GONE);
      updatePrior();
    } catch (Exception e) {
      Log.e("DenwaLive", "overlay", e);
      hide();
    }
  }
  static void listening(String message) {
    SubtitleService s = service;
    if (s == null)
      return;
    s.h.post(() -> {
      if (!TranslationService.capturing || TranslationService.hasText || TranslationService.cancelled)
        return;
      s.clearRows();
      s.preview = false;
      s.latest = message;
      s.label = "Denwa";
      s.render(message, s.label, false);
    });
  }
  SessionToken lastSessionToken;
  int lastId;
  String lastOriginal;
  static void caption(String value, int id, int at, int order, int speaker, boolean done,
      String kept, boolean cut, int revised, int revisedVoice, int replaced, SessionToken sessionToken) {
    SubtitleService s = service;
    if (s == null)
      return;
    s.h.post(() -> {
      if (service != s || TranslationService.cancelled || (sessionToken != null && !sessionToken.accepting))
        return;
      int n = value.indexOf('\n');
      s.label = n < 0 ? "Denwa" : value.substring(0, n);
      s.latest = value.substring(n + 1);
      s.preview = false;
      if (s.lastSessionToken != sessionToken)
        s.clearRows();
      s.lastSessionToken = sessionToken;
      s.lastOriginal = s.latest;
      s.lastId = id;
      if (revised > 0)
        s.dialogue.relabel(revised, revisedVoice);
      if (replaced > 0)
        s.dialogue.discard(replaced);
      s.dialogue.add(id, at, order, speaker, done, kept, cut, s.latest);
      s.render(s.latest, s.label, false);
    });
  }
  static void done(boolean aborted) {
    SubtitleService s = service;
    if (s == null)
      return;
    s.h.post(() -> {
      if (TranslationService.active)
        return;
      if (s.speaker != null) {
        Speaker owner = s.speaker;
        s.h.removeCallbacks(owner);
        s.h.postDelayed(() -> {
          if (s.speaker != owner || TranslationService.active || service != s)
            return;
          owner.release(s.inCall);
          s.speaker = null;
        }, s.inCall && owner.route.owned ? 350 : 0);
      }
      s.showTimer("");
      if (aborted || !TranslationService.hasText)
        s.hide();
      else {
        s.h.removeCallbacks(s.hideTimer);
        s.h.postDelayed(s.hideTimer, 6000);
      }
      s.latest = "";
      s.label = "";
      s.lastSessionToken = null;
      if (s.inCall && aborted && TranslationService.source == 0)
        s.ignored = true;
      else if (s.inCall)
        s.sync();
    });
  }
}
