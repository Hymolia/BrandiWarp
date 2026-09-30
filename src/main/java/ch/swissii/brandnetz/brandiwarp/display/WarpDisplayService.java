package ch.swissii.brandnetz.brandiwarp.display;

import ch.swissii.brandnetz.brandiwarp.BrandiWarp;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataType;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Rendert Hologramme (native TextDisplay-Entities, keine Fremdplugins - "Illusion"/HolographicDisplays
 * laeuft auf dieser Serverversion nicht mehr) und Partikeleffekte fuer alle freigeschalteten Warps
 * dieses Servers, konfiguriert ueber das Projekt-Panel (Tabelle brandicore_global_warp_data, die
 * Spalten hologram_enabled/hologram_lines und particle_enabled/particle_effect). Liest die DB alle
 * 30 s neu (Panel-Aenderungen wirken ohne Neustart), Partikel werden aus dem zuletzt gelesenen
 * Snapshot alle 2 s gespawnt - kein DB-Zugriff auf dem schnellen Takt.
 */
public final class WarpDisplayService {
    private static final long REFRESH_TICKS = 30L * 20L;
    private static final long PARTICLE_TICKS = 40L;
    private static final NamespacedKey TAG_KEY = new NamespacedKey("brandiwarp", "warp_id");

    private final BrandiWarp plugin;
    /** Aktuell gespawnte Hologramme dieses Servers, nach Warp-ID. */
    private final Map<Integer, TextDisplay> holograms = new HashMap<>();
    private volatile List<ActiveWarp> snapshot = new ArrayList<>();

    public WarpDisplayService(BrandiWarp plugin) {
        this.plugin = plugin;
    }

