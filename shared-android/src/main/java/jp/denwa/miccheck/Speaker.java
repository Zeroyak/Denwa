package jp.denwa.miccheck;
import android.media.*;
import android.os.*;
import android.util.Log;
import android.view.accessibility.*;
import java.util.*;
final class Speaker implements Runnable {
  static final String PHONE = "com.google.android.dialer", PREFIX = PHONE + ":id/";
  static final Set<String> labels = new HashSet<>(
      Arrays.asList("speaker", "speakerphone", "turn speaker on", "speaker, off", "speaker off",
          "динамик", "включить динамик", "громкая связь", "включить громкую связь", "スピーカー",
          "スピーカーを off から on にする", "スピーカーを on にする", "スピーカーをオンにする"));
  static final Set<String> enabled = new HashSet<>(Arrays.asList("speaker on", "on", "speaker, on",
      "turn speaker off", "speaker enabled", "выключить динамик", "включено", "вкл.",
      "выключить громкую связь", "スピーカーを off にする", "スピーカーをオフにする", "オン"));
  static final Set<String> buttons =
      new HashSet<>(Arrays.asList("speaker_button", "audioroute_speaker", "menu_speaker"));
  static final class Route {
    boolean pending, owned, changed;
    void requested() {
      if (!changed)
        pending = true;
    }
    void observe(boolean speaker) {
      if (owned && !speaker) {
        changed = true;
        owned = false;
        pending = false;
      }
      if (pending && speaker && !changed) {
        owned = true;
        pending = false;
      }
    }
    void ended() {
      changed = true;
      owned = false;
      pending = false;
    }
    boolean restore(boolean sameCall, boolean speaker) {
      return sameCall && speaker && owned && !changed;
    }
  }
  final Route route = new Route();
  final SubtitleService a;
  final TranslationService call;
  final long start = SystemClock.elapsedRealtime();
  boolean pressed, selected, done, sawDialer, allowPicker;
  int seen;
  Speaker(SubtitleService a, TranslationService call) {
    this.a = a;
    this.call = call;
  }
  static String clean(CharSequence s) {
    return s == null ? "" : s.toString().trim().toLowerCase(Locale.ROOT);
  }
  static String id(AccessibilityNodeInfo v) {
    String id = v.getViewIdResourceName();
    return id != null && id.startsWith(PREFIX) ? id.substring(PREFIX.length()) : "";
  }
  static boolean phone(AccessibilityNodeInfo v) {
    return v != null && PHONE.contentEquals(v.getPackageName() == null ? "" : v.getPackageName());
  }
  boolean valid() {
    return SubtitleService.service == a && a.speaker == this && TranslationService.capturing
        && !TranslationService.cancelled && !call.stop && !call.finished && !a.locked()
        && a.audio.getMode() == AudioManager.MODE_IN_CALL && Ui.prefs(a).getBoolean("speaker", true);
  }
  static boolean on(AccessibilityNodeInfo v) {
    return v.isChecked() || v.isSelected() || enabled.contains(clean(v.getContentDescription()))
        || enabled.contains(clean(v.getStateDescription())) || enabled.contains(clean(v.getText()));
  }
  static boolean explicitOff(AccessibilityNodeInfo v) {
    String s = clean(v.getContentDescription()), t = clean(v.getText());
    for (String name : new String[] {"turn speaker off", "выключить динамик", "выключить громкую связь",
             "スピーカーを off にする", "スピーカーをオフにする"}) {
      if (name.equals(s) || name.equals(t))
        return true;
    }
    return false;
  }
  static boolean named(AccessibilityNodeInfo v) {
    return labels.contains(clean(v.getText())) || labels.contains(clean(v.getContentDescription()));
  }
  static boolean allowed(AccessibilityNodeInfo v) {
    return phone(v) && v.isEnabled() && v.isVisibleToUser() && !on(v);
  }
  AccessibilityNodeInfo find(AccessibilityNodeInfo root) {
    return find(root, false);
  }
  AccessibilityNodeInfo find(AccessibilityNodeInfo root, boolean restoring) {
    ArrayDeque<AccessibilityNodeInfo> q = new ArrayDeque<>();
    q.add(root);
    AccessibilityNodeInfo choice = null;
    int scanned = 0;
    while (!q.isEmpty() && scanned++ < 280) {
      AccessibilityNodeInfo v = q.remove();
      if (!phone(v) || !v.isVisibleToUser())
        continue;
      String key = id(v);
      boolean option =
          key.equals("audioroute_speaker") || (key.equals("audio_device_name") && named(v));
      if (restoring) {
        if (!option
            && (explicitOff(v) || named(v) || key.equals("speaker_button")
                || key.equals("btn_audio_route"))
            && v.isEnabled()) {
          AccessibilityNodeInfo c = v;
          for (int j = 0; j < 3 && c != null && !c.isClickable(); j++) c = c.getParent();
          if (phone(c) && c.isClickable() && c.isEnabled() && c.isVisibleToUser()
              && (id(c).isEmpty() || id(c).equals("speaker_button") || id(c).equals("btn_audio_route"))
              && (explicitOff(v) || explicitOff(c) || on(c) || on(v)
                  || (!c.isCheckable() && !v.isCheckable()
                      && (named(v) || id(c).equals("speaker_button")
                          || id(c).equals("btn_audio_route"))))) {
            if (choice != null && !choice.equals(c))
              return null;
            choice = c;
          }
        }
      } else if ((!pressed || (allowPicker && option))
          && (buttons.contains(key) || key.equals("btn_audio_route") || named(v))) {
        boolean safe = allowed(v);
        AccessibilityNodeInfo c = v;
        for (int j = 0; safe && j < 3 && !c.isClickable(); j++) {
          c = c.getParent();
          safe = allowed(c);
        }
        if (safe && c.isClickable()) {
          String target = id(c);
          if (!target.isEmpty() && !buttons.contains(target) && !target.equals("btn_audio_route")
              && !(option && target.equals("audio_device_container")))
            continue;
          if (target.isEmpty() && !buttons.contains(key) && !key.equals("btn_audio_route") && !option) {
            if (!key.isEmpty() && !key.equals("txt_label_audio_route"))
              continue;
            if (!c.isCheckable() && !clean(c.getClassName()).endsWith("button") && !named(c)
                && !key.equals("txt_label_audio_route"))
              continue;
          }
          if (choice != null && !choice.equals(c))
            return null;
          choice = c;
        }
      }
      for (int j = 0; j < v.getChildCount() && q.size() < 280; j++) {
        AccessibilityNodeInfo child = v.getChild(j);
        if (child != null)
          q.add(child);
      }
    }
    return choice;
  }
  boolean external() {
    for (AudioDeviceInfo out : a.audio.getAvailableCommunicationDevices()) {
      int type = out.getType();
      if (type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO || type == AudioDeviceInfo.TYPE_BLE_HEADSET
          || type == AudioDeviceInfo.TYPE_WIRED_HEADSET || type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES
          || type == AudioDeviceInfo.TYPE_USB_HEADSET)
        return true;
    }
    return false;
  }
  void device(AudioDeviceInfo d) {
    if (d == null) {
      route.ended();
      return;
    }
    boolean speaker = d.getType() == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER;
    if (!speaker && d.getType() != AudioDeviceInfo.TYPE_BUILTIN_EARPIECE)
      route.ended();
    else
      route.observe(speaker);
  }
  void release(boolean sameCall) {
    a.h.removeCallbacks(this);
    done = true;
    String reason = "unchanged";
    try {
      if (!sameCall || a.audio.getMode() != AudioManager.MODE_IN_CALL) {
        reason = "call_ended";
        return;
      }
      if (!route.restore(true, call.isSpeaker()) || external()) {
        reason = "not_owned";
        return;
      }
      if (a.locked() || SubtitleService.service != a) {
        reason = "locked";
        return;
      }
      AccessibilityNodeInfo root = a.getRootInActiveWindow();
      if (!phone(root)) {
        reason = "dialer_hidden";
        return;
      }
      AccessibilityNodeInfo button = find(root, true);
      if (button == null || !button.refresh() || !phone(button) || !button.isClickable()
          || !button.isEnabled() || !button.isVisibleToUser()) {
        reason = "no_toggle";
        return;
      }
      if (a.audio.getMode() != AudioManager.MODE_IN_CALL || !call.isSpeaker() || external()) {
        reason = "changed";
        return;
      }
      boolean ok = button.performAction(AccessibilityNodeInfo.ACTION_CLICK);
      reason = ok ? "requested" : "rejected";
      if (ok)
        a.h.postDelayed(() -> {
          if (SubtitleService.service != a || a.speaker != null
              || a.audio.getMode() != AudioManager.MODE_IN_CALL)
            return;
          AudioDeviceInfo d = a.audio.getCommunicationDevice();
          boolean restored = d != null && d.getType() == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE;
          Log.i("DenwaLive", BuildInfo.TAG + " restore earpiece=" + restored);
          if (!restored && call.isSpeaker())
            manual();
        }, 850);
    } catch (RuntimeException ex) {
      reason = "unavailable";
    } finally {
      Log.i("DenwaLive", BuildInfo.TAG + " restore result=" + reason + " owned=" + route.owned);
      if (route.owned && sameCall && !reason.equals("requested") && !reason.equals("call_ended")
          && !reason.equals("changed") && !reason.equals("locked") && !reason.equals("not_owned"))
        manual();
      route.ended();
    }
  }
  void manual() {
    android.widget.Toast
        .makeText(a, "Проверьте громкую связь в Google Телефоне", android.widget.Toast.LENGTH_SHORT)
        .show();
  }
  void end(String why) {
    if (why.equals("active"))
      route.observe(true);
    else if (!route.owned)
      route.pending = false;
    done = true;
    a.h.removeCallbacks(this);
    Log.i("DenwaLive",
        BuildInfo.TAG + " speaker result=" + why + " clicked=" + pressed + " picker=" + selected
            + " dialer=" + sawDialer + " checks=" + seen
            + " ms=" + (SystemClock.elapsedRealtime() - start));
    if (TranslationService.capturing && !call.stop && !why.equals("active") && !why.equals("cancelled"))
      SubtitleService.listening("Включите громкую связь вручную");
  }
  void schedule(int ms) {
    a.h.removeCallbacks(this);
    a.h.postDelayed(this, ms);
  }
  public void run() {
    if (done)
      return;
    try {
      if (!valid()) {
        end("cancelled");
        return;
      }
      AudioDeviceInfo d = a.audio.getCommunicationDevice();
      if (d != null && d.getType() == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER) {
        end("active");
        return;
      }
      if (d != null && d.getType() != AudioDeviceInfo.TYPE_BUILTIN_EARPIECE) {
        end("external");
        return;
      }
      if (external()) {
        end("external");
        return;
      }
      long elapsed = SystemClock.elapsedRealtime() - start;
      if (elapsed >= 2600) {
        end("timeout");
        return;
      }
      if (d != null && !selected && elapsed < 2250) {
        AccessibilityNodeInfo root = a.getRootInActiveWindow();
        if (phone(root)) {
          sawDialer = true;
          seen++;
          AccessibilityNodeInfo target = find(root);
          if (target != null && valid() && target.refresh() && allowed(target)
              && target.isClickable()) {
            AudioDeviceInfo again = a.audio.getCommunicationDevice();
            if (again != null && again.getType() == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE) {
              boolean picker = pressed;
              if (!picker) {
                pressed = true;
                allowPicker = id(target).equals("btn_audio_route") || id(target).isEmpty();
              } else
                selected = true;
              boolean ok = target.performAction(AccessibilityNodeInfo.ACTION_CLICK);
              Log.i("DenwaLive",
                  BuildInfo.TAG + " speaker action=" + ok + " picker=" + picker + " ms=" + elapsed);
              if (!ok) {
                end("rejected");
                return;
              }
              route.requested();
              schedule(230);
              return;
            }
          }
        }
      }
      schedule(140);
    } catch (RuntimeException ex) {
      end("unavailable");
    }
  }
}
