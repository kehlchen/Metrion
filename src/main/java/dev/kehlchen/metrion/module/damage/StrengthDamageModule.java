package dev.kehlchen.metrion.module.damage;

import dev.kehlchen.metrion.core.config.ValueSource;
import dev.kehlchen.metrion.core.damage.DamageSettings;
import dev.kehlchen.metrion.core.damage.StrengthDamageCalculator;
import dev.kehlchen.metrion.core.module.Module;
import dev.kehlchen.metrion.core.module.ModuleContext;
import dev.kehlchen.metrion.core.strength.StrengthService;

/**
 * Adds the Strength bonus to damage that players cause. The settings are read each time the module is enabled, so
 * {@code /metrion module disable strength-damage} followed by {@code enable} applies config changes.
 */
public final class StrengthDamageModule implements Module {

    public static final String ID = "strength-damage";

    private final StrengthService strength;
    private final ValueSource config;
    private final DamagePhases phases;

    public StrengthDamageModule(StrengthService strength, ValueSource config, DamagePhases phases) {
        this.strength = strength;
        this.config = config;
        this.phases = phases;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void enable(ModuleContext context) throws Exception {
        DamageSettings settings = DamageSettings.from(config, strength.rules().max());
        context.registerListener(new StrengthDamageListener(strength, new StrengthDamageCalculator(settings), phases, context.logger()));
    }
}
