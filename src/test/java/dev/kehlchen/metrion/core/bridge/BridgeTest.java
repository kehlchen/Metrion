package dev.kehlchen.metrion.core.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.metrion.api.ActivationFailure;
import dev.kehlchen.metrion.api.ActivationResult;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.config.ConfigException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class BridgeTest {

    private static final Logger LOG = Logger.getLogger("bridge-test");

    static {
        LOG.setLevel(Level.OFF);
    }

    private final UUID player = UUID.randomUUID();
    private final AtomicLong now = new AtomicLong(10_000);
    private final List<UUID> activations = new ArrayList<>();
    private ActivationResult nextResult = ActivationResult.success(Weapon.MACE);

    private BridgeHandler handler() {
        return new BridgeHandler(new BridgeSettings("G", 250), uuid -> {
            activations.add(uuid);
            return nextResult;
        }, now::get, LOG);
    }

    private static byte[] request(int id) {
        return new byte[] {0x02, (byte) (id >> 24), (byte) (id >> 16), (byte) (id >> 8), (byte) id};
    }

    @Test
    void decodesHelloAndRequest() throws Exception {
        assertEquals(new BridgeProtocol.Hello(1), BridgeProtocol.decode(new byte[] {0x01, 0x01}));
        assertEquals(new BridgeProtocol.UltimateRequest(0x01020304), BridgeProtocol.decode(request(0x01020304)));
    }

    @Test
    void rejectsBrokenMessages() {
        assertThrows(BridgeProtocol.ProtocolException.class, () -> BridgeProtocol.decode(new byte[0]));
        assertThrows(BridgeProtocol.ProtocolException.class, () -> BridgeProtocol.decode(new byte[] {0x01}));
        assertThrows(BridgeProtocol.ProtocolException.class, () -> BridgeProtocol.decode(new byte[] {0x02, 0, 0}));
        assertThrows(BridgeProtocol.ProtocolException.class, () -> BridgeProtocol.decode(new byte[] {0x7f}));
        assertThrows(BridgeProtocol.ProtocolException.class, () -> BridgeProtocol.decode(new byte[] {0x01, 0x01, 0x00}));
        assertThrows(BridgeProtocol.ProtocolException.class, () -> BridgeProtocol.decode(new byte[BridgeProtocol.MAX_CLIENT_MESSAGE + 1]));
        assertThrows(BridgeProtocol.ProtocolException.class, () -> BridgeProtocol.decode(null));
    }

    @Test
    void helloIsAnsweredWithVersionAndKey() {
        byte[] reply = handler().handle(player, new byte[] {0x01, 0x01}).get();
        assertEquals(List.of(0x81, 1, 1, (int) 'G'), toInts(reply));
    }

    @Test
    void unknownProtocolVersionIsIgnored() {
        assertTrue(handler().handle(player, new byte[] {0x01, 0x09}).isEmpty());
    }

    @Test
    void ultimateRequestUsesTheCentralActivationForTheConnectionsPlayer() {
        byte[] reply = handler().handle(player, request(7)).get();
        assertEquals(List.of(player), activations);
        assertEquals(List.of(0x82, 0, 0, 0, 7, 0), toInts(reply));
    }

    @Test
    void failuresAreReportedWithFixedCodes() {
        nextResult = ActivationResult.onCooldown(5_000);
        byte[] reply = handler().handle(player, request(1)).get();
        assertEquals(8, reply[reply.length - 1]);
    }

    @Test
    void everyFailureHasADistinctNonZeroCode() {
        Set<Integer> codes = new HashSet<>();
        for (ActivationFailure failure : ActivationFailure.values()) {
            int code = BridgeProtocol.codeOf(ActivationResult.failed(failure));
            assertTrue(code != 0, failure.name());
            assertTrue(codes.add(code), "duplicate code for " + failure);
        }
        assertEquals(0, BridgeProtocol.codeOf(ActivationResult.success(Weapon.SWORD)));
    }

    @Test
    void requestsComingTooFastAreDropped() {
        BridgeHandler handler = handler();
        assertTrue(handler.handle(player, request(1)).isPresent());
        now.addAndGet(100);
        assertTrue(handler.handle(player, request(2)).isEmpty());
        assertEquals(1, activations.size());
        now.addAndGet(150);
        assertTrue(handler.handle(player, request(3)).isPresent());
        assertEquals(2, activations.size());
    }

    @Test
    void throttleIsPerPlayer() {
        BridgeHandler handler = handler();
        assertTrue(handler.handle(player, request(1)).isPresent());
        assertTrue(handler.handle(UUID.randomUUID(), request(1)).isPresent());
    }

    @Test
    void garbageNeverReachesTheActivation() {
        BridgeHandler handler = handler();
        assertEquals(Optional.empty(), handler.handle(player, new byte[] {0x02, 0x00}));
        assertTrue(activations.isEmpty());
    }

    @Test
    void forgetClearsThrottleState() {
        BridgeHandler handler = handler();
        handler.handle(player, request(1));
        handler.forget(player);
        assertTrue(handler.handle(player, request(2)).isPresent());
    }

    @Test
    void settingsHaveDefaultsAndValidation() throws Exception {
        BridgeSettings defaults = BridgeSettings.from(Map.<String, Object>of()::get);
        assertEquals("G", defaults.ultimateKey());
        assertEquals(250, defaults.minRequestIntervalMillis());
        assertEquals("R", BridgeSettings.from(Map.<String, Object>of("modules.mod-bridge.ultimate-key", "R")::get).ultimateKey());
        assertThrows(ConfigException.class, () -> BridgeSettings.from(Map.<String, Object>of("modules.mod-bridge.ultimate-key", "no way")::get));
        assertThrows(ConfigException.class, () -> BridgeSettings.from(Map.<String, Object>of("modules.mod-bridge.min-request-interval-ms", -1)::get));
        assertFalse(BridgeSettings.from(Map.<String, Object>of("modules.mod-bridge.min-request-interval-ms", 0)::get).minRequestIntervalMillis() > 0);
    }

    private static List<Integer> toInts(byte[] bytes) {
        List<Integer> list = new ArrayList<>();
        for (byte b : bytes) list.add(b & 0xff);
        return list;
    }
}
