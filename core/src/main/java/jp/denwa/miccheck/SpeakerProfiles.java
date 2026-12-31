package jp.denwa.miccheck;

import java.util.*;

/** Speaker profiles are private to one conversation. */
final class SpeakerProfiles {
  interface Extractor {
    float[] embed(short[] samples, int end);
  }
  private final Extractor model;
  SpeakerProfiles(Extractor model) {
    this.model = model;
  }
  private float[] a, b, brief;
  int briefAt;

  int lastAt = -2000, lastLabel;
  static double dot(float[] a, float[] b) {
    double sum = 0;
    for (int k = 0; k < a.length; k++) sum += a[k] * b[k];
    return sum;
  }
  static boolean unit(float[] a) {
    double n = Math.sqrt(dot(a, a));
    if (!(n > 0.00001) || !Double.isFinite(n))
      return false;
    for (int i = 0; i < a.length; i++) a[i] /= n;
    return true;
  }
  static void update(float[] a, float[] x) {
    for (int k = 0; k < x.length; k++) a[k] = 0.88f * a[k] + 0.12f * x[k];
    unit(a);
  }
  int identify(float[] x) {
    if (x == null || !unit(x))
      return -1;
    if (a == null) {
      a = x;
      return 1;
    }
    double u = dot(a, x);
    if (b == null) {
      if (u < 0.32) {
        b = x;
        return 2;
      }
      if (u < 0.41)
        return -1;
      if (u > 0.52)
        update(a, x);
      return 1;
    }
    double v = dot(b, x);
    if (Math.max(u, v) < 0.38 || Math.abs(u - v) < 0.09)
      return -1;
    if (Math.max(u, v) > 0.53)
      update(u > v ? a : b, x);
    return u > v ? 1 : 2;
  }
  int match(short[] pcm, int end, int at, int voiced) {
    if (model == null)
      return 0;
    if (voiced < 16 || end < 14400) {
      if (a == null || b == null || end < 9600 || voiced < 9)
        return -1;
      try {
        float[] x = model.embed(pcm, end);
        if (x == null || !unit(x))
          return -1;
        // Combine agreeing short embeddings without training either speaker on uncertain audio.
        if (brief != null && at > briefAt && at - briefAt <= 1800 && dot(brief, x) > 0.56) {
          for (int k = 0; k < x.length; k++) x[k] += brief[k];
          unit(x);
        }
        brief = x;
        briefAt = at;
        double u = dot(a, x), v = dot(b, x);
        return Math.max(u, v) >= 0.52 && Math.abs(u - v) >= 0.2 ? (u > v ? 1 : 2) : -1;
      } catch (RuntimeException e) {
        return -1;
      }
    }
    brief = null;
    if (at >= lastAt && at - lastAt < 600)
      return lastLabel;
    lastAt = at;
    try {
      // A long cumulative embedding can hide a second voice. Inspect a trailing window
      // without updating either profile from a potentially mixed segment.
      if (a != null && b != null && end >= 38400 && lastLabel > 0) {
        float[] recent = model.embed(java.util.Arrays.copyOfRange(pcm, end - 17600, end), 17600);
        if (recent != null && unit(recent)) {
          double x = dot(a, recent), y = dot(b, recent);
          if (Math.max(x, y) >= 0.48 && Math.abs(x - y) >= 0.18)
            return lastLabel = x > y ? 1 : 2;
        }
      }
      return lastLabel = identify(model.embed(pcm, end));
    } catch (RuntimeException e) {
      return lastLabel = -1;
    }
  }
  void clear() {
    a = b = brief = null;
  }
}
