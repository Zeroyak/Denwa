package jp.denwa.miccheck;
import org.json.*;
final class Stream implements RecognitionText.Decoder {
  public String recognize(short[] pcm, String hint) throws Exception {
    return Engine.recognize(pcm, hint);
  }
  public void reset() {
    Engine.stream(null, 0, true, "");
  }
  int id, offset;
  String committed = "", draft = "";
  static String words(JSONArray a) throws Exception {
    StringBuilder b = new StringBuilder();
    if (a != null)
      for (int k = 0; k < a.length(); k++) b.append(a.getJSONObject(k).getString("text"));
    return b.toString();
  }
  public String push(int i, short[] pcm, boolean done, String context) throws Exception {
    if (i != id) {
      id = i;
      offset = 0;
      committed = draft = "";
    }
    JSONArray groups = new JSONArray(Engine.stream(pcm, offset, done, context));
    offset = pcm.length;
    for (int k = 0; k < groups.length(); k++) {
      JSONArray events = groups.getJSONArray(k);
      for (int n = 0; n < events.length(); n++) {
        JSONObject e = events.getJSONObject(n);
        switch (e.getString("type")) {
          case "commit":
            committed += words(e.optJSONArray("words"));
            draft = "";
            break;
          case "replace":
            committed = words(e.optJSONArray("words"));
            draft = "";
            break;
          case "partial":
            draft = words(e.optJSONArray("open")) + words(e.optJSONArray("tail"));
            break;
        }
      }
    }
    String out = (committed + draft).trim().replace("。.", "。");
    if (done && out.isEmpty())
      out = Engine.recognize(pcm, context);
    return out;
  }
}
