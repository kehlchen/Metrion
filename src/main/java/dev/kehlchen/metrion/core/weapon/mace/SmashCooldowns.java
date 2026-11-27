package dev.kehlchen.metrion.core.weapon.mace;

import dev.kehlchen.metrion.core.ability.CooldownStarter;
import dev.kehlchen.metrion.core.cooldown.CooldownId;
import java.util.UUID;
import java.util.function.ToLongBiFunction;

/**
 * Rules for the Mace smash cooldown (decision O-35, documentation 0.3):
 * <ul>
 *   <li>Applies to every player with a Mace, whatever their Strength, selection or unlocks. Only the length depends
 *       on the passive, and it is fixed at the moment of the smash.</li>
 *   <li>While it runs the Mace cannot be used at all, not even for normal hits.</li>
 *   <li>It is only ever stored through the central cooldown service ({@code mace.smash}); death, Strength loss,
 *       logout and weapon switches do not touch it.</li>
 *   <li>While the Mace Ultimate runs, the cooldown is neither checked nor started. A cooldown that was running when
 *       the Ultimate began is paused: after the Ultimate it continues with the time that was left at its start.</li>
 * </ul>
 */
public final class SmashCooldowns {

    /** Handle for a paused cooldown; {@link #resume()} gives the remaining time back exactly once. */
    public final class Pause {
        private final UUID player;
        private final long remainingMillis;
        private boolean resumed;

        private Pause(UUID player, long remainingMillis) {
            this.player = player;
            this.remainingMillis = remainingMillis;
        }

        /** Remaining time at the moment the pause started; 0 when no cooldown was running. */
        public long remainingMillis() {
            return remainingMillis;
        }

        /** Restarts the cooldown with the stored remaining time. Does nothing when none was running or already resumed. */
        public void resume() {
            if (resumed) return;
            resumed = true;
            if (remainingMillis > 0) {
                starter.start(player, CooldownId.MACE_SMASH, remainingMillis);
            }
        }
    }

    private final MaceSettings settings;
    private final CooldownStarter starter;
    private final ToLongBiFunction<UUID, CooldownId> remaining;

    public SmashCooldowns(MaceSettings settings, CooldownStarter starter, ToLongBiFunction<UUID, CooldownId> remaining) {
        this.settings = settings;
        this.starter = starter;
        this.remaining = remaining;
    }

    /** Milliseconds the Mace stays blocked for this player; 0 when it may be used. */
    public long blockedMillis(UUID player) {
        return Math.max(0, remaining.applyAsLong(player, CooldownId.MACE_SMASH));
    }

    /** Starts the cooldown after a smash and returns its length. */
    public long startAfterSmash(UUID player, boolean passiveUsable) {
        long length = settings.smashCooldownFor(passiveUsable);
        starter.start(player, CooldownId.MACE_SMASH, length);
        return length;
    }

    /** Pauses the running cooldown for the Ultimate. The stored expiry is not touched, so a crash cannot lose it. */
    public Pause pause(UUID player) {
        return new Pause(player, blockedMillis(player));
    }
}
