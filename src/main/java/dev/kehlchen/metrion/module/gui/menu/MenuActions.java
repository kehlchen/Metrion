package dev.kehlchen.metrion.module.gui.menu;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.module.gui.ClickContext;
import org.bukkit.entity.Player;

/**
 * The two actions that change data. Both call the same services as the commands and report the outcome with the
 * same texts ({@code WeaponReports}); the menu only adds a sound and draws itself again.
 */
final class MenuActions {

    private MenuActions() {}

    static void select(MenuServices s, ClickContext ctx, Weapon weapon) {
        Player player = ctx.player();
        s.loadouts().select(player.getUniqueId(), weapon).whenComplete((result, error) -> {
            if (error != null) {
                s.reports().reportSelectFailure(player, player, error);
                ctx.feedbackDenied();
            } else if (s.reports().reportSelect(player, player, weapon, result)) {
                ctx.feedbackSuccess();
            } else {
                ctx.feedbackDenied();
            }
            ctx.refresh();
        });
    }

    static void unlock(MenuServices s, ClickContext ctx, Weapon weapon, AbilityKind kind) {
        Player player = ctx.player();
        s.loadouts().unlock(player.getUniqueId(), weapon, kind).whenComplete((result, error) -> {
            if (error != null) {
                s.reports().reportUnlockFailure(player, player, error);
                ctx.feedbackDenied();
            } else if (s.reports().reportUnlock(player, player, weapon, kind, result)) {
                ctx.feedbackSuccess();
            } else {
                ctx.feedbackDenied();
            }
            ctx.refresh();
        });
    }
}
