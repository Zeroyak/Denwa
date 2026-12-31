package jp.denwa.miccheck;
import java.util.*;
/** Session-local transcript. Reference identity distinguishes repeated sentences. */
final class CaptionHistory {
  private CaptionHistory() {}
  static volatile String history = "";
  static final Deque<String> lines = new ArrayDeque<>();
  static synchronized void save(String value) {
    lines.addFirst(value);
    if (lines.size() > 30)
      lines.removeLast();
    history = String.join("\n\n", lines);
  }
  static synchronized void discard(String value) {
    if (value != null && lines.peekFirst() == value) {
      lines.removeFirst();
      history = String.join("\n\n", lines);
    }
  }
  static synchronized void replaceLine(String before, String after) {
    ArrayDeque<String> copy = new ArrayDeque<>();
    for (String line : lines) copy.add(line == before ? after : line);
    lines.clear();
    lines.addAll(copy);
    history = String.join("\n\n", lines);
  }
  static synchronized void clear() {
    lines.clear();
    history = "";
  }
  static synchronized String recent(int n) {
    StringBuilder s = new StringBuilder();
    for (String v : lines) {
      if (n-- <= 0)
        break;
      s.append("• ").append(v.split("\n", 2)[0]).append("\n");
    }
    return s.length() == 0 ? "Пока нет завершённых реплик" : s.toString().trim();
  }
}
