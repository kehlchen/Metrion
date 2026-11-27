package dev.kehlchen.metrion.module.ability;

import dev.kehlchen.metrion.api.AbilityEndReason;
import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.core.ability.AbilityService;
import dev.kehlchen.metrion.core.ability.AbilitySettings;
import dev.kehlchen.metrion.core.config.ValueSource;
import dev.kehlchen.metrion.core.module.Module;
import dev.kehlchen.metrion.core.module.ModuleContext;
import dev.kehlchen.metrion.core.strength.StrengthChange;
import dev.kehlchen.metrion.core.strength.StrengthService;
import dev.kehlchen.metrion.core.unlock.LoadoutService;
import dev.kehlchen.metrion.core.unlock.SelectionChange;
import dev.kehlchen.metrion.module.unlock.UnlockModule;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Runs Ultimates: tick for durations, ending on death, logout, weapon switch and Strength loss. Weapon modules
 * (later phases) depend on this module and register their Ultimate with the registry.
 */
public final class AbilityModule implements Module {

    public static final String ID = "ability";
    private static final long TICK_PERIOD = 5L;

    private final AbilityService abilities;
    private final LoadoutService loadouts;
    private final StrengthService strength;
    private final ValueSource config;

    public AbilityModule(AbilityService abilities, LoadoutService loadouts, StrengthService strength, ValueSource config) {
        this.abilities = abilities;
        this.loadouts = loadouts;
        this.strength = strength;
        this.config = config;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Set<String> dependencies() {
        return Set.of(UnlockModule.ID);
    }

    @Override
    public void enable(ModuleContext context) throws Exception {
        abilities.enable(AbilitySettings.from(config));
        // Registered first, so it runs last: ends whatever still runs with MODULE_DISABLED.
        context.addCleanup(abilities::disable);

        context.registerListener(new AbilityListener(abilities));
        context.runRepeating(abilities::tick, TICK_PERIOD);

        Consumer<StrengthChange> onStrength = change -> {
            int required = loadouts.settings().map(s -> s.requiredStrength(AbilityKind.ULTIMATE)).orElse(Integer.MAX_VALUE);
            if (change.newValue() < required) {
                abilities.end(change.player(), AbilityEndReason.STRENGTH_LOSS);
            }
        };
        strength.addListener(onStrength);
        context.addCleanup(() -> strength.removeListener(onStrength));

        Consumer<SelectionChange> onSelection = change -> abilities.end(change.player(), AbilityEndReason.WEAPON_SWITCH);
        loadouts.addSelectionListener(onSelection);
        context.addCleanup(() -> loadouts.removeSelectionListener(onSelection));
    }
}
