package dev.kehlchen.metrion.command;

import static dev.kehlchen.metrion.core.lang.MessageService.ph;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.LiteralCommandNode;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.cooldown.CooldownId;
import dev.kehlchen.metrion.core.cooldown.CooldownService;
import dev.kehlchen.metrion.core.lang.MessageService;
import dev.kehlchen.metrion.core.module.ModuleManager;
import dev.kehlchen.metrion.core.player.PlayerState;
import dev.kehlchen.metrion.core.player.PlayerStateManager;
import dev.kehlchen.metrion.core.strength.StrengthChange;
import dev.kehlchen.metrion.core.strength.StrengthReason;
import dev.kehlchen.metrion.core.strength.StrengthService;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Brigadier commands: {@code /metrion} (main command) and {@code /strengh} (shows Strength).
 * Every player-facing text comes from the language files.
 */
public final class MetrionCommands {

    private final MessageService messages;
    private final PlayerStateManager players;
    private final StrengthService strength;
    private final CooldownService cooldowns;
    private final ModuleManager modules;
    private final WeaponCommands weapons;
    private final Supplier<ReloadResult> reloader;
    private final dev.kehlchen.metrion.core.items.BottleRegistry bottles;
    private final dev.kehlchen.metrion.module.gui.GuiService gui;
    private final dev.kehlchen.metrion.module.gui.menu.GuiMenus menus;
    private final dev.kehlchen.metrion.core.combat.CombatTracker combat;
    private final dev.kehlchen.metrion.module.items.StrengthWithdrawHandler withdraw;

    public MetrionCommands(
            MessageService messages,
            PlayerStateManager players,
            StrengthService strength,
            CooldownService cooldowns,
            ModuleManager modules,
            WeaponCommands weapons,
            Supplier<ReloadResult> reloader,
            dev.kehlchen.metrion.core.items.BottleRegistry bottles,
            dev.kehlchen.metrion.module.gui.GuiService gui,
            dev.kehlchen.metrion.module.gui.menu.GuiMenus menus,
            dev.kehlchen.metrion.core.combat.CombatTracker combat,
            dev.kehlchen.metrion.module.items.StrengthWithdrawHandler withdraw) {
        this.combat = combat;
        this.withdraw = withdraw;
        this.bottles = bottles;
        this.gui = gui;
        this.menus = menus;
        this.messages = messages;
        this.players = players;
        this.strength = strength;
        this.cooldowns = cooldowns;
        this.modules = modules;
        this.weapons = weapons;
        this.reloader = reloader;
    }

    public void register(Commands registrar) {
        registrar.register(metrion(), "Metrion main command", List.of());
        registrar.register(strengh(), "Show Strength", List.of());
    }

    // ---------------------------------------------------------------- command trees

    private LiteralCommandNode<CommandSourceStack> metrion() {
        return Commands.literal("metrion")
                .requires(permission("metrion.use"))
                .executes(ctx -> help(sender(ctx)))
                .then(Commands.literal("help").executes(ctx -> help(sender(ctx))))
                .then(Commands.literal("status")
                        .executes(ctx -> status(sender(ctx), null))
                        .then(Commands.argument("target", ArgumentTypes.player())
                                .requires(permission("metrion.admin"))
                                .executes(ctx -> status(sender(ctx), target(ctx, "target")))))
                .then(Commands.literal("lang")
                        .executes(ctx -> languageShow(sender(ctx)))
                        .then(Commands.argument("code", StringArgumentType.word())
                                .suggests(languageSuggestions())
                                .executes(ctx -> languageSet(sender(ctx), StringArgumentType.getString(ctx, "code")))))
                .then(Commands.literal("reload").requires(permission("metrion.admin")).executes(ctx -> reload(sender(ctx))))
                .then(weapons.weaponTree())
                .then(weapons.ultimateTree())
                .then(Commands.literal("gui").executes(ctx -> openMenu(sender(ctx))))
                .then(withdrawTree())
                .then(moduleTree())
                .then(adminTree())
                .build();
    }

