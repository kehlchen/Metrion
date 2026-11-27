package dev.kehlchen.metrion.core.api;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.ActivationResult;
import dev.kehlchen.metrion.api.ActivationSource;
import dev.kehlchen.metrion.api.MetrionApi;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.ability.AbilityService;
import dev.kehlchen.metrion.core.ability.UltimateService;
import dev.kehlchen.metrion.core.cooldown.CooldownService;
import dev.kehlchen.metrion.core.strength.StrengthService;
import dev.kehlchen.metrion.core.unlock.AbilityRef;
import dev.kehlchen.metrion.core.unlock.CombatStatus;
import dev.kehlchen.metrion.core.unlock.LoadoutService;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.Predicate;

/** Implementation of the public API. It only delegates to the core services, so it has no rules of its own. */
public final class MetrionApiImpl implements MetrionApi {

    private final StrengthService strength;
    private final LoadoutService loadouts;
    private final CooldownService cooldowns;
    private final AbilityService abilities;
    private final UltimateService ultimates;
    private final Predicate<String> moduleEnabled;
    private final CombatStatus combat;

    public MetrionApiImpl(
            StrengthService strength,
            LoadoutService loadouts,
            CooldownService cooldowns,
            AbilityService abilities,
            UltimateService ultimates,
            Predicate<String> moduleEnabled,
            CombatStatus combat) {
        this.strength = strength;
        this.loadouts = loadouts;
        this.cooldowns = cooldowns;
        this.abilities = abilities;
        this.ultimates = ultimates;
        this.moduleEnabled = moduleEnabled;
        this.combat = combat;
    }

    @Override
    public OptionalInt strength(UUID player) {
        return strength.find(Objects.requireNonNull(player, "player")).map(OptionalInt::of).orElseGet(OptionalInt::empty);
    }

    @Override
    public Optional<Weapon> selectedWeapon(UUID player) {
        return loadouts.selected(Objects.requireNonNull(player, "player"));
    }

    @Override
    public boolean isUnlocked(UUID player, Weapon weapon, AbilityKind kind) {
        return loadouts.isUnlocked(Objects.requireNonNull(player, "player"), weapon, kind);
    }

    @Override
    public boolean isUsable(UUID player, Weapon weapon, AbilityKind kind) {
        OptionalInt current = strength(player);
        return current.isPresent() && loadouts.isUsable(player, weapon, kind, current.getAsInt());
    }

    @Override
    public long cooldownRemainingMillis(UUID player, Weapon weapon, AbilityKind kind) {
        Objects.requireNonNull(player, "player");
        if (strength.find(player).isEmpty()) {
            return 0;
        }
        return cooldowns.remainingMillis(player, new AbilityRef(weapon, kind).cooldownId());
    }

    @Override
    public boolean hasActiveUltimate(UUID player) {
        return abilities.isActive(Objects.requireNonNull(player, "player"));
    }

    @Override
    public boolean isInCombat(UUID player) {
        return combat.isInCombat(Objects.requireNonNull(player, "player"));
    }

    @Override
    public boolean isModuleEnabled(String moduleId) {
        return moduleEnabled.test(Objects.requireNonNull(moduleId, "moduleId"));
    }

    @Override
    public ActivationResult activateUltimate(UUID player, ActivationSource source) {
        return ultimates.activate(Objects.requireNonNull(player, "player"), Objects.requireNonNull(source, "source"));
    }
}
