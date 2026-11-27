package dev.kehlchen.metrion.core.pack;

import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.config.SettingsReader;
import dev.kehlchen.metrion.core.config.ValueSource;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * {@code modules.resource-pack.*}: the resource packs sent to players when they join.
 *
 * @param required the client must accept the packs or it is disconnected (the client enforces this)
 * @param delayTicks how long after joining the packs are sent, so the client is ready to take them
 * @param prompt text shown on the accept screen in MiniMessage format; empty for none
 * @param packs at least one pack
 */
public record ResourcePackSettings(boolean required, int delayTicks, String prompt, List<Pack> packs) {

    /**
     * One pack. The id is derived from url and hash, so it stays the same while the pack stays the same and changes
     * when the pack is replaced; the client then downloads it again instead of using a stale copy.
     *
     * @param sha1 40 lower-case hex characters
     */
    public record Pack(UUID id, URI uri, String sha1) {}

    public static final String ROOT = "modules.resource-pack";
    private static final Pattern SHA1 = Pattern.compile("[0-9a-f]{40}");

    public ResourcePackSettings {
        if (packs.isEmpty()) {
            throw new IllegalArgumentException("at least one pack is needed");
        }
        packs = List.copyOf(packs);
    }

    public static ResourcePackSettings from(ValueSource source) throws ConfigException {
        SettingsReader r = new SettingsReader(source, ROOT);
        boolean required = r.bool("required", true);
        int delay = r.integer("send-delay-ticks", 20, 0, 1200);
        String prompt = "";
        Object rawPrompt = r.raw("prompt");
        if (rawPrompt != null) {
            if (rawPrompt instanceof String text) {
                prompt = text;
            } else {
                r.error(ROOT + ".prompt must be text");
            }
        }

        List<Pack> packs = new ArrayList<>();
        Object rawPacks = r.raw("packs");
        if (!(rawPacks instanceof List<?> list) || list.isEmpty()) {
            r.error(ROOT + ".packs needs at least one entry with url and sha1 (the module sends nothing otherwise)");
        } else {
            Set<String> seen = new HashSet<>();
            int index = 0;
            for (Object item : list) {
                index++;
                String where = ROOT + ".packs entry " + index;
                if (!(item instanceof Map<?, ?> map)) {
                    r.error(where + " must have url and sha1");
                    continue;
                }
                Object url = map.get("url");
                Object hash = map.get("sha1");
                URI uri = parseUrl(url);
                if (uri == null) {
                    r.error(where + ": url must be a http or https address (found '" + url + "')");
                }
                String sha1 = hash instanceof String h ? h.trim().toLowerCase(Locale.ROOT) : "";
                if (!SHA1.matcher(sha1).matches()) {
                    r.error(where + ": sha1 must be 40 hexadecimal characters (found '" + hash + "')");
                }
                if (uri != null && SHA1.matcher(sha1).matches()) {
                    if (!seen.add(uri.toString())) {
                        r.error(where + ": the url " + uri + " is listed twice");
                    } else {
                        packs.add(new Pack(idOf(uri, sha1), uri, sha1));
                    }
                }
            }
        }
        r.finish();
        return new ResourcePackSettings(required, delay, prompt, packs);
    }

    static UUID idOf(URI uri, String sha1) {
        return UUID.nameUUIDFromBytes((uri + "|" + sha1).getBytes(StandardCharsets.UTF_8));
    }

    private static URI parseUrl(Object value) {
        if (!(value instanceof String text) || text.isBlank()) {
            return null;
        }
        try {
            URI uri = URI.create(text.trim());
            String scheme = uri.getScheme();
            boolean web = scheme != null && (scheme.equalsIgnoreCase("https") || scheme.equalsIgnoreCase("http"));
            return web && uri.getHost() != null ? uri : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
