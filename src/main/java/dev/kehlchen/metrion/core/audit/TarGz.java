package dev.kehlchen.metrion.core.audit;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.zip.GZIPOutputStream;

/** Writes a single file into a .tar.gz archive (POSIX ustar). No external library needed. */
final class TarGz {

    private static final int BLOCK = 512;

    private TarGz() {}

    static void writeSingleFile(Path source, String entryName, Path target) throws IOException {
        long size = Files.size(source);
        long modified = Files.getLastModifiedTime(source).toMillis() / 1000;
        try (OutputStream out = new GZIPOutputStream(Files.newOutputStream(target));
                InputStream in = Files.newInputStream(source)) {
            out.write(header(entryName, size, modified));
            in.transferTo(out);
            int padding = (int) ((BLOCK - (size % BLOCK)) % BLOCK);
            out.write(new byte[padding]);
            out.write(new byte[BLOCK * 2]); // end-of-archive marker
        }
    }

    static byte[] header(String name, long size, long modifiedSeconds) {
        byte[] nameBytes = name.getBytes(StandardCharsets.UTF_8);
        if (nameBytes.length > 100) {
            throw new IllegalArgumentException("Archive entry name too long: " + name);
        }
        byte[] h = new byte[BLOCK];
        System.arraycopy(nameBytes, 0, h, 0, nameBytes.length);
        put(h, 100, "0000644\0");
        put(h, 108, "0000000\0");
        put(h, 116, "0000000\0");
        put(h, 124, String.format("%011o", size) + "\0");
        put(h, 136, String.format("%011o", modifiedSeconds) + "\0");
        Arrays.fill(h, 148, 156, (byte) ' '); // checksum field counts as spaces while summing
        h[156] = '0'; // regular file
        put(h, 257, "ustar\0");
        put(h, 263, "00");
        long sum = 0;
        for (byte b : h) {
            sum += b & 0xff;
        }
        put(h, 148, String.format("%06o", sum) + "\0 ");
        return h;
    }

    private static void put(byte[] target, int offset, String text) {
        byte[] bytes = text.getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(bytes, 0, target, offset, bytes.length);
    }
}
