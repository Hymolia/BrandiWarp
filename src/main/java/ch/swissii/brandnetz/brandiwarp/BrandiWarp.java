package ch.swissii.brandnetz.brandiwarp;

import ch.swissii.brandnetz.brandicore.external.boot.BootLog;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import ch.swissii.brandnetz.brandicore.external.ready.BrandiCoreReadyApi;
import ch.swissii.brandnetz.brandicore.external.settings.PluginSettings;
import ch.swissii.brandnetz.brandicore.external.settings.PluginSettingsApi;
import ch.swissii.brandnetz.brandicore.external.settings.schema.PluginSettingsSchemaApi;
import ch.swissii.brandnetz.brandiwarp.commandmanager.commands.BaseCommand;
import ch.swissii.brandnetz.brandiwarp.commandmanager.commands.BeantragenCommand;
import ch.swissii.brandnetz.brandiwarp.commandmanager.commands.CommandHandler;
import ch.swissii.brandnetz.brandiwarp.commandmanager.commands.CreateCommand;
import ch.swissii.brandnetz.brandiwarp.commandmanager.commands.HelpCommand;
import ch.swissii.brandnetz.brandiwarp.commandmanager.commands.ListCommand;
import ch.swissii.brandnetz.brandiwarp.commandmanager.commands.ModifyCommand;
import ch.swissii.brandnetz.brandiwarp.commandmanager.commands.RemoveCommand;
import ch.swissii.brandnetz.brandiwarp.commandmanager.commands.WarpCommand;
import ch.swissii.brandnetz.brandiwarp.data.Layer;
import ch.swissii.brandnetz.brandiwarp.display.WarpDisplayService;
import ch.swissii.brandnetz.brandiwarp.mysql.DatabaseConnection;
import ch.swissii.brandnetz.brandiwarp.mysql.MySQL;
import ch.swissii.brandnetz.brandiwarp.sync.WarpSyncService;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.permission.Permission;

public final class BrandiWarp extends JavaPlugin {

    public String PREFFIX = ChatColor.GOLD + "[BrandiWarp] " + ChatColor.GRAY;
    public String PREFFIX_ERROR = ChatColor.GOLD + "[BrandiWarp] " + ChatColor.RED;
    public String PREFFIX_SUCCESS = ChatColor.GOLD + "[BrandiWarp] " + ChatColor.GREEN;
    public String PREFFIX_ESSENTIALS = ChatColor.GOLD + "[BrandiWarp] " + ChatColor.GRAY;
    public String PREFFIX_DEBUG = ChatColor.GOLD + "[BrandiWarp] DEBUG:> " + ChatColor.GRAY;

    public Layer warplayer;

    public Economy econ = null;
    public Permission perms = null;
    private static BrandiWarp static_plugin;

    private PluginSettings settings;
    private MySQL mySQL;
    public DatabaseConnection db;
    private WarpDisplayService displayService;
    private WarpSyncService syncService;
    private final List<BaseCommand> commands = new ArrayList<>();

    @Override
    public void onEnable() {
        static_plugin = this;
        // >>> READY-GATE: Boot erst, wenn BrandiCore (inkl. DB) bereit ist
        startAfterBrandiCoreReady();
    }

    private void startAfterBrandiCoreReady() {
        BrandiCoreReadyApi readyApi = Bukkit.getServicesManager().load(BrandiCoreReadyApi.class);

        if (readyApi == null) {
            Bukkit.getConsoleSender().sendMessage(this.PREFFIX_ERROR
                    + "BrandiCoreReadyApi nicht gefunden. Starte Boot ohne READY-Gate (Support).");
            Bukkit.getScheduler().runTask(this, this::startWarpFeatures);
            return;
        }

        // dbReady: Warps brauchen BrandiSql/MySQL beim Boot
        readyApi.dbReady()
                .orTimeout(180, TimeUnit.SECONDS)
                .thenRun(() -> Bukkit.getScheduler().runTask(this, this::startWarpFeatures))
                .exceptionally(ex -> {
                    Bukkit.getScheduler().runTask(this, () -> {
                        Bukkit.getConsoleSender().sendMessage(this.PREFFIX_ERROR
                                + "BrandiCore DB nicht rechtzeitig bereit (Timeout). Starte BrandiWarp trotzdem (Support).");
                        startWarpFeatures();
                    });
                    return null;
                });
    }

