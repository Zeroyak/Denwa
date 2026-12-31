package jp.denwa.miccheck;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
class Ui {
  static final int ink = 0xff102f35, green = 0xff006954, mint = 0xff8ce9c9, muted = 0xff4b6669,
                   paper = 0xfff0f5f3;
  static SharedPreferences prefs(Context c) {
    return c.getSharedPreferences("denwa", 0);
  }
  static void names(Context c) {
    Voices.first = prefs(c).getString("nameA", "Голос А");
    Voices.second = prefs(c).getString("nameB", "Голос Б");
  }
  static int dp(Context c, int n) {
    return Math.round(c.getResources().getDisplayMetrics().density * n);
  }
  static GradientDrawable bg(Context c, int color, int r) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(color);
    g.setCornerRadius(dp(c, r));
    return g;
  }
  static LinearLayout column(Context c, int padding) {
    LinearLayout l = new LinearLayout(c);
    l.setOrientation(LinearLayout.VERTICAL);
    pad(l, padding, padding);
    return l;
  }
  static void pad(View v, int x, int y) {
    int a = dp(v.getContext(), x), b = dp(v.getContext(), y);
    v.setPadding(a, b, a, b);
  }
  static void add(LinearLayout box, View v, int top) {
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.topMargin = dp(box.getContext(), top);
    box.addView(v, lp);
  }
  static TextView text(LinearLayout b, String s, int size, int color, int top, boolean bold) {
    TextView t = new TextView(b.getContext());
    t.setText(s);
    t.setTextSize(size);
    t.setTextColor(color);
    if (bold)
      t.setTypeface(Typeface.create("sans-serif-medium", 0));
    t.setIncludeFontPadding(false);
    t.setLineSpacing(0, 1.1f);
    add(b, t, top);
    return t;
  }
  static Button action(LinearLayout b, String s, int color, int fg, View.OnClickListener click) {
    Context c = b.getContext();
    Button v = new Button(c);
    v.setText(s);
    v.setTextColor(fg);
    v.setTextSize(16);
    v.setAllCaps(false);
    v.setBackground(new RippleDrawable(
        android.content.res.ColorStateList.valueOf(0x32000000), bg(c, color, 14), null));
    v.setOnClickListener(click);
    v.setMinHeight(dp(c, 50));
    add(b, v, 12);
    return v;
  }
  static void style(LinearLayout box, TextView ru, TextView ja) {
    Context c = box.getContext();
    SharedPreferences p = prefs(c);
    int alpha = Math.round(2.55f * p.getInt("opacity", 94));
    box.setBackground(bg(c, (alpha << 24) | 0x092e33, 18));
    ru.setTextSize(p.getInt("size", 19));
    ja.setTextSize(Math.max(13, p.getInt("size", 19) - 4));
    ja.setVisibility(p.getBoolean("original", true) ? View.VISIBLE : View.GONE);
  }
}
