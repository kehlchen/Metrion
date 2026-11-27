package dev.kehlchen.metrion.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.metrion.core.config.ConfigException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ResourcePackSettingsTest {

    private static final String HASH = "0123456789abcdef0123456789abcdef01234567";

    private static Map<String, Object> pack(String url, String sha1) {
        Map<String, Object> m = new HashMap<>();
        m.put("url", url);
        m.put("sha1", sha1);
        return m;
    }

    private static ResourcePackSettings read(Map<String, Object> cfg) throws ConfigException {
        return ResourcePackSettings.from(cfg::get);
    }

    @Test
    void defaultsAreRequiredWithAShortDelay() throws ConfigException {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put("modules.resource-pack.packs", List.of(pack("https://example.org/a.zip", HASH)));
        ResourcePackSettings s = read(cfg);
        assertTrue(s.required());
        assertEquals(20, s.delayTicks());
        assertEquals("", s.prompt());
        assertEquals(1, s.packs().size());
        assertEquals("https://example.org/a.zip", s.packs().get(0).uri().toString());
    }

    @Test
    void severalPacksAreKeptInOrderAndHashesAreLowerCased() throws ConfigException {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put("modules.resource-pack.required", false);
        cfg.put("modules.resource-pack.send-delay-ticks", 0);
        cfg.put("modules.resource-pack.prompt", "<gray>hello");
        cfg.put("modules.resource-pack.packs", List.of(
                pack("https://example.org/a.zip", HASH.toUpperCase()), pack("http://example.org/b.zip", HASH)));
        ResourcePackSettings s = read(cfg);
        assertFalse(s.required());
        assertEquals("<gray>hello", s.prompt());
        assertEquals(List.of("https://example.org/a.zip", "http://example.org/b.zip"),
                s.packs().stream().map(p -> p.uri().toString()).toList());
        assertEquals(HASH, s.packs().get(0).sha1());
    }

    @Test
    void thePackIdIsStableAndChangesWithTheHashOrTheUrl() throws ConfigException {
        Map<String, Object> a = new HashMap<>();
        a.put("modules.resource-pack.packs", List.of(pack("https://example.org/a.zip", HASH)));
        Map<String, Object> sameAgain = new HashMap<>(a);
        Map<String, Object> newHash = new HashMap<>();
        newHash.put("modules.resource-pack.packs", List.of(pack("https://example.org/a.zip", "f".repeat(40))));
        Map<String, Object> newUrl = new HashMap<>();
        newUrl.put("modules.resource-pack.packs", List.of(pack("https://example.org/other.zip", HASH)));
        assertEquals(read(a).packs().get(0).id(), read(sameAgain).packs().get(0).id());
        assertFalse(read(a).packs().get(0).id().equals(read(newHash).packs().get(0).id()));
        assertFalse(read(a).packs().get(0).id().equals(read(newUrl).packs().get(0).id()));
    }

    @Test
    void withoutAnyPackTheConfigIsRejected() {
        assertThrows(ConfigException.class, () -> read(new HashMap<>()));
        Map<String, Object> empty = new HashMap<>();
        empty.put("modules.resource-pack.packs", List.of());
        assertThrows(ConfigException.class, () -> read(empty));
    }

    @Test
    void badEntriesAreAllReportedTogether() {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put("modules.resource-pack.send-delay-ticks", 99999);
        cfg.put("modules.resource-pack.packs", List.of(
                pack("ftp://example.org/a.zip", HASH), // wrong scheme
                pack("https://example.org/b.zip", "nothex"), // bad hash
                "just text", // not an entry
                pack("", HASH))); // no url
        ConfigException e = assertThrows(ConfigException.class, () -> read(cfg));
        assertEquals(5, e.errors().size());
    }

    @Test
    void theSameUrlTwiceIsAnError() {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put("modules.resource-pack.packs", List.of(
                pack("https://example.org/a.zip", HASH), pack("https://example.org/a.zip", "f".repeat(40))));
        assertThrows(ConfigException.class, () -> read(cfg));
    }
}
