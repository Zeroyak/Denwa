package com.k2fsa.sherpa.onnx;
public final class SpeakerEmbeddingExtractor {
  public static final class Config {
    public String model, provider = "cpu";
    public int numThreads = 2;
    public boolean debug = false;
  }
  private native long newFromFile(Config config);
  private native long createStream(long p);
  private native boolean isReady(long p, long stream);
  private native float[] compute(long p, long stream);
  private final long ptr;
  public SpeakerEmbeddingExtractor(String path) {
    Config cfg = new Config();
    cfg.model = path;
    ptr = newFromFile(cfg);
    if (ptr == 0)
      throw new IllegalArgumentException("speaker model");
  }
  public synchronized float[] embed(short[] pcm, int end) {
    int n = Math.min(end, 25600);
    float[] f = new float[n];
    for (int k = 0; k < n; k++) f[k] = pcm[end - n + k] / 32768f;
    OnlineStream stream = new OnlineStream();
    long s = createStream(ptr);
    if (s == 0)
      return null;
    try {
      stream.acceptWaveform(s, f, 16000);
      stream.inputFinished(s);
      return isReady(ptr, s) ? compute(ptr, s) : null;
    } finally {
      stream.delete(s);
    }
  }
}
final class OnlineStream {
  native void acceptWaveform(long ptr, float[] samples, int rate);
  native void inputFinished(long ptr);
  native void delete(long ptr);
}
