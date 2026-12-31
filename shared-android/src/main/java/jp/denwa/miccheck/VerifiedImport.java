package jp.denwa.miccheck;

import java.io.*;
import java.security.*;
import java.util.Locale;
import java.util.function.IntConsumer;

/** A failed, oversized or interrupted import leaves the installed file untouched. */
final class VerifiedImport {
  private VerifiedImport() {}

  static void copy(InputStream input, File target, long size, String expected, IntConsumer progress)
      throws IOException, GeneralSecurityException {
    File temp = File.createTempFile("denwa-import-", ".part", target.getParentFile());
    try {
      MessageDigest sha = MessageDigest.getInstance("SHA-256");
      try (FileOutputStream out = new FileOutputStream(temp)) {
        byte[] buffer = new byte[262144];
        long total = 0;
        for (int n; (n = input.read(buffer)) != -1; ) {
          total += n;
          if (total > size) throw new GeneralSecurityException();
          sha.update(buffer, 0, n);
          out.write(buffer, 0, n);
          progress.accept((int) (total * 100 / size));
        }
        if (total != size) throw new GeneralSecurityException();
        StringBuilder hex = new StringBuilder();
        for (byte b : sha.digest()) hex.append(String.format(Locale.ROOT, "%02x", b & 255));
        if (!expected.contentEquals(hex)) throw new GeneralSecurityException();
        out.getFD().sync();
      }
      if (!temp.renameTo(target)) throw new IOException("Cannot install model");
    } finally {
      temp.delete();
    }
  }
}
