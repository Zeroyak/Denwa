package jp.denwa.miccheck;
import java.util.*;

// UI thread only. A segment may contain several turns with distinct audio offsets.
final class Dialogue {
  static final class Row {
    int id, at, order, voice;
    boolean confirmed, hy, waiting;
    String text;
    long flashUntil;
    Row(int id, int at, int order, int voice, boolean confirmed, String text) {
      this.id = id;
      this.at = at;
      this.order = order;
      this.voice = voice;
      this.confirmed = confirmed;
      this.text = text;
    }
    String ja() {
      int n = text.indexOf('\n');
      return n < 0 ? "" : text.substring(n + 1);
    }
  }
  final ArrayList<Row> history = new ArrayList<>(), drafts = new ArrayList<>(),
                       pending = new ArrayList<>();
  int segment;
  void clear() {
    segment = 0;
    history.clear();
    drafts.clear();
    pending.clear();
  }
  void add(int id, int at, int order, int voice, boolean done, String kept, boolean cut, String text) {
    if (id != segment) {
      segment = id;
      drafts.clear();
      pending.clear();
    }
    Row next = new Row(id, at, order, voice, done, text);
    if (!done) {
      drafts.add(next);
      if (!pending.isEmpty()) {
        Row prev = pending.get(pending.size() - 1);
        if (!cut || Turns.key(prev.ja()).equals(Turns.key(next.ja())))
          pending.remove(pending.size() - 1);
      }
      pending.add(next);
      return;
    }
    pending.clear();
    Set<String> keep = new HashSet<>(Arrays.asList(kept.split(",")));
    for (Row d : drafts)
      if (keep.contains(Integer.toString(d.at)))
        history.add(d);
    history.add(next);
    history.sort(Comparator.comparingInt(r -> r.order));
    while (history.size() > 30) history.remove(0);
    drafts.clear();
  }
  List<Row> rows(int count) {
    ArrayList<Row> all = new ArrayList<>(history);
    all.addAll(pending);
    return all.subList(Math.max(0, all.size() - count), all.size());
  }
  void discard(int at) {
    history.removeIf(r -> r.confirmed && r.at == at);
  }
  void relabel(int at, int voice) {
    if (voice != 1 && voice != 2)
      return;
    for (Row r : history)
      if (r.at == at && r.voice == -1 && r.confirmed)
        r.voice = voice;
  }
  Row find(int id, int at, boolean draft) {
    for (Row r : history)
      if (r.id == id && r.at == at && r.confirmed != draft)
        return r;
    return null;
  }
  Row refine(int id, int at, boolean draft, String text) {
    for (Row r : history)
      if (r.id == id && r.at == at && r.confirmed != draft) {
        r.text = text;
        r.hy = true;
        r.waiting = false;
        return r;
      }
    return null;
  }
}
