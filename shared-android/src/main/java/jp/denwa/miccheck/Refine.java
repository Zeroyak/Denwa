package jp.denwa.miccheck;

/** Stable JNI entry points exported by libdenwahy.so. */
final class Refine {
  private Refine() {}
  static native boolean init(String file);
  static synchronized native byte[] decode(byte[] text, int ticket);
  static native int bump();
}
