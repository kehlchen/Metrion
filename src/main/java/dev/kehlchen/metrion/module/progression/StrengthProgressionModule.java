package dev.kehlchen.metrion.module.progression;

import dev.kehlchen.metrion.core.config.ValueSource;
import dev.kehlchen.metrion.core.items.BottleRegistry;
import dev.kehlchen.metrion.core.lang.MessageService;
import dev.kehlchen.metrion.core.module.Module;
import dev.kehlchen.metrion.core.module.ModuleContext;
import dev.kehlchen.metrion.core.progression.DeathProgression;
import dev.kehlchen.metrion.core.progression.ProgressionSettings;
import dev.kehlchen.metrion.core.strength.StrengthService;

/** Strength loss on death, Strength gain or Strength Bottle drop for the killer. */
public final class StrengthProgressionModule implements Module {

    public static final String ID = "strength-progression";

    private final ValueSource config;
    private final StrengthService strength;
    private final BottleRegistry bottles;
    private final MessageService messages;

    public StrengthProgressionModule(
            ValueSource config, StrengthService strength, BottleRegistry bottles, MessageService messages) {
        this.config = config;
        this.strength = strength;
        this.bottles = bottles;
        this.messages = messages;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void enable(ModuleContext context) throws Exception {
        ProgressionSettings settings = ProgressionSettings.from(config);
        context.registerListener(new DeathProgressionListener(
                strength,
                new DeathProgression(strength.rules(), settings.killNeedsVictimStrength()),
                new KillerResolver(),
                bottles,
                messages,
                context.logger()));
    }
}
