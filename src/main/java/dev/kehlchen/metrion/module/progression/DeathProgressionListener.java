package dev.kehlchen.metrion.module.progression;

import dev.kehlchen.metrion.core.items.BottleRegistry;
import dev.kehlchen.metrion.core.lang.MessageService;
import dev.kehlchen.metrion.core.progression.DeathProgression;
import dev.kehlchen.metrion.core.strength.StrengthReason;
import dev.kehlchen.metrion.core.strength.StrengthService;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Every real player death costs the victim one Strength level, whatever the cause. A killer other than the victim
 * gains one level or, at the maximum, a Strength Bottle drops at the place of death. A victim who had no Strength left
 * gives the killer nothing (setting kill-needs-victim-strength).
 *
 * <p>NOT COMPILED AND NOT RUN against Paper 26.3.
 */
final class DeathProgressionListener implements Listener {

    private final StrengthService strength;
    private final DeathProgression progression;
    private final KillerResolver killers;
    private final BottleRegistry bottles;
    private final MessageService messages;
    private final Logger logger;
    /** Server tick of the last processed death per player; guards against processing one death twice. */
    private final Map<UUID, Integer> lastProcessedTick = new HashMap<>();

    DeathProgressionListener(
            StrengthService strength,
            DeathProgression progression,
            KillerResolver killers,
            BottleRegistry bottles,
            MessageService messages,
            Logger logger) {
        this.strength = strength;
        this.progression = progression;
        this.killers = killers;
        this.bottles = bottles;
        this.messages = messages;
        this.logger = logger;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent event) {
        try {
            process(event);
        } catch (RuntimeException e) {
            logger.log(Level.SEVERE, "Strength change after a death could not be processed", e);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastProcessedTick.remove(event.getPlayer().getUniqueId());
    }

    private void process(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        int tick = Bukkit.getCurrentTick();
        Integer previous = lastProcessedTick.put(victim.getUniqueId(), tick);
        if (previous != null && previous == tick) {
            return;
        }

        Optional<Integer> victimLevel = strength.find(victim.getUniqueId());
        if (victimLevel.isEmpty()) {
            logger.warning("Death of " + victim.getName() + " ignored: their Strength data is not loaded");
            return;
        }

        Optional<Player> killer = killers.resolve(event);
        OptionalInt killerLevel = killer
                .flatMap(player -> strength.find(player.getUniqueId()))
                .map(OptionalInt::of)
                .orElse(OptionalInt.empty());

        DeathProgression.Resolution outcome = progression.resolve(victimLevel.get(), killerLevel);

        strength.set(victim.getUniqueId(), outcome.victimNew(), StrengthReason.DEATH);
        if (killer.isPresent() && outcome.killerNew().isPresent() && !outcome.dropBottle()) {
            strength.set(killer.get().getUniqueId(), outcome.killerNew().getAsInt(), StrengthReason.KILL);
        }
        if (killer.isPresent() && outcome.victimHadNothing()) {
            // A player with no Strength left has nothing to give; tell the killer why nothing happened.
            messages.send(killer.get(), "progression.no-reward", MessageService.ph("player", victim.getName()));
        }
        if (outcome.dropBottle()) {
            dropBottle(victim);
        }
    }

    private void dropBottle(Player victim) {
        Optional<ItemStack> bottle = bottles.create();
        if (bottle.isEmpty()) {
            logger.warning("A Strength Bottle should drop for the killer of " + victim.getName()
                    + " but the Strength Bottle item is not available yet (module 'items', phase 5)");
            return;
        }
        // World#dropItemNaturally instead of the drop list, so the bottle also drops with keepInventory.
        victim.getWorld().dropItemNaturally(victim.getLocation(), bottle.get());
    }
}
