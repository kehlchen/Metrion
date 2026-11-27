package dev.kehlchen.metrion.core.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CoreSettingsTest {

    private CoreSettings load(Map<String, Object> values) throws ConfigException {
        return CoreSettings.from(values::get);
    }

    @Test
    void emptyConfigGivesTheDocumentedDefaults() throws Exception {
        CoreSettings s = load(new HashMap<>());
        assertEquals("en", s.defaultLanguage());
        assertTrue(s.autoDetectLanguage());
        assertEquals(0, s.strengthMin());
        assertEquals(2, s.strengthStart());
        assertEquals(5, s.strengthMax());
        assertEquals("data.db", s.storageFile());
        assertTrue(s.backupBeforeMigration());
        assertTrue(s.pluginLogEnabled());
        assertEquals(14, s.pluginLogKeepArchives());
    }

    @Test
    void validValuesAreRead() throws Exception {
        CoreSettings s = load(Map.of("language.default", "DE", "strength.max", 7, "strength.start", 3));
        assertEquals("de", s.defaultLanguage());
        assertEquals(7, s.strengthMax());
        assertEquals(3, s.strengthStart());
    }

    @Test
    void allProblemsAreReportedAtOnce() {
        ConfigException e = assertThrows(
                ConfigException.class,
                () -> load(Map.of(
                        "strength.min", 4,
                        "strength.start", 1,
                        "strength.max", 3,
                        "language.default", "english",
                        "storage.file", "../outside.db")));
        List<String> errors = e.errors();
        assertTrue(errors.stream().anyMatch(m -> m.contains("strength.min")));
        assertTrue(errors.stream().anyMatch(m -> m.contains("strength.start")));
        assertTrue(errors.stream().anyMatch(m -> m.contains("language.default")));
        assertTrue(errors.stream().anyMatch(m -> m.contains("storage.file")));
    }

    @Test
    void wrongTypesAreErrorsNotSilentDefaults() {
        ConfigException e = assertThrows(
                ConfigException.class,
                () -> load(Map.of("strength.max", "five", "logging.plugin-log", "yes", "language.default", 5)));
        assertEquals(3, e.errors().size());
    }

    @Test
    void restartRequiredDifferencesAreListed() throws Exception {
        CoreSettings a = load(new HashMap<>());
        CoreSettings b = load(Map.of("strength.max", 6, "language.default", "de"));
        assertEquals(List.of("strength.max"), a.restartRequiredDifferences(b));
        assertTrue(a.restartRequiredDifferences(a).isEmpty());
        assertFalse(a.restartRequiredDifferences(b).contains("language.default"));
    }
}
