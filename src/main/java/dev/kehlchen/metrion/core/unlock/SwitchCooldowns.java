package dev.kehlchen.metrion.core.unlock;

import dev.kehlchen.metrion.core.cooldown.CooldownId;
import java.util.List;
import java.util.UUID;

/** Resets the cooldowns of a newly selected weapon (the {@code CooldownService} implements this over its policy). */
@FunctionalInterface
public interface SwitchCooldowns {

    List<CooldownId> resetFor(UUID player, String newWeaponKey);
}
