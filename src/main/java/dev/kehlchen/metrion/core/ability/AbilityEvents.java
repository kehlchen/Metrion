package dev.kehlchen.metrion.core.ability;

import dev.kehlchen.metrion.api.AbilityEndReason;
import dev.kehlchen.metrion.api.ActivationSource;
import dev.kehlchen.metrion.api.Weapon;
import java.util.UUID;

/** Outgoing notifications; the Paper layer turns them into Bukkit events. */
public interface AbilityEvents {

    /** Called before an Ultimate starts. Returning false cancels the activation. */
    boolean beforeActivate(UUID player, Weapon weapon, ActivationSource source);

    /** Called after an Ultimate has ended and its effects were undone. */
    void afterEnd(UUID player, Weapon weapon, AbilityEndReason reason);

    AbilityEvents NONE = new AbilityEvents() {
        @Override
        public boolean beforeActivate(UUID player, Weapon weapon, ActivationSource source) {
            return true;
        }

        @Override
        public void afterEnd(UUID player, Weapon weapon, AbilityEndReason reason) {}
    };
}