    public void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, this::refreshAsync, 20L, REFRESH_TICKS);
        Bukkit.getScheduler().runTaskTimer(plugin, this::tickParticles, 60L, PARTICLE_TICKS);
    }

    public void shutdown() {
        for (TextDisplay d : holograms.values()) if (d != null && d.isValid()) d.remove();
        holograms.clear();
    }

    private void refreshAsync() {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            List<ActiveWarp> fresh = load();
            Bukkit.getScheduler().runTask(plugin, () -> apply(fresh));
        });
    }

    private List<ActiveWarp> load() {
        List<ActiveWarp> out = new ArrayList<>();
        String server = plugin.getServer().getName();
        String sql = "SELECT id, warpName, X, Y, Z, world, hologram_enabled, hologram_lines, particle_enabled, particle_effect "
                + "FROM `" + plugin.db.getTableName() + "` WHERE server = ? AND status = '-1' AND (hologram_enabled = 1 OR particle_enabled = 1)";
        try {
            PreparedStatement ps = plugin.getMySQL().getConnection().prepareStatement(sql);
            ps.setString(1, server);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                World w = Bukkit.getWorld(rs.getString("world"));
                if (w == null) continue;
                ActiveWarp aw = new ActiveWarp();
                aw.id = rs.getInt("id"); aw.name = rs.getString("warpName");
                aw.loc = new Location(w, rs.getDouble("X"), rs.getDouble("Y"), rs.getDouble("Z"));
                aw.hologram = rs.getBoolean("hologram_enabled"); aw.particle = rs.getBoolean("particle_enabled");
                aw.particleEffect = rs.getString("particle_effect");
                aw.lines = parseLines(rs.getString("hologram_lines"));
                out.add(aw);
            }
            rs.close(); ps.close();
        } catch (SQLException e) {
            plugin.getLogger().warning("WarpDisplayService: " + e.getMessage());
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private List<List<Segment>> parseLines(String json) {
        List<List<Segment>> lines = new ArrayList<>();
        if (json == null || json.isBlank()) return lines;
        try {
            JSONArray arr = (JSONArray) new JSONParser().parse(json);
            for (Object lineObj : arr) {
                List<Segment> line = new ArrayList<>();
                for (Object segObj : (JSONArray) lineObj) {
                    JSONObject seg = (JSONObject) segObj;
                    Segment s = new Segment();
                    s.text = String.valueOf(seg.get("text"));
                    s.color = seg.get("color") == null ? null : String.valueOf(seg.get("color"));
                    s.bold = Boolean.TRUE.equals(seg.get("bold")); s.italic = Boolean.TRUE.equals(seg.get("italic"));
                    s.underline = Boolean.TRUE.equals(seg.get("underline")); s.strikethrough = Boolean.TRUE.equals(seg.get("strikethrough"));
                    line.add(s);
                }
                if (!line.isEmpty()) lines.add(line);
            }
        } catch (Exception e) {
            plugin.getLogger().warning("WarpDisplayService: hologram_lines ungültig (" + e.getMessage() + ")");
        }
        return lines;
    }

    /** Laeuft auf dem Main-Thread: Hologramme anlegen/aktualisieren/entfernen, neuen Snapshot fuer die Partikel-Schleife setzen. */
    private void apply(List<ActiveWarp> fresh) {
        this.snapshot = fresh;
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        for (ActiveWarp aw : fresh) {
            if (!aw.hologram) continue;
            seen.add(aw.id);
            Location loc = aw.loc.clone().add(0, 2.2, 0);
            TextDisplay d = findOrAdopt(aw.id, loc);
            if (d == null) {
                d = aw.loc.getWorld().spawn(loc, TextDisplay.class, e -> {
                    e.setBillboard(Display.Billboard.CENTER);
                    e.setShadowed(true);
                    e.setSeeThrough(false);
                    e.getPersistentDataContainer().set(TAG_KEY, PersistentDataType.INTEGER, aw.id);
                });
            } else if (!d.getLocation().equals(loc)) d.teleport(loc);
            holograms.put(aw.id, d);
            d.text(buildText(aw));
        }
        // Hologramme entfernen, die nicht mehr (oder nicht mehr aktiviert) im Snapshot sind
        holograms.entrySet().removeIf(en -> {
            if (seen.contains(en.getKey())) return false;
            if (en.getValue() != null && en.getValue().isValid()) en.getValue().remove();
            return true;
        });
    }

    /**
     * Bugfix ("Er erstellt zu viele Armorstands, die Hologramme werden zu viel"): bei jedem Server-
     * Neustart wurde bisher (ueber adoptOrphans() beim Boot) versucht, bereits vorhandene Hologramme
     * anhand des PDC-Tags wiederzufinden - das schlug regelmaessig fehl, weil world.getEntitiesByClass()
     * beim Boot nur Entities in bereits GELADENEN Chunks liefert (der Warp-Chunk ist zu diesem Zeitpunkt
     * praktisch nie geladen), sodass jeder Neustart ein weiteres, ueberlagerndes TextDisplay erzeugte.
     * Jetzt wird der Ziel-Chunk hier gezielt geladen (Location#getChunk() laedt bei Bedarf synchron
     * nach - sicher, da apply() auf dem Main-Thread laeuft) und genau an dieser Stelle nach getaggten
     * TextDisplays gesucht: eins wird uebernommen, alle weiteren (Leichen aus fruehren Neustarts) werden
     * sofort entfernt statt sie stehen zu lassen.
     */
    private TextDisplay findOrAdopt(int warpId, Location loc) {
        TextDisplay tracked = holograms.get(warpId);
        if (tracked != null && !tracked.isValid()) tracked = null;
        for (Entity e : loc.getChunk().getEntities()) {
            if (!(e instanceof TextDisplay td)) continue;
            Integer tagId = td.getPersistentDataContainer().get(TAG_KEY, PersistentDataType.INTEGER);
            if (tagId == null || tagId != warpId) continue;
            if (tracked == null) tracked = td;
            else if (!td.getUniqueId().equals(tracked.getUniqueId())) td.remove();
        }
        return tracked;
    }

    private Component buildText(ActiveWarp aw) {
        Component c = Component.text("Warp:", NamedTextColor.GRAY)
                .append(Component.newline())
                .append(Component.text("/w " + aw.name, NamedTextColor.AQUA));
        for (List<Segment> line : aw.lines) {
            Component lc = Component.empty();
            for (Segment s : line) {
                Component seg = Component.text(s.text);
                seg = seg.color(s.color != null ? TextColor.fromHexString(s.color) : NamedTextColor.WHITE);
                if (s.bold) seg = seg.decorate(TextDecoration.BOLD);
                if (s.italic) seg = seg.decorate(TextDecoration.ITALIC);
                if (s.underline) seg = seg.decorate(TextDecoration.UNDERLINED);
                if (s.strikethrough) seg = seg.decorate(TextDecoration.STRIKETHROUGH);
                lc = lc.append(seg);
            }
            c = c.append(Component.newline()).append(lc);
        }
        return c;
    }

    private void tickParticles() {
        for (ActiveWarp aw : snapshot) {
            if (!aw.particle || aw.particleEffect == null) continue;
            World w = aw.loc.getWorld(); if (w == null || !w.isChunkLoaded(aw.loc.getBlockX() >> 4, aw.loc.getBlockZ() >> 4)) continue;
            Particle p;
            try { p = Particle.valueOf(aw.particleEffect); } catch (IllegalArgumentException ex) { continue; }
            w.spawnParticle(p, aw.loc.clone().add(0, 1.0, 0), 6, 0.4, 0.6, 0.4, 0.01);
        }
    }

    private static final class ActiveWarp {
        int id; String name; Location loc; boolean hologram, particle; String particleEffect; List<List<Segment>> lines;
    }

    private static final class Segment {
        String text, color; boolean bold, italic, underline, strikethrough;
    }
}
