package dev.kehlchen.metrion.core.bridge;

import dev.kehlchen.metrion.api.ActivationResult;
import dev.kehlchen.metrion.core.time.TimeSource;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.logging.Logger;

/**
 * Turns incoming bridge payloads into replies. The player comes from the connection the payload arrived on.
 * Ultimate requests go through the same activation as the command and the Java API. Main thread only.
 */
public final class BridgeHandler {

    private final BridgeSettings settings;
    private final Function<UUID, ActivationResult> activation;
    private final RequestThrottle throttle;
    private final TimeSource clock;
    private final Logger logger;
    private final Set<UUID> warned = new HashSet<>();

    public BridgeHandler(
            BridgeSettings settings,
            Function<UUID, ActivationResult> activation,
            TimeSource clock,
            Logger logger) {
        this.settings = settings;
        this.activation = activation;
        this.throttle = new RequestThrottle(settings.minRequestIntervalMillis());
        this.clock = clock;
        this.logger = logger;
    }

    /** @return the reply to send back, or empty when the payload is ignored */
    public Optional<byte[]> handle(UUID player, byte[] payload) {
        BridgeProtocol.ClientMessage message;
        try {
            message = BridgeProtocol.decode(payload);
        } catch (BridgeProtocol.ProtocolException e) {
            warnOnce(player, "sent an invalid bridge message (" + e.getMessage() + ")");
            return Optional.empty();
        }
        if (message instanceof BridgeProtocol.Hello hello) {
            if (hello.version() != BridgeProtocol.VERSION) {
                warnOnce(player, "uses bridge protocol version " + hello.version()
                        + " but this server speaks version " + BridgeProtocol.VERSION + "; ignored");
                return Optional.empty();
            }
            return Optional.of(BridgeProtocol.encodeHelloAck(settings.ultimateKey()));
        }
        BridgeProtocol.UltimateRequest request = (BridgeProtocol.UltimateRequest) message;
        if (!throttle.tryAcquire(player, clock.nowMillis())) {
            return Optional.empty(); // too many requests: dropped without an answer
        }
        return Optional.of(BridgeProtocol.encodeUltimateResult(request.requestId(), activation.apply(player)));
    }

    public void forget(UUID player) {
        throttle.forget(player);
        warned.remove(player);
    }

    private void warnOnce(UUID player, String what) {
        if (warned.add(player)) {
            logger.warning("Player " + player + " " + what);
        }
    }
}
