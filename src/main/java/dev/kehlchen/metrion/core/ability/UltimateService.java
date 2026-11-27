package dev.kehlchen.metrion.core.ability;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.ActivationFailure;
import dev.kehlchen.metrion.api.ActivationResult;
import dev.kehlchen.metrion.api.ActivationSource;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.cooldown.CooldownId;
import dev.kehlchen.metrion.core.strength.StrengthService;
import dev.kehlchen.metrion.core.unlock.AbilityRef;
import dev.kehlchen.metrion.core.unlock.Loadout;
import dev.kehlchen.metrion.core.unlock.LoadoutService;
import dev.kehlchen.metrion.core.unlock.UnlockSettings;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.ToLongBiFunction;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Central Ultimate activation. The {@code /metrion ultimate} command, the Java API and the client mod bridge all
 * call {@link #activate}, so they cannot validate differently. Main thread only.
 */
public final class UltimateService {

    private final LoadoutService loadouts;
    private final StrengthService strength;
    private final AbilityService abilities;
    private final UltimateRegistry registry;
    private final ToLongBiFunction<UUID, CooldownId> cooldownRemaining;
    private final AbilityEvents events;
    private final Logger logger;

    public UltimateService(
            LoadoutService loadouts,
            StrengthService strength,
            AbilityService abilities,
            UltimateRegistry registry,
            ToLongBiFunction<UUID, CooldownId> cooldownRemaining,
            AbilityEvents events,
            Logger logger) {
        this.loadouts = loadouts;
        this.strength = strength;
        this.abilities = abilities;
        this.registry = registry;
        this.cooldownRemaining = cooldownRemaining;
        this.events = events;
        this.logger = logger;
    }

    public ActivationResult activate(UUID player, ActivationSource source) {
        Optional<Loadout> loadout = loadouts.loadout(player);
        OptionalInt currentStrength = strength.find(player).map(OptionalInt::of).orElseGet(OptionalInt::empty);
        boolean loaded = loadout.isPresent() && currentStrength.isPresent();

        Weapon selected = loadout.map(Loadout::selected).orElse(null);
        Optional<Ultimate> ultimate = selected == null ? Optional.empty() : registry.find(selected);
        UnlockSettings settings = loadouts.settings().orElse(null);
        AbilityRef ref = selected == null ? null : new AbilityRef(selected, AbilityKind.ULTIMATE);

        ActivationGate gate = new ActivationGate(
                settings != null && abilities.isEnabled(),
                loaded,
                selected,
                abilities.isActive(player),
                ultimate.isPresent(),
                loaded && selected != null && loadout.get().isUnlocked(ref),
                currentStrength.orElse(0),
                settings == null ? Integer.MAX_VALUE : settings.requiredStrength(AbilityKind.ULTIMATE),
                ref == null ? 0 : cooldownRemaining.applyAsLong(player, ref.cooldownId()),
                () -> ultimate.map(u -> u.checkExtra(player)).orElse(Optional.empty()));

        ActivationResult result = gate.evaluate();
        if (!result.success()) {
            return result;
        }

        if (!events.beforeActivate(player, selected, source)) {
            return ActivationResult.failed(ActivationFailure.CANCELLED);
        }
        try {
            if (!abilities.start(player, ultimate.get())) {
                return ActivationResult.failed(ActivationFailure.ERROR);
            }
        } catch (RuntimeException e) {
            logger.log(Level.SEVERE, "Starting the " + selected.key() + " Ultimate of " + player + " failed", e);
            return ActivationResult.failed(ActivationFailure.ERROR);
        }
        return result;
    }
}
