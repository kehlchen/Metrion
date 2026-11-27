package dev.kehlchen.metrion.core.lang;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LanguageTest {

    private MessageCatalog catalog() {
        MessageCatalog catalog = new MessageCatalog();
        catalog.put("en", Map.of("hello", "Hello <player>", "only-en", "English only"));
        catalog.put("de", Map.of("hello", "Hallo <player>"));
        return catalog;
    }

    @Test
    void usesRequestedLanguageFirst() {
        assertEquals("Hallo <player>", catalog().resolve("de", "en", "hello"));
    }

    @Test
    void fallsBackToServerDefaultThenEnglish() {
        MessageCatalog catalog = catalog();
        catalog.put("fr", Map.of("only-fr", "Seulement"));
        assertEquals("English only", catalog.resolve("de", "de", "only-en"));
        assertEquals("Seulement", catalog.resolve("de", "fr", "only-fr"));
    }

    @Test
    void missingKeyYieldsVisibleMarker() {
        String text = catalog().resolve("de", "en", "does.not.exist");
        assertTrue(text.contains("does.not.exist"));
    }

    @Test
    void languageCodesAreCaseInsensitive() {
        assertTrue(catalog().has("DE"));
        assertEquals("Hallo <player>", catalog().resolve("DE", "en", "hello"));
    }

    @Test
    void resolverPrefersOwnChoiceThenClientThenDefault() {
        Set<String> available = Set.of("en", "de");
        assertEquals("de", LanguageResolver.resolve("de", "en", true, available, "en"));
        assertEquals("de", LanguageResolver.resolve(null, "de", true, available, "en"));
        assertEquals("en", LanguageResolver.resolve(null, "de", false, available, "en"));
        assertEquals("en", LanguageResolver.resolve(null, "fr", true, available, "en"));
        assertEquals("en", LanguageResolver.resolve("xx", null, true, available, "en"));
    }
}
