package dev.kehlchen.metrion.core.ability;

import dev.kehlchen.metrion.core.cooldown.CooldownId;
import java.util.UUID;

/** Starts a cooldown (the {@code CooldownService} provides this). */
@FunctionalInterface
public interface CooldownStarter {

    void start(UUID player, CooldownId id, long durationMillis);
}
