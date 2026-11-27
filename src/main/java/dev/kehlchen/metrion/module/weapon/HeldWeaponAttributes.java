package dev.kehlchen.metrion.module.weapon;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.Weapon;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.plugin.Plugin;

/**
 * Keeps attribute totals (attack speed, attack damage) at the passive's values while the player holds the weapon with
 * the passive usable, and removes them otherwise. A module calls {@link #refreshAll} from its one repeating task and
 * registers {@link #listener()} so a hand change is picked up in the next tick.
 */
public final class HeldWeaponAttributes {

    /** One attribute that is set to a total value. */
    public record Target(Attribute attribute, String id, double total) {}

    private final Plugin plugin;
    private final WeaponAccess access;
    private final Weapon weapon;
    private final List<Target> targets;
    private final List<NamespacedKey> keys;
    private final Set<UUID> applied = ConcurrentHashMap.newKeySet();

    public HeldWeaponAttributes(Plugin plugin, WeaponAccess access, Weapon weapon, List<Target> targets) {
        this.plugin = plugin;
        this.access = access;
        this.weapon = weapon;
        this.targets = List.copyOf(targets);
        this.keys = targets.stream().map(t -> new NamespacedKey(plugin, t.id())).toList();
    }

    public void refresh(Player player) {
        boolean want = access.usableWithItem(player, weapon, AbilityKind.PASSIVE);
        if (want) {
            for (int i = 0; i < targets.size(); i++) {
                double total = targets.get(i).total();
                AttributeEffects.setTotal(player, targets.get(i).attribute(), keys.get(i), base -> total);
            }
            applied.add(player.getUniqueId());
        } else if (applied.remove(player.getUniqueId())) {
            clear(player);
        }
    }

    private void clear(Player player) {
        for (int i = 0; i < targets.size(); i++) {
            AttributeEffects.clear(player, targets.get(i).attribute(), keys.get(i));
        }
    }

    public void refreshAll() {
        plugin.getServer().getOnlinePlayers().forEach(this::refresh);
    }

    /** Removes every change (module disabled). */
    public void clearAll() {
        plugin.getServer().getOnlinePlayers().forEach(this::clear);
        applied.clear();
    }

    private void refreshNextTick(Player player) {
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) refresh(player);
        });
    }

    public Listener listener() {
        return new Listener() {
            @EventHandler
            public void onHeld(PlayerItemHeldEvent event) {
                refreshNextTick(event.getPlayer());
            }

            @EventHandler
            public void onSwap(PlayerSwapHandItemsEvent event) {
                refreshNextTick(event.getPlayer());
            }

            @EventHandler
            public void onJoin(PlayerJoinEvent event) {
                refreshNextTick(event.getPlayer());
            }

            @EventHandler
            public void onQuit(PlayerQuitEvent event) {
                applied.remove(event.getPlayer().getUniqueId());
            }
        };
    }
}
