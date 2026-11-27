package dev.kehlchen.metrion.api;

import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

/**
 * Public entry point for other plugins. Obtain it from the Bukkit services manager:
 *
 * <pre>{@code
 * MetrionApi api = Bukkit.getServicesManager().load(MetrionApi.class);
 * }</pre>
 *
 * <p>The API is available as soon as Metrion is enabled, independent of which modules are switched on. When the
 * module behind a call is switched off the call returns an empty value or {@link ActivationFailure#MODULE_DISABLED};
 * it never throws because of that. Call it on the server main thread only.
 *
 * @since 0.4
 */
public interface MetrionApi {

    /** Strength of an online player; empty when the player's data is not loaded. */
    OptionalInt strength(UUID player);

    /** Selected weapon; empty when none is selected or the player's data is not loaded. */
    Optional<Weapon> selectedWeapon(UUID player);

    /** Whether the ability has been permanently unlocked. False when the player's data is not loaded. */
    boolean isUnlocked(UUID player, Weapon weapon, AbilityKind kind);

    /**
     * Whether the ability can be used right now: unlocked, its weapon selected and the Strength requirement met.
     * Cooldowns and ability-specific conditions are not part of this check.
     */
    boolean isUsable(UUID player, Weapon weapon, AbilityKind kind);

    /** Remaining cooldown of an ability in milliseconds, 0 when it is not on cooldown. */
    long cooldownRemainingMillis(UUID player, Weapon weapon, AbilityKind kind);

    /** Whether the player currently has an Ultimate running. */
    boolean hasActiveUltimate(UUID player);

    /**
     * Whether the player is combat-tagged: damaged a player or was damaged by one within the configured time. Always
     * false while the {@code combat} module is switched off.
     */
    boolean isInCombat(UUID player);

    /** Id of a module as shown by {@code /metrion module list}. */
    boolean isModuleEnabled(String moduleId);

    /**
     * Asks to start the Ultimate of the player's selected weapon. Runs exactly the same validation as the
     * {@code /metrion ultimate} command and the client mod bridge.
     */
    ActivationResult activateUltimate(UUID player, ActivationSource source);
}
