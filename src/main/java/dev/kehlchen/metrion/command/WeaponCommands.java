package dev.kehlchen.metrion.command;

import static dev.kehlchen.metrion.core.lang.MessageService.ph;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.ActivationFailure;
import dev.kehlchen.metrion.api.ActivationResult;
import dev.kehlchen.metrion.api.ActivationSource;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.ability.UltimateService;
import dev.kehlchen.metrion.core.lang.MessageService;
import dev.kehlchen.metrion.core.unlock.AbilityRef;
import dev.kehlchen.metrion.core.unlock.Loadout;
import dev.kehlchen.metrion.core.unlock.LoadoutService;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Arrays;
import java.util.Optional;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * {@code /metrion weapon ...} and {@code /metrion ultimate}. These are thin entry points: all rules live in the
 * {@link LoadoutService} and {@link UltimateService}, which the future GUI and the client mod use as well.
 */
public final class WeaponCommands {

    private final MessageService messages;
    private final LoadoutService loadouts;
    private final UltimateService ultimates;
    private final WeaponReports reports;

    public WeaponCommands(MessageService messages, LoadoutService loadouts, UltimateService ultimates, Logger logger) {
        this.reports = new WeaponReports(messages, logger);
        this.messages = messages;
        this.loadouts = loadouts;
        this.ultimates = ultimates;
    }

    public LiteralArgumentBuilder<CommandSourceStack> weaponTree() {
        return Commands.literal("weapon")
                .executes(ctx -> list(sender(ctx)))
                .then(Commands.literal("list").executes(ctx -> list(sender(ctx))))
                .then(Commands.literal("select")
                        .then(Commands.argument("weapon", StringArgumentType.word())
                                .suggests(weaponSuggestions())
                                .executes(ctx -> select(sender(ctx), StringArgumentType.getString(ctx, "weapon")))))
                .then(Commands.literal("unlock")
                        .then(Commands.argument("weapon", StringArgumentType.word())
                                .suggests(weaponSuggestions())
                                .then(Commands.argument("ability", StringArgumentType.word())
                                        .suggests(kindSuggestions())
                                        .executes(ctx -> unlock(
                                                sender(ctx),
                                                StringArgumentType.getString(ctx, "weapon"),
                                                StringArgumentType.getString(ctx, "ability"))))));
    }

    public LiteralArgumentBuilder<CommandSourceStack> ultimateTree() {
        return Commands.literal("ultimate").executes(ctx -> ultimate(sender(ctx)));
    }

    // ---------------------------------------------------------------- handlers

    private int list(CommandSender sender) {
        Player player = playerOrError(sender);
        if (player == null) return 0;
        Optional<Loadout> loadout = loadouts.loadout(player.getUniqueId());
        if (loadout.isEmpty()) {
            messages.send(sender, "error.not-loaded", ph("player", player.getName()));
            return 0;
        }
        Weapon selected = loadout.get().selected();
        messages.send(
                sender,
                "weapon.list-header",
                Placeholder.component("selected", selected == null ? messages.render(sender, "weapon.none") : weaponName(sender, selected)));
        for (Weapon weapon : Weapon.values()) {
            messages.send(
                    sender,
                    weapon == selected ? "weapon.list-entry-selected" : "weapon.list-entry",
                    Placeholder.component("weapon", weaponName(sender, weapon)),
                    abilityState(sender, "passive", loadout.get().isUnlocked(new AbilityRef(weapon, AbilityKind.PASSIVE))),
                    abilityState(sender, "ultimate", loadout.get().isUnlocked(new AbilityRef(weapon, AbilityKind.ULTIMATE))));
        }
        return Command.SINGLE_SUCCESS;
    }

    private int select(CommandSender sender, String weaponKey) {
        Player player = playerOrError(sender);
        if (player == null) return 0;
        Optional<Weapon> weapon = Weapon.fromKey(weaponKey);
        if (weapon.isEmpty()) {
            messages.send(sender, "weapon.unknown", ph("weapon", weaponKey), ph("available", weaponKeys()));
            return 0;
        }
        loadouts.select(player.getUniqueId(), weapon.get()).whenComplete((result, error) -> {
            if (error != null) {
                reports.reportSelectFailure(sender, player, error);
                return;
            }
            reports.reportSelect(sender, player, weapon.get(), result);
        });
        return Command.SINGLE_SUCCESS;
    }

