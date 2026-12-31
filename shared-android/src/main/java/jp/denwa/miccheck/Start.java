package jp.denwa.miccheck;
import android.app.*;
import android.content.*;
import android.media.*;
import android.os.*;
import android.view.*;
import android.widget.*;
public class Start extends Activity {
  final Handler h = new Handler(Looper.getMainLooper());
  boolean sent, requested;
  TextView state;
  public void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout panel = Ui.column(this, 24);
    Ui.text(panel,
        getApplicationInfo().loadLabel(getPackageManager()) + "  ·  " + LanguagePair.SHORT_LABEL, 17,
        Ui.green, 0, true);
    state = Ui.text(panel, "Запускаю субтитры…", 18, Ui.ink, 12, true);
    Ui.action(panel, "Отмена", Ui.paper, Ui.green, v -> {
      if (sent)
        TranslationService.stopNow(this);
      finish();
    });
    setContentView(panel);
    ModelLoader.load(this);
  }
  public void onResume() {
    super.onResume();
    h.postDelayed(check, 120);
  }
  public void onPause() {
    h.removeCallbacks(check);
    super.onPause();
  }
  final Runnable check = new Runnable() {
    public void run() {
      if (isFinishing())
        return;
      if (SubtitleService.service == null || getSystemService(AudioManager.class).getMode() != 2) {
        finish();
        return;
      }
      if (TranslationService.active) {
        finish();
        return;
      }
      if (!hasWindowFocus() || ModelLoader.loading) {
        h.postDelayed(this, 100);
        return;
      }
      if (!ModelLoader.loaded) {
        state.setText(TranslationService.status);
        return;
      }
      if (checkSelfPermission("android.permission.RECORD_AUDIO") != 0) {
        if (!requested) {
          requested = true;
          requestPermissions(new String[] {"android.permission.RECORD_AUDIO"}, 5);
        } else
          state.setText("Разрешите микрофон в настройках Denwa");
        return;
      }
      if (!sent) {
        sent = true;
        TranslationService.begin(Start.this, false);
        h.postDelayed(this, 350);
      } else {
        state.setText(TranslationService.status);
        if (TranslationService.active)
          finish();
      }
    }
  };
  public void onRequestPermissionsResult(int r, String[] p, int[] g) {
    super.onRequestPermissionsResult(r, p, g);
    h.removeCallbacks(check);
    h.postDelayed(check, 200);
  }
}
