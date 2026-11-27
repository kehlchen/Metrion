package dev.kehlchen.metrion.core.unlock;

import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.cooldown.CooldownId;
import java.util.List;
import java.util.UUID;

/**
 * A committed weapon selection.
 *
 * @param previous weapon before the change; null when none was selected
 * @param countedAsSwitch whether the change used up one of the allowed switches
 * @param resetCooldowns cooldowns of the new weapon that were reset by the switch
 */
public record SelectionChange(
        UUID player, Weapon previous, Weapon selected, boolean countedAsSwitch, List<CooldownId> resetCooldowns) {}
