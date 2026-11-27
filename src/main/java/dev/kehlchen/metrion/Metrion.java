package dev.kehlchen.metrion;

import dev.kehlchen.metrion.api.AbilityEndReason;
import dev.kehlchen.metrion.api.MetrionApi;
import dev.kehlchen.metrion.api.StrengthChangeReason;
import dev.kehlchen.metrion.api.event.MetrionStrengthChangeEvent;
import dev.kehlchen.metrion.command.WeaponCommands;
import dev.kehlchen.metrion.command.WeaponReports;
import dev.kehlchen.metrion.core.ability.AbilityEvents;
import dev.kehlchen.metrion.core.ability.AbilityService;
import dev.kehlchen.metrion.core.ability.UltimateRegistry;
import dev.kehlchen.metrion.core.ability.UltimateService;
import dev.kehlchen.metrion.core.api.MetrionApiImpl;
import dev.kehlchen.metrion.core.combat.CombatTracker;
import dev.kehlchen.metrion.core.combat.TeleportPass;
import dev.kehlchen.metrion.core.player.PlayerState;
import dev.kehlchen.metrion.core.storage.DbLoadoutStore;
import dev.kehlchen.metrion.core.storage.LoadoutRepository;
import dev.kehlchen.metrion.core.unlock.LoadoutService;
import dev.kehlchen.metrion.module.ability.AbilityModule;
import dev.kehlchen.metrion.module.ability.BukkitAbilityEvents;
import dev.kehlchen.metrion.module.bridge.ModBridgeModule;
import dev.kehlchen.metrion.module.combat.CombatModule;
import dev.kehlchen.metrion.module.unlock.InventoryMaterialHandler;
import dev.kehlchen.metrion.module.unlock.UnlockModule;
import java.util.concurrent.Executor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.IllegalPluginAccessException;
import org.bukkit.plugin.ServicePriority;
import dev.kehlchen.metrion.command.MetrionCommands;
import dev.kehlchen.metrion.command.ReloadResult;
import dev.kehlchen.metrion.core.audit.PluginLog;
import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.config.CoreSettings;
import dev.kehlchen.metrion.core.config.ValueSource;
import dev.kehlchen.metrion.core.cooldown.CooldownService;
import dev.kehlchen.metrion.core.items.BottleRegistry;
import dev.kehlchen.metrion.core.lang.MessageService;
import dev.kehlchen.metrion.core.module.BukkitModuleContext;
import dev.kehlchen.metrion.core.module.ModuleManager;
import dev.kehlchen.metrion.core.player.PlayerStateManager;
import dev.kehlchen.metrion.core.storage.CooldownRepository;
import dev.kehlchen.metrion.core.storage.Database;
import dev.kehlchen.metrion.core.storage.DbModuleStateStore;
import dev.kehlchen.metrion.core.storage.ModuleStateRepository;
import dev.kehlchen.metrion.core.storage.PlayerRepository;
import dev.kehlchen.metrion.core.strength.StrengthRules;
import dev.kehlchen.metrion.core.strength.StrengthService;
import dev.kehlchen.metrion.core.time.TimeSource;
import dev.kehlchen.metrion.listener.PlayerConnectionListener;
import dev.kehlchen.metrion.module.damage.StrengthDamageModule;
import dev.kehlchen.metrion.module.item.TempItemListener;
import dev.kehlchen.metrion.module.item.TempItemManager;
import dev.kehlchen.metrion.core.progress.ProgressService;
import dev.kehlchen.metrion.core.storage.ProgressRepository;
import dev.kehlchen.metrion.core.items.BottleLedger;
import dev.kehlchen.metrion.core.storage.BottleLedgerRepository;
import dev.kehlchen.metrion.module.damage.DamagePhases;
import dev.kehlchen.metrion.module.gui.GuiModule;
import dev.kehlchen.metrion.module.gui.GuiService;
import dev.kehlchen.metrion.module.gui.MenuItems;
import dev.kehlchen.metrion.module.gui.menu.GuiMenus;
import dev.kehlchen.metrion.module.gui.menu.MenuServices;
import dev.kehlchen.metrion.module.gui.menu.WeaponIcons;
import dev.kehlchen.metrion.module.items.ItemsModule;
import dev.kehlchen.metrion.module.pack.ResourcePackModule;
import dev.kehlchen.metrion.module.items.StrengthWithdrawHandler;
import dev.kehlchen.metrion.module.weapon.ProjectileTags;
import dev.kehlchen.metrion.module.weapon.WeaponContext;
import dev.kehlchen.metrion.module.weapon.armor.ArmorModule;
import dev.kehlchen.metrion.module.weapon.axe.AxeModule;
import dev.kehlchen.metrion.module.weapon.bow.BowModule;
import dev.kehlchen.metrion.module.weapon.crossbow.CrossbowModule;
import dev.kehlchen.metrion.module.weapon.mace.MaceModule;
import dev.kehlchen.metrion.module.weapon.shield.ShieldModule;
import dev.kehlchen.metrion.module.weapon.spear.SpearModule;
import dev.kehlchen.metrion.module.weapon.sword.SwordModule;
import dev.kehlchen.metrion.module.weapon.trident.TridentModule;
import dev.kehlchen.metrion.module.progression.StrengthProgressionModule;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Clock;
import java.util.List;
import java.util.logging.Level;
import org.bukkit.plugin.java.JavaPlugin;

