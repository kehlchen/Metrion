package dev.kehlchen.metrion.core.lang;

import java.util.Set;

/** Chooses the language for one player: own choice, else detected client language, else the server default. */
public final class LanguageResolver {

    private LanguageResolver() {}

    /**
     * @param stored the language the player chose with /metrion lang, or null
     * @param clientLanguage language code reported by the game client (for example "de"), or null
     */
    public static String resolve(
            String stored, String clientLanguage, boolean autoDetect, Set<String> available, String defaultLanguage) {
        if (stored != null && available.contains(stored.toLowerCase())) {
            return stored.toLowerCase();
        }
        if (autoDetect && clientLanguage != null && available.contains(clientLanguage.toLowerCase())) {
            return clientLanguage.toLowerCase();
        }
        return defaultLanguage;
    }
}
