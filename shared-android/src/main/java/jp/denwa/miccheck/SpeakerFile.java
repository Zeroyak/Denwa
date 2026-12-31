package jp.denwa.miccheck;

import android.content.Context;
import java.io.*;
import java.security.MessageDigest;

/** Only load a verified private copy. The external file may change during import. */
final class SpeakerFile {
  private SpeakerFile() {}

  static File verified(Context context) throws Exception {
    File imported = new File(context.getFilesDir(), LanguagePair.SPEAKER_MODEL);
    if (imported.isFile()) return imported;
    File[] media = context.getExternalMediaDirs();
    if (media.length == 0 || media[0] == null) return null;
    File source = new File(media[0], LanguagePair.SPEAKER_MODEL);
    if (!source.isFile()) return null;
    File staged = File.createTempFile("speaker-", ".part", context.getCacheDir());
    try {
      MessageDigest sha = MessageDigest.getInstance("SHA-256");
      try (InputStream in = new FileInputStream(source);
          OutputStream out = new FileOutputStream(staged)) {
        byte[] buffer = new byte[262144];
        long total = 0;
        for (int n; (n = in.read(buffer)) != -1; ) {
          total += n;
          if (total > 32L * 1024 * 1024) throw new IOException("Speaker model too large");
          sha.update(buffer, 0, n);
          out.write(buffer, 0, n);
        }
      }
      StringBuilder hex = new StringBuilder();
      for (byte b : sha.digest()) hex.append(String.format("%02x", b & 255));
      if (!LanguagePair.SPEAKER_SHA256.contentEquals(hex))
        throw new IOException("Speaker SHA-256 mismatch");
      File target = new File(context.getCacheDir(), LanguagePair.SPEAKER_MODEL);
      if (!staged.renameTo(target)) throw new IOException("Cannot install speaker model");
      return target;
    } finally {
      staged.delete();
    }
  }
}
