package dev.kehlchen.metrion.core.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PluginLogTest {

    private static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    /** Reads the single entry of a .tar.gz written by TarGz: returns {name, content}. */
    private static String[] readSingleEntry(Path archive) throws Exception {
        try (InputStream in = new GZIPInputStream(Files.newInputStream(archive))) {
            byte[] all = in.readAllBytes();
            String name = new String(all, 0, 100, StandardCharsets.US_ASCII).trim().replace("\0", "");
            String sizeText = new String(all, 124, 11, StandardCharsets.US_ASCII);
            int size = Integer.parseInt(sizeText, 8);
            String content = new String(all, 512, size, StandardCharsets.UTF_8);
            assertEquals("ustar", new String(all, 257, 5, StandardCharsets.US_ASCII));
            assertEquals(0, all.length % 512);
            return new String[] {name, content};
        }
    }

    @Test
    void tarHeaderChecksumIsValid() throws Exception {
        byte[] header = TarGz.header("x.log", 3, 1_700_000_000L);
        long expected = Long.parseLong(new String(header, 148, 6, StandardCharsets.US_ASCII), 8);
        long sum = 0;
        for (int i = 0; i < 512; i++) {
            sum += (i >= 148 && i < 156) ? ' ' : (header[i] & 0xff);
        }
        assertEquals(expected, sum);
        assertTrue(new ByteArrayInputStream(header).available() == 512);
    }

    @Test
    void writesLinesToLatestLog(@TempDir Path dir) throws Exception {
        MutableClock clock = new MutableClock(Instant.parse("2026-11-18T10:00:00Z"));
        try (PluginLog log = new PluginLog(dir, true, 14, clock)) {
            log.open();
            log.info("core", "started");
            log.error("db", "line one\nline two");
        }
        List<String> lines = Files.readAllLines(dir.resolve("latest.log"));
        assertEquals(2, lines.size());
        assertTrue(lines.get(0).startsWith("[2026-11-18 10:00:00] [INFO] [core] started"));
        assertTrue(lines.get(1).contains("[ERROR] [db] line one line two"));
    }

    @Test
    void midnightRollsOverIntoADatedArchive(@TempDir Path dir) throws Exception {
        MutableClock clock = new MutableClock(Instant.parse("2026-11-18T23:59:00Z"));
        try (PluginLog log = new PluginLog(dir, true, 14, clock)) {
            log.open();
            log.info("core", "before midnight");
            clock.advance(Duration.ofMinutes(2));
            log.info("core", "after midnight");
        }
        Path archive = dir.resolve("log-2026-11-18.tar.gz");
        assertTrue(Files.exists(archive));
        String[] entry = readSingleEntry(archive);
        assertEquals("log-2026-11-18.log", entry[0]);
        assertTrue(entry[1].contains("before midnight"));
        assertFalse(entry[1].contains("after midnight"));

        String latest = Files.readString(dir.resolve("latest.log"));
        assertTrue(latest.contains("after midnight"));
        assertFalse(latest.contains("before midnight"));
    }

    @Test
    void leftoverLogFromAnEarlierDayIsArchivedOnOpen(@TempDir Path dir) throws Exception {
        Path latest = dir.resolve("latest.log");
        Files.writeString(latest, "old entry\n");
        Files.setLastModifiedTime(latest, FileTime.from(Instant.parse("2026-11-16T12:00:00Z")));

        MutableClock clock = new MutableClock(Instant.parse("2026-11-18T08:00:00Z"));
        try (PluginLog log = new PluginLog(dir, true, 14, clock)) {
            log.open();
            log.info("core", "fresh");
        }
        String[] entry = readSingleEntry(dir.resolve("log-2026-11-16.tar.gz"));
        assertTrue(entry[1].contains("old entry"));
        assertFalse(Files.readString(latest).contains("old entry"));
    }

    @Test
    void oldArchivesBeyondTheLimitAreDeleted(@TempDir Path dir) throws Exception {
        MutableClock clock = new MutableClock(Instant.parse("2026-11-10T12:00:00Z"));
        try (PluginLog log = new PluginLog(dir, true, 2, clock)) {
            log.open();
            for (int day = 0; day < 4; day++) {
                log.info("core", "day " + day);
                clock.advance(Duration.ofDays(1));
                log.info("core", "next");
                // give each archive a distinct, increasing modification time
                try (Stream<Path> files = Files.list(dir)) {
                    long base = Instant.parse("2026-11-10T00:00:00Z").toEpochMilli();
                    int d = day;
                    files.filter(p -> p.getFileName().toString().endsWith(".tar.gz"))
                            .forEach(p -> {
                                try {
                                    if (Files.getLastModifiedTime(p).toMillis() > base + 365L * 86_400_000) {
                                        Files.setLastModifiedTime(p, FileTime.fromMillis(base + d * 86_400_000L));
                                    }
                                } catch (Exception ignored) {
                                    // test helper only
                                }
                            });
                }
            }
        }
        try (Stream<Path> files = Files.list(dir)) {
            long archives = files.filter(p -> p.getFileName().toString().endsWith(".tar.gz")).count();
            assertTrue(archives <= 2, "expected at most 2 archives but found " + archives);
        }
    }

    @Test
    void disabledLogWritesNothing(@TempDir Path dir) throws Exception {
        PluginLog log = new PluginLog(dir, false, 14, Clock.systemUTC());
        log.open();
        log.info("core", "ignored");
        log.close();
        assertFalse(Files.exists(dir.resolve("latest.log")));
    }
}
