package dev.kehlchen.metrion.core.config;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Validated core settings from config.yml. Every field is read by the plugin; there are no unused options.
 */
public record CoreSettings(
        String defaultLanguage,
        boolean autoDetectLanguage,
        int strengthMin,
        int strengthStart,
        int strengthMax,
        String storageFile,
        boolean backupBeforeMigration,
        boolean pluginLogEnabled,
        int pluginLogKeepArchives) {

    private static final Pattern LANGUAGE = Pattern.compile("[a-z]{2,3}");

    public static CoreSettings from(ValueSource src) throws ConfigException {
        List<String> errors = new ArrayList<>();

        String language = string(src, "language.default", "en", errors).toLowerCase();
        boolean autoDetect = bool(src, "language.auto-detect-client", true, errors);
        int min = integer(src, "strength.min", 0, errors);
        int start = integer(src, "strength.start", 2, errors);
        int max = integer(src, "strength.max", 5, errors);
        String file = string(src, "storage.file", "data.db", errors);
        boolean backup = bool(src, "storage.backup-before-migration", true, errors);
        boolean logEnabled = bool(src, "logging.plugin-log", true, errors);
        int keep = integer(src, "logging.keep-archives", 14, errors);

        if (!LANGUAGE.matcher(language).matches()) {
            errors.add("language.default must be a language code such as 'en' or 'de' (was '" + language + "')");
        }
        if (min < 0) {
            errors.add("strength.min must not be negative (was " + min + ")");
        }
        if (min > max) {
            errors.add("strength.min (" + min + ") must not be greater than strength.max (" + max + ")");
        }
        if (start < min || start > max) {
            errors.add("strength.start (" + start + ") must be between strength.min and strength.max");
        }
        if (file.isBlank() || file.contains("..") || file.startsWith("/") || file.startsWith("\\") || file.contains(":")) {
            errors.add("storage.file must be a plain relative path inside the plugin folder (was '" + file + "')");
        }
        if (keep < 0) {
            errors.add("logging.keep-archives must not be negative; use 0 to keep all archives (was " + keep + ")");
        }

        if (!errors.isEmpty()) {
            throw new ConfigException(errors);
        }
        return new CoreSettings(language, autoDetect, min, start, max, file, backup, logEnabled, keep);
    }

    /** Names of settings that differ from {@code other} and are only applied after a restart. */
    public List<String> restartRequiredDifferences(CoreSettings other) {
        List<String> keys = new ArrayList<>();
        if (strengthMin != other.strengthMin) keys.add("strength.min");
        if (strengthStart != other.strengthStart) keys.add("strength.start");
        if (strengthMax != other.strengthMax) keys.add("strength.max");
        if (!storageFile.equals(other.storageFile)) keys.add("storage.file");
        if (backupBeforeMigration != other.backupBeforeMigration) keys.add("storage.backup-before-migration");
        if (pluginLogEnabled != other.pluginLogEnabled) keys.add("logging.plugin-log");
        if (pluginLogKeepArchives != other.pluginLogKeepArchives) keys.add("logging.keep-archives");
        return keys;
    }

    private static String string(ValueSource src, String path, String def, List<String> errors) {
        Object v = src.get(path);
        if (v == null) return def;
        if (v instanceof String s) return s;
        errors.add(path + " must be text");
        return def;
    }

    private static int integer(ValueSource src, String path, int def, List<String> errors) {
        Object v = src.get(path);
        if (v == null) return def;
        if (v instanceof Integer || v instanceof Long || v instanceof Short || v instanceof Byte) {
            return ((Number) v).intValue();
        }
        errors.add(path + " must be a whole number");
        return def;
    }

    private static boolean bool(ValueSource src, String path, boolean def, List<String> errors) {
        Object v = src.get(path);
        if (v == null) return def;
        if (v instanceof Boolean b) return b;
        errors.add(path + " must be true or false");
        return def;
    }
}