    private int unlock(CommandSender sender, String weaponKey, String abilityKey) {
        Player player = playerOrError(sender);
        if (player == null) return 0;
        Optional<Weapon> weapon = Weapon.fromKey(weaponKey);
        if (weapon.isEmpty()) {
            messages.send(sender, "weapon.unknown", ph("weapon", weaponKey), ph("available", weaponKeys()));
            return 0;
        }
        Optional<AbilityKind> kind = AbilityKind.fromKey(abilityKey);
        if (kind.isEmpty()) {
            messages.send(sender, "weapon.unknown-ability", ph("ability", abilityKey));
            return 0;
        }
        loadouts.unlock(player.getUniqueId(), weapon.get(), kind.get()).whenComplete((result, error) -> {
            if (error != null) {
                reports.reportUnlockFailure(sender, player, error);
                return;
            }
            reports.reportUnlock(sender, player, weapon.get(), kind.get(), result);
        });
        return Command.SINGLE_SUCCESS;
    }

    private int ultimate(CommandSender sender) {
        Player player = playerOrError(sender);
        if (player == null) return 0;
        ActivationResult result = ultimates.activate(player.getUniqueId(), ActivationSource.COMMAND);
        if (result.success()) {
            messages.send(sender, "ultimate.activated", Placeholder.component("weapon", weaponName(sender, result.weapon().get())));
            return Command.SINGLE_SUCCESS;
        }
        ActivationFailure failure = result.failure().get();
        switch (failure) {
            case MODULE_DISABLED -> messages.send(sender, "error.module-disabled");
            case PLAYER_NOT_LOADED -> messages.send(sender, "error.not-loaded", ph("player", player.getName()));
            case NO_WEAPON_SELECTED -> messages.send(sender, "ultimate.err.no-weapon");
            case ABILITY_UNAVAILABLE -> messages.send(sender, "ultimate.err.unavailable");
            case NOT_UNLOCKED -> messages.send(sender, "ultimate.err.not-unlocked");
            case STRENGTH_TOO_LOW -> messages.send(
                    sender,
                    "ultimate.err.strength",
                    ph("required", loadouts.settings().map(s -> s.requiredStrength(AbilityKind.ULTIMATE)).orElse(0)));
            case ALREADY_ACTIVE -> messages.send(sender, "ultimate.err.already-active");
            case ON_COOLDOWN -> messages.send(sender, "ultimate.err.cooldown", ph("time", MetrionCommands.formatDuration(result.remainingMillis())));
            case CONDITION_NOT_MET -> messages.send(sender, "ultimate.err.condition");
            case CANCELLED -> messages.send(sender, "ultimate.err.cancelled");
            case ERROR -> messages.send(sender, "ultimate.err.error");
        }
        return 0;
    }

    // ---------------------------------------------------------------- helpers

    private Player playerOrError(CommandSender sender) {
        if (sender instanceof Player player) return player;
        messages.send(sender, "error.player-only");
        return null;
    }

    private Component weaponName(CommandSender sender, Weapon weapon) {
        return messages.render(sender, "weapon.name." + weapon.key());
    }

    private TagResolver abilityState(CommandSender sender, String placeholder, boolean unlocked) {
        return Placeholder.component(placeholder, messages.render(sender, unlocked ? "weapon.state.unlocked" : "weapon.state.locked"));
    }

    private static String weaponKeys() {
        return Arrays.stream(Weapon.values()).map(Weapon::key).collect(Collectors.joining(", "));
    }

    private static CommandSender sender(CommandContext<CommandSourceStack> ctx) {
        return ctx.getSource().getSender();
    }

    private static SuggestionProvider<CommandSourceStack> weaponSuggestions() {
        return (ctx, builder) -> {
            Arrays.stream(Weapon.values())
                    .map(Weapon::key)
                    .filter(key -> key.startsWith(builder.getRemainingLowerCase()))
                    .forEach(builder::suggest);
            return builder.buildFuture();
        };
    }

    private static SuggestionProvider<CommandSourceStack> kindSuggestions() {
        return (ctx, builder) -> {
            Arrays.stream(AbilityKind.values())
                    .map(AbilityKind::key)
                    .filter(key -> key.startsWith(builder.getRemainingLowerCase()))
                    .forEach(builder::suggest);
            return builder.buildFuture();
        };
    }
}