    private void startWarpFeatures() {
        if (!isEnabled()) return;

        declareSettingsSchema();
        PluginSettingsApi settingsApi = Bukkit.getServicesManager().load(PluginSettingsApi.class);
        this.settings = settingsApi == null ? null : settingsApi.forPlugin(this);

        BootLog boot = BootLog.begin(this);
        boot.root("Dienste werden alle geladen und in den Cache gesetzt...");

        boot.open("Datenbank wird geladen...");
        (this.mySQL = new MySQL(this)).openConnection();
        boolean dbOk = this.mySQL.checkConnection();
        if (dbOk) boot.ok("MySQL-Verbindung hergestellt"); else boot.fail("MySQL-Verbindung fehlgeschlagen");
        this.db = new DatabaseConnection(this);
        if (dbOk) boot.close("Datenbank wurde geladen"); else boot.closeFail("Datenbank nicht verfügbar");

        boot.open("Vault wird geladen...");
        if (setupEconomy()) boot.ok("Economy gefunden"); else boot.warn("Economy nicht gefunden");
        if (setupPermissions()) boot.ok("Rechteverwaltung gefunden"); else boot.warn("Rechteverwaltung nicht gefunden");
        boot.close("Vault wurde geladen");

        boot.open("Warp-Befehle werden geladen...");
        this.commands.clear();
        this.commands.add(new HelpCommand());
        this.commands.add(new CreateCommand());
        this.commands.add(new BeantragenCommand());
        this.commands.add(new RemoveCommand());
        this.commands.add(new ModifyCommand());
        this.commands.add(new ListCommand());
        this.commands.add(new ch.swissii.brandnetz.brandiwarp.commandmanager.commands.DbWarpCommand());
        this.commands.add(new WarpCommand());
        CommandHandler warpCommands = new CommandHandler(this);
        getCommand("warp").setExecutor(warpCommands);
        getCommand("warp").setTabCompleter(warpCommands);
        boot.ok(this.commands.size() + " Befehle registriert");
        boot.close("Warp-Befehle wurden geladen");

        boot.open("Hologramme und Partikel werden geladen...");
        if (dbOk) {
            this.displayService = new WarpDisplayService(this);
            this.displayService.start();
            boot.ok("Hologramm-/Partikel-Dienst gestartet");
        } else boot.warn("Ohne Datenbank keine Hologramme/Partikel");
        boot.close("Hologramme und Partikel wurden geladen");

        boot.open("Panel-Synchronisation wird gestartet...");
        if (dbOk) {
            this.syncService = new WarpSyncService(this, this.db);
            this.syncService.start();
            boot.ok("Warp-Sync-Dienst gestartet");
        } else boot.warn("Ohne Datenbank keine Panel-Synchronisation");
        boot.close("Panel-Synchronisation wurde gestartet");

        boot.finish("Boot vollständig");
    }

    private void declareSettingsSchema() {
        PluginSettingsSchemaApi schemaApi = Bukkit.getServicesManager().load(PluginSettingsSchemaApi.class);
        if (schemaApi == null) {
            return;
        }
        var schema = schemaApi.schemaFor(this);
        schema.declare("db.warp_table", "string", "brandiwarp_warps",
                "Name der MySQL-Tabelle fuer Warps -- statt hart codiertem Tabellennamen konfigurierbar", false);
        schema.declare("warp.max_per_player", "int", 3,
                "Maximale Anzahl eigener Warps pro Spieler", false);
    }

    public PluginSettings getSettings() {
        return this.settings;
    }

    public MySQL getMySQL() {
        return this.mySQL;
    }

    public DatabaseConnection getDatabaseConnection() {
        return this.db;
    }

    public List<BaseCommand> getCommands() {
        return this.commands;
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        this.econ = (Economy) rsp.getProvider();
        return (this.econ != null);
    }

    private boolean setupPermissions() {
        RegisteredServiceProvider<Permission> rsp = getServer().getServicesManager().getRegistration(Permission.class);
        if (rsp == null) {
            return false;
        }
        this.perms = (Permission) rsp.getProvider();
        return (this.perms != null);
    }

    public static BrandiWarp getInstance() {
        return static_plugin;
    }

    @Override
    public void onDisable() {
        if (this.displayService != null) this.displayService.shutdown();
        Bukkit.getConsoleSender().sendMessage(ChatColor.BOLD + "[BrandiWarp] " + ChatColor.RESET
                + ChatColor.RED + "Plugin wurde deaktiviert!");
    }
}
