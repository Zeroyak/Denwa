package jp.denwa.miccheck;
import static jp.denwa.miccheck.Ui.*;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.media.AudioManager;
import android.os.*;
import android.view.*;
import android.widget.*;
public class Main extends BaseMain {
  void begin(boolean dial, int mode) {
    pendingMode = mode;
    if (checkSelfPermission("android.permission.RECORD_AUDIO") != 0) {
      requestPermissions(new String[] {"android.permission.RECORD_AUDIO"}, 1);
      return;
    }
    if (SubtitleService.service == null || TranslationService.active || !ModelLoader.loaded)
      return;
    if (mode == 1)
      startActivityForResult(getSystemService(android.media.projection.MediaProjectionManager.class)
                                 .createScreenCaptureIntent(),
          13);
    else
      TranslationService.begin(this, mode, null);
  }
  protected void onActivityResult(int req, int code, Intent data) {
    super.onActivityResult(req, code, data);
    if (req == ModelImport.CAM || req == ModelImport.HY) {
      if (code == RESULT_OK && data != null && data.getData() != null)
        ModelImport.start(this, req, data.getData());
      return;
    }
    if (req != 13)
      return;
    if (code == RESULT_OK && data != null && SubtitleService.service != null)
      TranslationService.begin(this, 1, data);
    else
      TranslationService.status = "Захват звука отменён";
  }
  public void onRequestPermissionsResult(int r, String[] permissions, int[] g) {
    super.onRequestPermissionsResult(r, permissions, g);
    if (g.length > 0 && g[0] == 0)
      h.post(() -> begin(false, pendingMode));
    else
      Toast.makeText(this, "Нужен доступ к микрофону", Toast.LENGTH_SHORT).show();
  }
}
