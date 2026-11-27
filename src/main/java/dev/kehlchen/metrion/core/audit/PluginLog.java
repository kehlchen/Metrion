package dev.kehlchen.metrion.core.audit;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * The plugin's own log file: {@code latest.log} in the log folder, rolled over at midnight into
 * {@code log-<date>.tar.gz}. Independent of the server console log. Thread-safe.
 */
public final class PluginLog implements AutoCloseable {

    public enum Level { INFO, WARN, ERROR }

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Path dir;
    private final boolean enabled;
    private final int keepArchives;
    private final Clock clock;
    private BufferedWriter writer;
    private LocalDate currentDay;
    private boolean failureReported;

    /** @param keepArchives number of archives to keep; 0 keeps all */
    public PluginLog(Path dir, boolean enabled, int keepArchives, Clock clock) {
        this.dir = dir;
        this.enabled = enabled;
        this.keepArchives = keepArchives;
        this.clock = clock;
    }

    private Path latest() {
        return dir.resolve("latest.log");
    }

    /** Archives a log left over from an earlier day, then starts appending to {@code latest.log}. */
    public synchronized void open() throws IOException {
        if (!enabled) return;
        Files.createDirectories(dir);
        LocalDate today = LocalDate.now(clock);
        if (Files.exists(latest()) && Files.size(latest()) > 0) {
            LocalDate fileDay = LocalDate.ofInstant(Files.getLastModifiedTime(latest()).toInstant(), clock.getZone());
            if (fileDay.isBefore(today)) {
                archive(fileDay);
            }
        }
        currentDay = today;
        writer = newWriter();
    }

    public void info(String component, String message) {
        log(Level.INFO, component, message);
    }

    public void warn(String component, String message) {
        log(Level.WARN, component, message);
    }

    public void error(String component, String message) {
        log(Level.ERROR, component, message);
    }

    public synchronized void log(Level level, String component, String message) {
        if (!enabled || writer == null) return;
        try {
            LocalDate today = LocalDate.now(clock);
            if (!today.equals(currentDay)) {
                writer.close();
                archive(currentDay);
                currentDay = today;
                writer = newWriter();
            }
            writer.write("[" + STAMP.format(LocalDateTime.now(clock)) + "] [" + level + "] [" + component + "] "
                    + message.replace('\n', ' '));
            writer.newLine();
            writer.flush();
        } catch (IOException e) {
            if (!failureReported) {
                failureReported = true;
                System.err.println("[Metrion] Writing the plugin log failed: " + e);
            }
        }
    }

    @Override
    public synchronized void close() {
        if (writer == null) return;
        try {
            writer.close();
        } catch (IOException e) {
            System.err.println("[Metrion] Closing the plugin log failed: " + e);
        }
        writer = null;
    }

    private BufferedWriter newWriter() throws IOException {
        return Files.newBufferedWriter(
                latest(), StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    private void archive(LocalDate day) throws IOException {
        Path target = dir.resolve("log-" + day + ".tar.gz");
        for (int n = 2; Files.exists(target); n++) {
            target = dir.resolve("log-" + day + "-" + n + ".tar.gz");
        }
        TarGz.writeSingleFile(latest(), "log-" + day + ".log", target);
        Files.delete(latest());
        prune();
    }

    private void prune() throws IOException {
        if (keepArchives <= 0) return;
        List<Path> archives;
        try (Stream<Path> files = Files.list(dir)) {
            archives = files.filter(p -> {
                        String name = p.getFileName().toString();
                        return name.startsWith("log-") && name.endsWith(".tar.gz");
                    })
                    .sorted(Comparator.comparingLong(PluginLog::modified))
                    .toList();
        }
        for (int i = 0; i < archives.size() - keepArchives; i++) {
            Files.deleteIfExists(archives.get(i));
        }
    }

    private static long modified(Path p) {
        try {
            return Files.getLastModifiedTime(p).toMillis();
        } catch (IOException e) {
            return 0;
        }
    }
}
