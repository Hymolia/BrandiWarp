package ch.swissii.brandnetz.brandiwarp;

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
import ch.swissii.brandnetz.brandiwarp.mysql.DatabaseConnection;
import ch.swissii.brandnetz.brandiwarp.mysql.MySQL;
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

        getLogger().info("------------------------------------------------------------------");
        Bukkit.getConsoleSender().sendMessage(String.valueOf(this.PREFFIX) + ChatColor.GOLD + "Verion: ("
                + getDescription().getVersion() + ") erfolgreich aktiviert!");
        Bukkit.getConsoleSender().sendMessage(String.valueOf(this.PREFFIX) + ChatColor.RED
                + "Copyright by Swissii! Weitergabe ohne Erlaubnis ist verboten!");
        Bukkit.getConsoleSender()
                .sendMessage(String.valueOf(this.PREFFIX) + ChatColor.YELLOW + "Starte nun alle Prozesse!");
        Bukkit.getConsoleSender().sendMessage(String.valueOf(this.PREFFIX) + ChatColor.YELLOW + "Status: ");
        Bukkit.getConsoleSender().sendMessage(String.valueOf(this.PREFFIX) + ChatColor.GREEN + "[.◆.]"
                + ChatColor.YELLOW + " Dienste werden alle geladen und in den Cache gesetzt...");

        (this.mySQL = new MySQL(this)).openConnection();
        if (this.mySQL.checkConnection()) {
            Bukkit.getConsoleSender().sendMessage(this.PREFFIX + ChatColor.WHITE + "  ╠≈> " + ChatColor.GRAY + "[0]"
                    + ChatColor.YELLOW + " MySQL Verbindung... " + ChatColor.GREEN + ChatColor.BOLD + "OK!");
        } else {
            Bukkit.getConsoleSender().sendMessage(this.PREFFIX + ChatColor.WHITE + "  ╠≈> " + ChatColor.GRAY + "[0]"
                    + ChatColor.YELLOW + " MySQL Verbindung... " + ChatColor.RED + ChatColor.BOLD + "ERROR!");
        }
        this.db = new DatabaseConnection(this);

        setupEconomy();
        setupPermissions();

        this.commands.clear();
        this.commands.add(new HelpCommand());
        this.commands.add(new CreateCommand());
        this.commands.add(new BeantragenCommand());
        this.commands.add(new RemoveCommand());
        this.commands.add(new ModifyCommand());
        this.commands.add(new ListCommand());
        this.commands.add(new WarpCommand());
        CommandHandler warpCommands = new CommandHandler(this);
        getCommand("warp").setExecutor(warpCommands);
        getCommand("warp").setTabCompleter(warpCommands);

        Bukkit.getConsoleSender().sendMessage(this.PREFFIX + ChatColor.YELLOW + " Plugin wurde erfolgreich gestartet!");
        getLogger().info("------------------------------------------------------------------");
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
        Bukkit.getConsoleSender().sendMessage(ChatColor.BOLD + "[BrandiWarp] " + ChatColor.RESET
                + ChatColor.RED + "Plugin wurde deaktiviert!");
    }
}
