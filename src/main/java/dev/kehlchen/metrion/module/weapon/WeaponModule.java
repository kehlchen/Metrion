package dev.kehlchen.metrion.module.weapon;

import dev.kehlchen.metrion.api.AbilityEndReason;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.ability.Ultimate;
import dev.kehlchen.metrion.core.module.Module;
import dev.kehlchen.metrion.core.module.ModuleContext;
import dev.kehlchen.metrion.module.ability.AbilityModule;
import dev.kehlchen.metrion.module.damage.DamagePhases;
import dev.kehlchen.metrion.module.damage.StrengthDamageModule;
import java.util.Set;
import org.bukkit.scheduler.BukkitTask;

/** Common frame of the weapon modules: dependencies, Ultimate registration with correct cleanup, hooks and tasks. */
public abstract class WeaponModule implements Module {

    protected final WeaponContext services;
    protected final WeaponAccess access;
    private final String id;
    private final boolean usesDamage;

    protected WeaponModule(String id, boolean usesDamage, WeaponContext services) {
        this.id = id;
        this.usesDamage = usesDamage;
        this.services = services;
        this.access = new WeaponAccess(services.loadouts(), services.strength());
    }

    @Override
    public final String id() {
        return id;
    }

    /** Modules that change damage hang their hooks into the pipeline of the Strength damage module. */
    @Override
    public final Set<String> dependencies() {
        return usesDamage ? Set.of(AbilityModule.ID, StrengthDamageModule.ID) : Set.of(AbilityModule.ID);
    }

    /** Registers the Ultimate; on disable running Ultimates end first, then it is unregistered (cleanups run newest first). */
    protected final void registerUltimate(ModuleContext context, Ultimate ultimate) {
        services.registry().register(ultimate);
        Weapon weapon = ultimate.weapon();
        context.addCleanup(() -> services.registry().unregister(ultimate));
        context.addCleanup(() -> services.abilities().endWeapon(weapon, AbilityEndReason.MODULE_DISABLED));
    }

    protected final void hook(ModuleContext context, DamagePhases.Phase phase, DamagePhases.Hook hook) {
        context.addCleanup(services.damage().register(phase, hook));
    }

    /** One repeating task for the whole module (never one per player). */
    protected final void repeat(ModuleContext context, long periodTicks, Runnable task) {
        BukkitTask handle = services.plugin().getServer().getScheduler().runTaskTimer(services.plugin(), task, periodTicks, periodTicks);
        context.addCleanup(handle::cancel);
    }
}