    private LiteralCommandNode<CommandSourceStack> strengh() {
        return Commands.literal("strengh")
                .requires(permission("metrion.use"))
                .executes(ctx -> showStrength(sender(ctx), null))
                .then(withdrawTree())
                .then(Commands.argument("target", ArgumentTypes.player())
                        .requires(permission("metrion.strength.other"))
                        .executes(ctx -> showStrength(sender(ctx), target(ctx, "target"))))
                .build();
    }

    /** {@code withdraw [amount]}: Strength into Strength Bottles, one level per bottle. Used by both commands. */
    private com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> withdrawTree() {
        return Commands.literal("withdraw")
                .requires(permission("metrion.withdraw"))
                .executes(ctx -> withdraw(sender(ctx), 1))
                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 64))
                        .executes(ctx -> withdraw(sender(ctx), IntegerArgumentType.getInteger(ctx, "amount"))));
    }

    private int withdraw(CommandSender sender, int amount) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "error.player-only");
            return Command.SINGLE_SUCCESS;
        }
        withdraw.withdraw(player, amount);
        return Command.SINGLE_SUCCESS;
    }

    private com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> moduleTree() {
        return Commands.literal("module")
                .requires(permission("metrion.admin.module"))
                .then(Commands.literal("list").executes(ctx -> moduleList(sender(ctx))))
                .then(Commands.literal("info")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .suggests(moduleSuggestions())
                                .executes(ctx -> moduleInfo(sender(ctx), StringArgumentType.getString(ctx, "id")))))
                .then(Commands.literal("enable")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .suggests(moduleSuggestions())
                                .executes(ctx -> moduleEnable(sender(ctx), StringArgumentType.getString(ctx, "id")))))
                .then(Commands.literal("disable")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .suggests(moduleSuggestions())
                                .executes(ctx -> moduleDisable(sender(ctx), StringArgumentType.getString(ctx, "id")))));
    }

    private com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> adminTree() {
        return Commands.literal("admin")
                .requires(permission("metrion.admin"))
                .then(Commands.literal("strength")
                        .requires(permission("metrion.admin.strength"))
                        .then(Commands.literal("get")
                                .then(Commands.argument("target", ArgumentTypes.player())
                                        .executes(ctx -> adminStrengthGet(sender(ctx), target(ctx, "target")))))
                        .then(Commands.literal("set")
                                .then(Commands.argument("target", ArgumentTypes.player())
                                        .then(Commands.argument("value", IntegerArgumentType.integer(0, 1000))
                                                .executes(ctx -> adminStrengthSet(
                                                        sender(ctx),
                                                        target(ctx, "target"),
                                                        IntegerArgumentType.getInteger(ctx, "value"),
                                                        false)))))
                        .then(Commands.literal("add")
                                .then(Commands.argument("target", ArgumentTypes.player())
                                        .then(Commands.argument("value", IntegerArgumentType.integer(-1000, 1000))
                                                .executes(ctx -> adminStrengthSet(
                                                        sender(ctx),
                                                        target(ctx, "target"),
                                                        IntegerArgumentType.getInteger(ctx, "value"),
                                                        true))))))
                .then(Commands.literal("gui")
                        .requires(permission("metrion.admin.gui"))
                        .then(Commands.literal("selftest").executes(ctx -> adminGuiSelfTest(sender(ctx)))))
                .then(Commands.literal("bottle")
                        .requires(permission("metrion.admin.items"))
                        .then(Commands.literal("give")
                                .then(Commands.argument("target", ArgumentTypes.player())
                                        .executes(ctx -> adminBottleGive(sender(ctx), target(ctx, "target"), 1))
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 64))
                                                .executes(ctx -> adminBottleGive(
                                                        sender(ctx),
                                                        target(ctx, "target"),
                                                        IntegerArgumentType.getInteger(ctx, "amount")))))));
    }

    /** Opens the weapon selection menu. */
    private int openMenu(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "error.player-only");
            return 0;
        }
        if (!gui.open(player, menus.main())) {
            messages.send(sender, "gui.unavailable");
            return 0;
        }
        return Command.SINGLE_SUCCESS;
    }

    /** Opens the diagnostic menu so an administrator can check the menu infrastructure on the server. */
    private int adminGuiSelfTest(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "error.player-only");
            return 0;
        }
        if (!gui.open(player, new dev.kehlchen.metrion.module.gui.SelfTestMenu(messages))) {
            messages.send(sender, "gui.unavailable");
            return 0;
        }
        return Command.SINGLE_SUCCESS;
    }

    /** Hands out real Strength Bottles through the item module. */
    private int adminBottleGive(CommandSender sender, Player target, int amount) {
        if (target == null) {
            messages.send(sender, "error.no-target");
            return 0;
        }
        // One batch: with duplication protection the bottles share a serial, so they stack and count as often as given.
        java.util.List<org.bukkit.inventory.ItemStack> batch = bottles.createBatch(amount);
        if (batch.isEmpty()) {
            messages.send(sender, "admin.bottle-unavailable");
            return 0;
        }
        for (org.bukkit.inventory.ItemStack stack : batch) {
            target.getInventory().addItem(stack).values()
                    .forEach(left -> target.getWorld().dropItemNaturally(target.getLocation(), left));
        }
        messages.send(sender, "admin.bottle-given", ph("player", target.getName()), ph("amount", amount));
        return Command.SINGLE_SUCCESS;
    }

    // ---------------------------------------------------------------- handlers

    private int help(CommandSender sender) {
        messages.send(sender, "help.header");
        messages.send(sender, "help.status");
        messages.send(sender, "help.strengh");
        messages.send(sender, "help.withdraw");
        messages.send(sender, "help.weapon");
        messages.send(sender, "help.ultimate");
        messages.send(sender, "help.menu");
        messages.send(sender, "help.lang");
        if (sender.hasPermission("metrion.admin.module")) messages.send(sender, "help.module");
        if (sender.hasPermission("metrion.admin.strength")) messages.send(sender, "help.admin");
        if (sender.hasPermission("metrion.admin.items")) messages.send(sender, "help.bottle");
        if (sender.hasPermission("metrion.admin.gui")) messages.send(sender, "help.gui");
        if (sender.hasPermission("metrion.admin")) messages.send(sender, "help.reload");
        return Command.SINGLE_SUCCESS;
    }

    private int showStrength(CommandSender sender, Player target) {
        Player subject = target != null ? target : (sender instanceof Player p ? p : null);
        if (subject == null) {
            messages.send(sender, target == null ? "error.player-only" : "error.no-target");
            return 0;
        }
        var value = strength.find(subject.getUniqueId());
        if (value.isEmpty()) {
            messages.send(sender, "error.not-loaded", ph("player", subject.getName()));
            return 0;
        }
        boolean self = subject.equals(sender);
        messages.send(
                sender,
                self ? "strength.self" : "strength.other",
                ph("player", subject.getName()),
                ph("value", value.get()),
                ph("max", strength.rules().max()));
        return Command.SINGLE_SUCCESS;
    }

    private int status(CommandSender sender, Player target) {
        Player subject = target != null ? target : (sender instanceof Player p ? p : null);
        if (subject == null) {
            messages.send(sender, "error.player-only");
            return 0;
        }
        PlayerState state = players.find(subject.getUniqueId()).orElse(null);
        if (state == null) {
            messages.send(sender, "error.not-loaded", ph("player", subject.getName()));
            return 0;
        }
        messages.send(sender, "status.header", ph("player", subject.getName()));
        // "Your Strength" is only right when the viewer looks at themselves.
        boolean self = sender instanceof Player viewer && viewer.getUniqueId().equals(subject.getUniqueId());
        if (self) {
            messages.send(sender, "strength.self", ph("value", state.strength()), ph("max", strength.rules().max()));
        } else {
            messages.send(
                    sender,
                    "strength.other",
                    ph("player", subject.getName()),
                    ph("value", state.strength()),
                    ph("max", strength.rules().max()));
        }
        Weapon selectedWeapon = state.loadout().selected();
        messages.send(
                sender,
                "status.weapon",
                net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.component(
                        "weapon",
                        messages.render(sender, selectedWeapon == null ? "weapon.none" : "weapon.name." + selectedWeapon.key())));
        List<CooldownId> active = cooldowns.activeIds(subject.getUniqueId());
        if (active.isEmpty()) {
            messages.send(sender, "status.cooldowns-none");
        } else {
            for (CooldownId id : active) {
                messages.send(
                        sender,
                        "status.cooldown-entry",
                        ph("id", id.value()),
                        ph("time", formatDuration(cooldowns.remainingMillis(subject.getUniqueId(), id))));
            }
        }
        sendCombatStatus(sender, subject);
        return Command.SINGLE_SUCCESS;
    }

    /** One line about the combat tag; nothing while the combat module is off. */
    private void sendCombatStatus(CommandSender sender, Player subject) {
        if (!combat.enabled()) {
            return;
        }
        java.util.UUID id = subject.getUniqueId();
        if (!combat.isInCombat(id)) {
            messages.send(sender, "status.combat-none");
            return;
        }
        String opponents = combat.opponents(id).stream().map(this::nameOf).collect(java.util.stream.Collectors.joining(", "));
        String last = combat.lastOpponent(id).map(this::nameOf).orElse("-");
        messages.send(
                sender,
                "status.combat-active",
                ph("time", formatDuration(combat.remainingMillis(id))),
                ph("opponents", opponents),
                ph("last", last));
    }

    private String nameOf(java.util.UUID id) {
        String name = org.bukkit.Bukkit.getOfflinePlayer(id).getName();
        return name != null ? name : id.toString();
    }

    private int languageShow(CommandSender sender) {
        messages.send(
                sender,
                "lang.current",
                ph("language", messages.languageOf(sender)),
                ph("available", String.join(", ", messages.availableLanguages())));
        return Command.SINGLE_SUCCESS;
    }

    private int languageSet(CommandSender sender, String code) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "error.player-only");
            return 0;
        }
        PlayerState state = players.find(player.getUniqueId()).orElse(null);
        if (state == null) {
            messages.send(sender, "error.not-loaded", ph("player", player.getName()));
            return 0;
        }
        String wanted = code.toLowerCase();
        if (wanted.equals("auto")) {
            state.setLanguage(null);
            players.persist(state);
            messages.send(sender, "lang.auto");
            return Command.SINGLE_SUCCESS;
        }
        if (!messages.availableLanguages().contains(wanted)) {
            messages.send(
                    sender,
                    "lang.unknown",
                    ph("language", code),
                    ph("available", String.join(", ", messages.availableLanguages())));
            return 0;
        }
        state.setLanguage(wanted);
        players.persist(state);
        messages.send(sender, "lang.changed", ph("language", wanted));
        return Command.SINGLE_SUCCESS;
    }

    private int reload(CommandSender sender) {
        ReloadResult result = reloader.get();
        if (!result.ok()) {
            messages.send(sender, "reload.failed", ph("error", result.error()));
            return 0;
        }
        messages.send(sender, "reload.done");
        if (!result.restartRequired().isEmpty()) {
            messages.send(sender, "reload.restart-required", ph("settings", String.join(", ", result.restartRequired())));
        }
        return Command.SINGLE_SUCCESS;
    }

    private int moduleList(CommandSender sender) {
        List<ModuleManager.ModuleInfo> infos = modules.list();
        messages.send(sender, "module.list-header");
        if (infos.isEmpty()) {
            messages.send(sender, "module.list-empty");
            return Command.SINGLE_SUCCESS;
        }
        for (ModuleManager.ModuleInfo info : infos) {
            messages.send(sender, "module.list-entry", ph("id", info.id()), statusTag(sender, info.status()));
        }
        return Command.SINGLE_SUCCESS;
    }

    private int moduleInfo(CommandSender sender, String id) {
        var info = modules.info(id);
        if (info.isEmpty()) {
            messages.send(sender, "module.err.unknown", ph("id", id));
            return 0;
        }
        ModuleManager.ModuleInfo m = info.get();
        String deps = m.dependencies().isEmpty()
                ? plain(sender, "module.none")
                : m.dependencies().stream().sorted().collect(Collectors.joining(", "));
        messages.send(sender, "module.info", ph("id", m.id()), statusTag(sender, m.status()), ph("dependencies", deps));
        if (!m.failure().isEmpty()) {
            messages.send(sender, "module.info-failure", ph("failure", m.failure()));
        }
        return Command.SINGLE_SUCCESS;
    }

    private int moduleEnable(CommandSender sender, String id) {
        ModuleManager.Result result = modules.enable(id);
        return moduleResult(sender, id, result, "module.enabled");
    }

    private int moduleDisable(CommandSender sender, String id) {
        ModuleManager.Result result = modules.disable(id);
        return moduleResult(sender, id, result, "module.disabled");
    }

    private int moduleResult(CommandSender sender, String id, ModuleManager.Result result, String successKey) {
        if (result.success()) {
            messages.send(sender, successKey, ph("id", id));
            return Command.SINGLE_SUCCESS;
        }
        String joined = String.join(", ", result.related());
        switch (result.code()) {
            case UNKNOWN_MODULE -> messages.send(sender, "module.err.unknown", ph("id", id));
            case ALREADY_IN_STATE -> messages.send(sender, "module.err.already", ph("id", id));
            case MISSING_DEPENDENCIES -> messages.send(sender, "module.err.missing-deps", ph("id", id), ph("modules", joined));
            case HAS_ACTIVE_DEPENDENTS -> messages.send(sender, "module.err.has-dependents", ph("id", id), ph("modules", joined));
            default -> messages.send(sender, "module.err.failed", ph("id", id), ph("detail", result.detail()));
        }
        return 0;
    }

    private int adminStrengthGet(CommandSender sender, Player target) {
        if (target == null) {
            messages.send(sender, "error.no-target");
            return 0;
        }
        var value = strength.find(target.getUniqueId());
        if (value.isEmpty()) {
            messages.send(sender, "error.not-loaded", ph("player", target.getName()));
            return 0;
        }
        messages.send(sender, "admin.strength-get", ph("player", target.getName()), ph("value", value.get()));
        return Command.SINGLE_SUCCESS;
    }

    private int adminStrengthSet(CommandSender sender, Player target, int value, boolean relative) {
        if (target == null) {
            messages.send(sender, "error.no-target");
            return 0;
        }
        if (strength.find(target.getUniqueId()).isEmpty()) {
            messages.send(sender, "error.not-loaded", ph("player", target.getName()));
            return 0;
        }
        StrengthChange change = relative
                ? strength.add(target.getUniqueId(), value, StrengthReason.ADMIN)
                : strength.set(target.getUniqueId(), value, StrengthReason.ADMIN);
        if (change.changed()) {
            messages.send(
                    sender,
                    "admin.strength-changed",
                    ph("player", target.getName()),
                    ph("old", change.oldValue()),
                    ph("new", change.newValue()));
        } else {
            messages.send(sender, "admin.strength-unchanged", ph("player", target.getName()), ph("value", change.newValue()));
        }
        return Command.SINGLE_SUCCESS;
    }

    // ---------------------------------------------------------------- helpers

    private static Predicate<CommandSourceStack> permission(String node) {
        return source -> source.getSender().hasPermission(node);
    }

    private static CommandSender sender(CommandContext<CommandSourceStack> ctx) {
        return ctx.getSource().getSender();
    }

    private static Player target(CommandContext<CommandSourceStack> ctx, String argument) throws CommandSyntaxException {
        List<Player> found = ctx.getArgument(argument, PlayerSelectorArgumentResolver.class).resolve(ctx.getSource());
        return found.isEmpty() ? null : found.get(0);
    }

    private SuggestionProvider<CommandSourceStack> moduleSuggestions() {
        return (ctx, builder) -> {
            modules.ids().stream()
                    .filter(id -> id.startsWith(builder.getRemainingLowerCase()))
                    .forEach(builder::suggest);
            return builder.buildFuture();
        };
    }

    private SuggestionProvider<CommandSourceStack> languageSuggestions() {
        return (ctx, builder) -> {
            builder.suggest("auto");
            messages.availableLanguages().stream()
                    .filter(code -> code.startsWith(builder.getRemainingLowerCase()))
                    .forEach(builder::suggest);
            return builder.buildFuture();
        };
    }

    /** Translated status word as a plain-text placeholder (the language file may add colour tags). */
    private net.kyori.adventure.text.minimessage.tag.resolver.TagResolver statusTag(
            CommandSender sender, ModuleManager.Status status) {
        String key = "module.status." + status.name().toLowerCase();
        return net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.component(
                "status", messages.render(sender, key));
    }

    private String plain(CommandSender sender, String key) {
        return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(messages.render(sender, key));
    }

    static String formatDuration(long millis) {
        return dev.kehlchen.metrion.core.lang.Durations.format(millis);
    }
}
