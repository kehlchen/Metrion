package dev.kehlchen.metrion.core.lang;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Raw (MiniMessage) message texts per language with a fallback chain: requested language, then the server default
 * language, then English. Pure data; rendering happens elsewhere.
 */
public final class MessageCatalog {

    public static final String FALLBACK_LANGUAGE = "en";

    private final Map<String, Map<String, String>> messages = new HashMap<>();

    public void put(String language, Map<String, String> flatMessages) {
        messages.put(language.toLowerCase(), Map.copyOf(flatMessages));
    }

    public Set<String> languages() {
        return Set.copyOf(messages.keySet());
    }

    public boolean has(String language) {
        return language != null && messages.containsKey(language.toLowerCase());
    }

    public Optional<String> lookup(String language, String key) {
        if (language == null) return Optional.empty();
        Map<String, String> map = messages.get(language.toLowerCase());
        return map == null ? Optional.empty() : Optional.ofNullable(map.get(key));
    }

    /** Never returns null. A missing key yields a visible marker so gaps are noticed instead of hidden. */
    public String resolve(String language, String defaultLanguage, String key) {
        for (String candidate : new String[] {language, defaultLanguage, FALLBACK_LANGUAGE}) {
            Optional<String> found = lookup(candidate, key);
            if (found.isPresent()) return found.get();
        }
        return "<red>[missing message: " + key + "]</red>";
    }
}