/** Entry point. Only wires the core services together; all behaviour lives in the services and modules. */
public final class Metrion extends JavaPlugin {

    private static final long HOUSEKEEPING_PERIOD_TICKS = 600L; // 30 seconds
    private static final long ORPHAN_GRACE_MILLIS = 30_000L;

    private CoreSettings settings;
    private PluginLog pluginLog;
    private Database database;
    private PlayerStateManager players;
    private StrengthService strength;
    private CooldownService cooldowns;
    private ModuleManager modules;
    private final BottleRegistry bottles = new BottleRegistry();
    private MessageService messages;
    private AbilityService abilities;
    private TempItemManager tempItems;
    private ProgressService progress;
    private final DamagePhases damagePhases = new DamagePhases();
    private GuiService gui;
    private GuiMenus guiMenus;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        try {
            settings = CoreSettings.from(getConfig()::get);
        } catch (ConfigException e) {
            e.errors().forEach(problem -> getLogger().severe("config.yml: " + problem));
            getLogger().severe("Metrion is disabled until config.yml is fixed.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        pluginLog = new PluginLog(
                getDataFolder().toPath().resolve("logs"),
                settings.pluginLogEnabled(),
                settings.pluginLogKeepArchives(),
                Clock.systemDefaultZone());
        try {
            pluginLog.open();
        } catch (IOException e) {
            getLogger().log(Level.WARNING, "The plugin log could not be opened; continuing without it", e);
        }

        Path dataFolder = getDataFolder().toPath().toAbsolutePath().normalize();
        Path databaseFile = dataFolder.resolve(settings.storageFile()).normalize();
        if (!databaseFile.startsWith(dataFolder)) {
            fail("storage.file points outside the plugin folder", null);
            return;
        }
        try {
            database = Database.open(databaseFile, dataFolder.resolve("backups"), settings.backupBeforeMigration(), getLogger());
        } catch (SQLException e) {
            fail("The database could not be opened: " + e.getMessage(), e);
            return;
        }

        TimeSource clock = TimeSource.SYSTEM;
        StrengthRules rules = new StrengthRules(settings.strengthMin(), settings.strengthStart(), settings.strengthMax());
        CooldownRepository cooldownRepository = new CooldownRepository();

        players = new PlayerStateManager(database, new PlayerRepository(), cooldownRepository, new LoadoutRepository(), rules, clock, getLogger());
        progress = new ProgressService(database, new ProgressRepository());
        strength = new StrengthService(players, rules, getLogger());
        cooldowns = new CooldownService(players, cooldownRepository, database, clock);

        messages = new MessageService(this, players, settings);
        messages.load(settings);

        // Sections are handed to the settings parsers as maps, so recipes can be read like any other value.
        ValueSource config = path -> {
            Object value = getConfig().get(path);
            return value instanceof ConfigurationSection section ? section.getValues(false) : value;
        };
        Executor mainThread = task -> {
            if (getServer().isPrimaryThread()) {
                task.run();
                return;
            }
            try {
                getServer().getScheduler().runTask(this, task);
            } catch (IllegalPluginAccessException e) {
                getLogger().warning("A task was dropped because the plugin is shutting down");
            }
        };

        // Core safety net for temporarily changed items: always on, not a switchable module.
        tempItems = new TempItemManager(this, getLogger());
        getServer().getPluginManager().registerEvents(new TempItemListener(tempItems), this);

        // The tracker always exists; the combat module switches it on and off. While it is off nobody is in combat.
        CombatTracker combat = new CombatTracker(clock);
        TeleportPass teleportPass = new TeleportPass();

        InventoryMaterialHandler materialHandler = new InventoryMaterialHandler(getServer());
        LoadoutService loadouts = new LoadoutService(
                uuid -> players.find(uuid).map(PlayerState::loadout),
                new DbLoadoutStore(database, new LoadoutRepository()),
                materialHandler,
                cooldowns::resetForWeaponSwitch,
                combat,
                clock,
                mainThread,
                getLogger());

        AbilityEvents abilityEvents = new BukkitAbilityEvents(getServer().getPluginManager());
        abilities = new AbilityService(cooldowns::start, clock, abilityEvents, getLogger());
        UltimateRegistry ultimateRegistry = new UltimateRegistry();
        UltimateService ultimates = new UltimateService(
                loadouts, strength, abilities, ultimateRegistry, cooldowns::remainingMillis, abilityEvents, getLogger());

        strength.addListener(change -> getServer().getPluginManager().callEvent(new MetrionStrengthChangeEvent(
                change.player(), change.oldValue(), change.newValue(), StrengthChangeReason.valueOf(change.reason().name()))));

        modules = new ModuleManager(
                module -> new BukkitModuleContext(this),
                new DbModuleStateStore(database, new ModuleStateRepository(), clock),
                getLogger());
        // Config is read through the plugin each time, so a module that is enabled again sees reloaded values.
        modules.register(new StrengthDamageModule(strength, config, damagePhases));
        modules.register(new StrengthProgressionModule(config, strength, bottles, messages));
        modules.register(new UnlockModule(loadouts, materialHandler, config, rules.max(), getServer().getPluginManager()));
        modules.register(new AbilityModule(abilities, loadouts, strength, config));
        modules.register(new ModBridgeModule(this, ultimates, config, clock));
        modules.register(new MaceModule(
                this, config, cooldowns, abilities, ultimateRegistry, loadouts, strength, tempItems, messages));
        WeaponContext weapons = new WeaponContext(
                this, config, clock, cooldowns, abilities, ultimateRegistry, loadouts, strength, progress, tempItems,
                damagePhases, messages, teleportPass);
        ProjectileTags projectileTags = new ProjectileTags(this);
        modules.register(new ShieldModule(weapons));
        modules.register(new SwordModule(weapons));
        modules.register(new AxeModule(weapons));
        modules.register(new CrossbowModule(weapons, projectileTags));
        modules.register(new BowModule(weapons, projectileTags));
        modules.register(new TridentModule(weapons));
        modules.register(new SpearModule(weapons));
        modules.register(new ArmorModule(weapons));
        modules.register(new ItemsModule(
                this, config, strength, new BottleLedger(database, new BottleLedgerRepository(), clock), bottles, messages));
        MenuItems menuItems = new MenuItems(this);
        gui = new GuiService(this, menuItems, clock, getLogger());
        guiMenus = new GuiMenus(new MenuServices(
                messages,
                loadouts,
                strength,
                cooldowns,
                ultimateRegistry,
                clock,
                combat,
                new WeaponReports(messages, getLogger()),
                new WeaponIcons()));
        modules.register(new GuiModule(this, gui, guiMenus, menuItems, config, getLogger()));
        modules.register(new CombatModule(getServer(), config, combat, teleportPass, messages));
        modules.register(new ResourcePackModule(this, config));
        try {
            modules.start();
        } catch (RuntimeException e) {
            fail("The module graph is invalid: " + e.getMessage(), e);
            return;
        }

        getServer().getPluginManager().registerEvents(new PlayerConnectionListener(players, progress, messages, getLogger(), pluginLog), this);

        MetrionApi api = new MetrionApiImpl(strength, loadouts, cooldowns, abilities, ultimates, modules::isEnabled, combat);
        getServer().getServicesManager().register(MetrionApi.class, api, this, ServicePriority.Normal);

        WeaponCommands weaponCommands = new WeaponCommands(messages, loadouts, ultimates, getLogger());
        StrengthWithdrawHandler withdraw = new StrengthWithdrawHandler(strength, bottles, messages);
        MetrionCommands commands =
                new MetrionCommands(
                        messages, players, strength, cooldowns, modules, weaponCommands, this::reloadSettings, bottles, gui, guiMenus, combat, withdraw);
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> commands.register(event.registrar()));

