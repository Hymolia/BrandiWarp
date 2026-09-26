package ch.swissii.brandnetz.brandiwarp.commandmanager.commands;

import ch.swissii.brandnetz.brandiwarp.main.Utils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Locale;

/**
 * /w db <Name>: liest einen Warp aus einer SQLite-Datenbank im Ordner plugins/BrandiWarp/db_files (Tabelle "warps") und teleportiert dorthin.
 * Genutzt werden nur name, x, y, z, yaw, pitch (und welcomeMessage als Hinweis) - die Spalte "world" wird bewusst NICHT verwendet, es geht in die aktuelle Welt des Spielers.
 * Tabelle: id, name, creator, world, x, y, z, yaw, pitch, publicLevel, welcomeMessage, owner, price, cooldown, warmup.
 */
public class DbWarpCommand extends BaseCommand {
    public DbWarpCommand() {
        this.name = "db";
        this.argLength = 1;
        this.bePlayer = true;
        this.usage = "{Warp}";
        this.permission = "warp.db";
    }

    private static final class Hit { String name, welcome; double x, y, z; float yaw, pitch; }

    @Override
    public boolean execute() {
        if (!this.player.hasPermission(this.permission())) { Utils.sendMessage(this.sender, this.plugin.PREFFIX + "&cDafür fehlt die Berechtigung: " + this.permission()); return true; }
        final String wanted = this.args.get(0);
        final File dir = new File(this.plugin.getDataFolder(), "db_files");
        final File[] files = dir.isDirectory() ? dir.listFiles((d, n) -> { String l = n.toLowerCase(Locale.ROOT); return l.endsWith(".db") || l.endsWith(".sqlite") || l.endsWith(".sqlite3"); }) : null;
        if (files == null || files.length == 0) { Utils.sendMessage(this.sender, this.plugin.PREFFIX + "&cKeine Datenbank in " + dir.getPath() + " gefunden."); return true; }
        final org.bukkit.entity.Player p = this.player; final String prefix = this.plugin.PREFFIX;
        Bukkit.getScheduler().runTaskAsynchronously(this.plugin, () -> {
            Hit hit = null; String error = null;
            for (File f : files) {
                try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + f.getAbsolutePath())) {
                    hit = query(c, "SELECT name, x, y, z, yaw, pitch, welcomeMessage FROM warps WHERE LOWER(name) = LOWER(?) LIMIT 1", wanted);
                    if (hit == null) {   // eindeutiger Anfang des Namens
                        Hit like = query(c, "SELECT name, x, y, z, yaw, pitch, welcomeMessage FROM warps WHERE LOWER(name) LIKE LOWER(?) ORDER BY name LIMIT 2", wanted.replace("%", "").replace("_", "") + "%");
                        if (like != null && countLike(c, wanted) == 1) hit = like;
                    }
                    if (hit != null) break;
                } catch (Throwable t) { error = t.getClass().getSimpleName() + ": " + t.getMessage(); }
            }
            final Hit h = hit; final String err = error;
            Bukkit.getScheduler().runTask(this.plugin, () -> {
                if (!p.isOnline()) return;
                if (h == null) { Utils.sendMessage(p, prefix + "&cWarp \"" + wanted + "\" wurde in der Datenbank nicht gefunden." + (err != null ? " &7(" + err + ")" : "")); return; }
                World w = p.getWorld();   // "world" der Datenbank wird nicht genutzt
                p.teleport(new Location(w, h.x, h.y, h.z, h.yaw, h.pitch));
                Utils.sendMessage(p, prefix + "&aTeleportiert zu &e" + h.name + "&a (" + Math.round(h.x) + " " + Math.round(h.y) + " " + Math.round(h.z) + ").");
                if (h.welcome != null && !h.welcome.isBlank()) Utils.sendMessage(p, "&7" + h.welcome);
            });
        });
        return true;
    }

    private static Hit query(Connection c, String sql, String param) throws Exception {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Hit h = new Hit(); h.name = rs.getString("name"); h.x = rs.getDouble("x"); h.y = rs.getDouble("y"); h.z = rs.getDouble("z"); h.yaw = rs.getFloat("yaw"); h.pitch = rs.getFloat("pitch"); h.welcome = rs.getString("welcomeMessage");
                return h;
            }
        }
    }

    private static int countLike(Connection c, String wanted) throws Exception {
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM warps WHERE LOWER(name) LIKE LOWER(?)")) {
            ps.setString(1, wanted.replace("%", "").replace("_", "") + "%");
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getInt(1) : 0; }
        }
    }
}
