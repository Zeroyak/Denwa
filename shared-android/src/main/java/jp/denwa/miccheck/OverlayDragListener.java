package jp.denwa.miccheck;

import static jp.denwa.miccheck.Ui.*;

import android.view.MotionEvent;
import android.view.View;

/** A fresh gesture state for each draggable part of the overlay. */
final class OverlayDragListener implements View.OnTouchListener {
  private final SubtitleService owner;
  OverlayDragListener(SubtitleService owner) {
    this.owner = owner;
  }
  float x, y;
  int left, top;
  boolean moved;
  public boolean onTouch(View v, MotionEvent e) {
    if (owner.panel == null)
      return false;
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        x = e.getRawX();
        y = e.getRawY();
        left = owner.params.x;
        top = owner.params.y;
        moved = false;
        return true;
      case MotionEvent.ACTION_MOVE:
        float dx = e.getRawX() - x, dy = e.getRawY() - y;
        if (Math.abs(dx) + Math.abs(dy) > dp(owner, 6))
          moved = true;
        if (moved) {
          owner.position(left + (int) dx, top + (int) dy);
          owner.move();
        }
        return true;
      case MotionEvent.ACTION_UP:
        if (!moved)
          v.performClick();
        else
          prefs(owner)
              .edit()
              .putInt(owner.mini ? "bx" : "x", owner.params.x)
              .putInt(owner.mini ? "by" : "y", owner.params.y)
              .apply();
        return true;
      default:
        return true;
    }
  }
}