        getServer().getScheduler().runTaskTimer(this, () -> {
            players.sweepOrphans(uuid -> getServer().getPlayer(uuid) != null, ORPHAN_GRACE_MILLIS);
            cooldowns.purgeExpired();
        }, HOUSEKEEPING_PERIOD_TICKS, HOUSEKEEPING_PERIOD_TICKS);

        pluginLog.info("core", "Metrion " + getPluginMeta().getVersion() + " enabled");
        getLogger().info("Metrion enabled.");
    }

    @Override
    public void onDisable() {
        // Running Ultimates end with SHUTDOWN first, so the module shutdown below does not report them as module-off.
        if (abilities != null) {
            abilities.endAll(AbilityEndReason.SHUTDOWN);
        }
        getServer().getServicesManager().unregisterAll(this);
        if (modules != null) {
            modules.shutdown();
        }
        // Safety net: nothing may stay marked in a saved inventory, even if an ability could not clean up itself.
        if (tempItems != null) {
            getServer().getOnlinePlayers().forEach(tempItems::revertAll);
        }
        if (players != null) {
            players.saveAllBlocking();
        }
        if (database != null) {
            database.close();
        }
        if (pluginLog != null) {
            pluginLog.info("core", "Metrion disabled");
            pluginLog.close();
        }
    }

    /** Language files and language.* are applied live; everything else needs a restart and is reported. */
    private ReloadResult reloadSettings() {
        try {
            reloadConfig();
            CoreSettings fresh = CoreSettings.from(getConfig()::get);
            List<String> restart = settings.restartRequiredDifferences(fresh);
            messages.load(fresh);
            pluginLog.info("core", "Configuration reloaded");
            return ReloadResult.success(restart);
        } catch (ConfigException e) {
            return ReloadResult.failure(String.join("; ", e.errors()));
        }
    }

    private void fail(String message, Throwable cause) {
        if (cause != null) {
            getLogger().log(Level.SEVERE, message, cause);
        } else {
            getLogger().severe(message);
        }
        if (pluginLog != null) {
            pluginLog.error("core", message);
        }
        getServer().getPluginManager().disablePlugin(this);
    }
}
