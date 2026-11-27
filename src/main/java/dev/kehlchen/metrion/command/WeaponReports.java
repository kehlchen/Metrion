package dev.kehlchen.metrion.command;

import static dev.kehlchen.metrion.core.lang.MessageService.ph;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.lang.MessageService;
import dev.kehlchen.metrion.core.unlock.Recipe;
import dev.kehlchen.metrion.core.unlock.SelectResult;
import dev.kehlchen.metrion.core.unlock.UnlockResult;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Tells a player what came of selecting a weapon or unlocking an ability. The commands and the menus use this same
 * class, so both give exactly the same answer for the same outcome.
 */
public final class WeaponReports {

    private final MessageService messages;
    private final Logger logger;

    public WeaponReports(MessageService messages, Logger logger) {
        this.messages = messages;
        this.logger = logger;
    }

    /** @return true when the weapon was selected */
    public boolean reportSelect(CommandSender sender, Player player, Weapon weapon, SelectResult result) {
        TagResolver name = weaponName(sender, weapon);
        switch (result.outcome()) {
            case SELECTED -> {
                messages.send(sender, "weapon.select.done", name);
                return true;
            }
            case MODULE_DISABLED -> messages.send(sender, "error.module-disabled");
            case PLAYER_NOT_LOADED -> messages.send(sender, "error.not-loaded", ph("player", player.getName()));
            case ALREADY_SELECTED -> messages.send(sender, "weapon.select.err.already", name);
            case NOT_UNLOCKED -> messages.send(sender, "weapon.select.err.not-unlocked", name);
            case IN_COMBAT -> messages.send(sender, "weapon.select.err.in-combat");
            case LIMIT_REACHED -> messages.send(
                    sender,
                    "weapon.select.err.limit",
                    ph("time", Durations.format(result.retryAtMillis() - System.currentTimeMillis())));
            case BUSY -> messages.send(sender, "error.busy");
            case ERROR -> messages.send(sender, "weapon.select.err.error");
        }
        return false;
    }

    public void reportSelectFailure(CommandSender sender, Player player, Throwable error) {
        logger.log(Level.SEVERE, "Selecting a weapon failed for " + player.getName(), error);
        messages.send(sender, "weapon.select.err.error");
    }

    /** @return true when the ability was unlocked */
    public boolean reportUnlock(CommandSender sender, Player player, Weapon weapon, AbilityKind kind, UnlockResult result) {
        TagResolver name = weaponName(sender, weapon);
        TagResolver kindName = Placeholder.component("ability", messages.render(sender, "weapon.kind." + kind.key()));
        switch (result.outcome()) {
            case UNLOCKED -> {
                messages.send(sender, "weapon.unlock.done", name, kindName);
                return true;
            }
            case MODULE_DISABLED -> messages.send(sender, "error.module-disabled");
            case PLAYER_NOT_LOADED -> messages.send(sender, "error.not-loaded", ph("player", player.getName()));
            case ALREADY_UNLOCKED -> messages.send(sender, "weapon.unlock.err.already", name, kindName);
            case MISSING_MATERIALS -> messages.send(sender, "weapon.unlock.err.missing", name, kindName, ph("materials", describe(result.recipe())));
            case BUSY -> messages.send(sender, "error.busy");
            case ERROR -> messages.send(sender, "weapon.unlock.err.error");
        }
        return false;
    }

    public void reportUnlockFailure(CommandSender sender, Player player, Throwable error) {
        logger.log(Level.SEVERE, "Unlocking an ability failed for " + player.getName(), error);
        messages.send(sender, "weapon.unlock.err.error");
    }

    private TagResolver weaponName(CommandSender sender, Weapon weapon) {
        return Placeholder.component("weapon", messages.render(sender, "weapon.name." + weapon.key()));
    }

    private static String describe(Recipe recipe) {
        if (recipe == null) return "-";
        return recipe.materials().entrySet().stream()
                .map(entry -> entry.getValue() + "x " + entry.getKey().toLowerCase())
                .collect(Collectors.joining(", "));
    }

    /** Local alias so the long class name is only written once. */
    private static final class Durations {
        static String format(long millis) {
            return dev.kehlchen.metrion.core.lang.Durations.format(millis);
        }
    }
}
