package jp.denwa.miccheck;
import com.k2fsa.sherpa.onnx.SpeakerEmbeddingExtractor;
final class Voices {
  static volatile SpeakerEmbeddingExtractor model;
  static volatile String first = "Голос А", second = "Голос Б";
  static String name(int v) {
    return v == 1 ? first : v == 2 ? second : v == 0 ? "Речь" : "Голос ?";
  }
  static String label(int v) {
    return v == 0 ? "" : name(v) + " · ";
  }
  static SpeakerProfiles profiles() {
    SpeakerEmbeddingExtractor current = model;
    return new SpeakerProfiles(current == null ? null : current::embed);
  }
}
