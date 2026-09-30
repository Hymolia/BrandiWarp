package ch.swissii.brandnetz.brandiwarp.mysql;

import ch.swissii.brandnetz.brandiwarp.BrandiWarp;
import ch.swissii.brandnetz.brandiwarp.Warps;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.IntConsumer;

public class DatabaseConnection {
  private final BrandiWarp plugin;
  /** Wird nach jeder erfolgreichen Mutation mit der betroffenen Warp-id aufgerufen (siehe WarpSyncService.start()). */
  private IntConsumer changeHook = id -> {};
  /** Wird nach dem Loeschen einer Warp mit ihrem (ehemaligen) Namen aufgerufen - fuer WarpDataFileStore#delete. */
  private java.util.function.Consumer<String> deleteHook = name -> {};

  public DatabaseConnection(BrandiWarp plugin) {
    this.plugin = plugin;
  }

  public void setChangeHook(IntConsumer hook) {
    this.changeHook = hook == null ? id -> {} : hook;
  }

  public void setDeleteHook(java.util.function.Consumer<String> hook) {
    this.deleteHook = hook == null ? name -> {} : hook;
  }

  private void fireChanged(int id) {
    try { this.changeHook.accept(id); } catch (Exception ignored) {}
  }

  private void fireDeleted(String warpName) {
    try { this.deleteHook.accept(warpName); } catch (Exception ignored) {}
  }

  /** id einer Warp per Name nachschlagen - fuer die bestehenden namensbasierten Mutationsmethoden, deren Aufrufer die id nicht kennen. */
  private Integer idForName(String warpName) {
    try (PreparedStatement ps = this.plugin.getMySQL().getConnection().prepareStatement("SELECT id FROM `" + table() + "` WHERE warpName = ?")) {
      ps.setString(1, warpName);
      try (ResultSet rs = ps.executeQuery()) {
        return rs.next() ? rs.getInt(1) : null;
      }
    } catch (SQLException e) {
      e.printStackTrace();
      return null;
    }
  }

  public String getTableName() {
    String configured = this.plugin.getSettings() == null ? null : this.plugin.getSettings().getString("db.warp_table");
    return (configured == null || configured.isBlank()) ? "brandiwarp_warps" : configured;
  }

  private String table() {
    return getTableName();
  }

  public boolean addTo(Warps warp) {
    try {
      PreparedStatement ps = this.plugin.getMySQL().getConnection().prepareStatement("INSERT INTO `" + table() + "` (warpName,status, playerUUID, X, Y, Z, YAW, PITCH, world, public, server, player_name) VALUES (?,99999, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS);
      ps.setString(1, warp.getWarpName());
      ps.setString(2, warp.getPlayer().getUniqueId().toString());
      ps.setFloat(3, (float)warp.getLocation()[0]);
      ps.setFloat(4, (float)warp.getLocation()[1]);
      ps.setFloat(5, (float)warp.getLocation()[2]);
      ps.setFloat(6, (float)warp.getLocation()[3]);
      ps.setFloat(7, (float)warp.getLocation()[4]);
      ps.setString(8, warp.getWorld());
      ps.setBoolean(9, warp.isPublic());
      ps.setString(10, Bukkit.getServer().getName());
      // Bugfix ("Data too long for column 'player_name'"): Bukkit.getOfflinePlayer(uuid).getName()
      // kann bei noch nicht gecachtem Profil null oder - je nach Server-Implementierung - einen
      // ungueltig langen Wert liefern. warp.getPlayerName() (vom Aufrufer mit dem ONLINE-Spielernamen
      // gesetzt, siehe BeantragenCommand) ist verlaesslich; zur Sicherheit trotzdem auf die Spaltenlaenge
      // (VARCHAR(16), entspricht dem Minecraft-Namenslimit) kappen statt dem DB-Fehler zu vertrauen.
      String playerName = warp.getPlayerName() != null ? warp.getPlayerName()
              : (warp.getPlayer() != null ? warp.getPlayer().getName() : null);
      if (playerName != null && playerName.length() > 16) playerName = playerName.substring(0, 16);
      ps.setString(11, playerName);
      boolean ok = ps.executeUpdate() != 0;
      if (ok) {
        try (ResultSet keys = ps.getGeneratedKeys()) {
          if (keys.next()) fireChanged(keys.getInt(1));
        }
      }
      ps.close();
      return ok;
    } catch (SQLException e) {
      e.printStackTrace();
    }
    return false;
  }

  public boolean updateWarp(Warps w) {
    try {
      PreparedStatement ps = this.plugin.getMySQL().getConnection().prepareStatement("UPDATE `" + table() + "` SET X = (?), Y = (?), Z = (?), YAW = (?), PITCH = (?), world = (?), public = (?), revision = revision + 1 WHERE warpName = (?)");
      ps.setFloat(1, (float)w.getLocation()[0]);
      ps.setFloat(2, (float)w.getLocation()[1]);
      ps.setFloat(3, (float)w.getLocation()[2]);
      ps.setFloat(4, (float)w.getLocation()[3]);
      ps.setFloat(5, (float)w.getLocation()[4]);
      ps.setString(6, w.getWorld());
      ps.setBoolean(7, w.isPublic());
      ps.setString(8, w.getWarpName());
      Integer id = idForName(w.getWarpName());
      boolean ok = ps.executeUpdate() != 0;
      ps.close();
      if (ok && id != null) fireChanged(id);
      return ok;
    } catch (SQLException e) {
      e.printStackTrace();
    }
    return false;
  }

  public boolean freischaltenWarp(Warps w) {
    try {
      PreparedStatement ps = this.plugin.getMySQL().getConnection().prepareStatement("UPDATE `" + table() + "` SET status = (?), revision = revision + 1 WHERE warpName = (?)");
      ps.setString(1, "-1");
      ps.setString(2, w.getWarpName());
      Integer id = idForName(w.getWarpName());
      boolean ok = ps.executeUpdate() != 0;
      ps.close();
      if (ok && id != null) fireChanged(id);
      return ok;
    } catch (SQLException e) {
      e.printStackTrace();
    }
    return false;
  }

  public boolean sperrenWarp(Warps w) {
    try {
      PreparedStatement ps = this.plugin.getMySQL().getConnection().prepareStatement("UPDATE `" + table() + "` SET status = (?), revision = revision + 1 WHERE warpName = (?)");
      ps.setString(1, "999999");
      ps.setString(2, w.getWarpName());
      Integer id = idForName(w.getWarpName());
      boolean ok = ps.executeUpdate() != 0;
      ps.close();
      if (ok && id != null) fireChanged(id);
      return ok;
    } catch (SQLException e) {
      e.printStackTrace();
    }
    return false;
  }

  public boolean welcome_textWarp(Warps w, String text) {
    try {
      PreparedStatement ps = this.plugin.getMySQL().getConnection().prepareStatement("UPDATE `" + table() + "` SET welcome_text = (?), revision = revision + 1 WHERE warpName = (?)");
      ps.setString(1, text);
      ps.setString(2, w.getWarpName());
      Integer id = idForName(w.getWarpName());
      boolean ok = ps.executeUpdate() != 0;
      ps.close();
      if (ok && id != null) fireChanged(id);
      return ok;
    } catch (SQLException e) {
      e.printStackTrace();
    }
    return false;
  }

  public boolean setOwner(Warps w, OfflinePlayer target) {
    try {
      PreparedStatement ps = this.plugin.getMySQL().getConnection().prepareStatement("UPDATE `" + table() + "` SET playerUUID = (?), revision = revision + 1 WHERE warpName = (?)");
      ps.setString(1, target.getUniqueId().toString());
      ps.setString(2, w.getWarpName());
      Integer id = idForName(w.getWarpName());
      boolean ok = ps.executeUpdate() != 0;
      ps.close();
      if (ok && id != null) fireChanged(id);
      return ok;
    } catch (SQLException e) {
      e.printStackTrace();
    }
    return false;
  }

  public boolean removeOwner(Warps w, OfflinePlayer target) {
    try {
      PreparedStatement ps = this.plugin.getMySQL().getConnection().prepareStatement("UPDATE `" + table() + "` SET playerUUID = (?), revision = revision + 1 WHERE warpName = (?)");
      ps.setString(1, target.getUniqueId().toString());
      ps.setString(2, w.getWarpName());
      Integer id = idForName(w.getWarpName());
      boolean ok = ps.executeUpdate() != 0;
      ps.close();
      if (ok && id != null) fireChanged(id);
      return ok;
    } catch (SQLException e) {
      e.printStackTrace();
    }
    return false;
  }

  public boolean removeWarps(Warps w) {
    try {
      Integer id = idForName(w.getWarpName());
      PreparedStatement ps = this.plugin.getMySQL().getConnection().prepareStatement("DELETE FROM `" + table() + "` WHERE warpName = (?)");
      ps.setString(1, w.getWarpName());
      boolean ok = ps.executeUpdate() != 0;
      ps.close();
      if (ok) {
        fireDeleted(w.getWarpName());
        if (id != null) fireChanged(id);
      }
      return ok;
    } catch (SQLException e) {
      e.printStackTrace();
    }
    return false;
  }

  // ------------------------------------------------------------------ Panel-Sync (WarpSyncService)

  /** Analytics: Teleport-Nutzung zaehlen (siehe WarpPlayer#playerTo). Bumpt bewusst NICHT die revision - reine Statistik, kein Konflikt-relevanter Zustand. */
  public void recordUse(int id) {
    try (PreparedStatement ps = this.plugin.getMySQL().getConnection().prepareStatement("UPDATE `" + table() + "` SET uses = uses + 1, last_used_at = ? WHERE id = ?")) {
      ps.setLong(1, System.currentTimeMillis());
      ps.setInt(2, id);
      ps.executeUpdate();
      fireChanged(id);
    } catch (SQLException e) {
      e.printStackTrace();
    }
  }

  public long getRevision(int id) {
    try (PreparedStatement ps = this.plugin.getMySQL().getConnection().prepareStatement("SELECT revision FROM `" + table() + "` WHERE id = ?")) {
      ps.setInt(1, id);
      try (ResultSet rs = ps.executeQuery()) {
        return rs.next() ? rs.getLong(1) : -1L;
      }
    } catch (SQLException e) {
      e.printStackTrace();
      return -1L;
    }
  }

  public boolean wasEventApplied(String eventId) {
    try (PreparedStatement ps = this.plugin.getMySQL().getConnection().prepareStatement("SELECT 1 FROM warp_applied_events WHERE event_id = ?")) {
      ps.setString(1, eventId);
      try (ResultSet rs = ps.executeQuery()) {
        return rs.next();
      }
    } catch (SQLException e) {
      e.printStackTrace();
      return false;
    }
  }

  public void markEventApplied(String eventId) {
    try (PreparedStatement ps = this.plugin.getMySQL().getConnection().prepareStatement("INSERT IGNORE INTO warp_applied_events (event_id) VALUES (?)")) {
      ps.setString(1, eventId);
      ps.executeUpdate();
    } catch (SQLException e) {
      e.printStackTrace();
    }
  }

  /** Vom Panel angestossene Sammel-Aenderung (ein Event = ein UPDATE-Formular im Panel). @return neue revision, oder -1 wenn die Warp nicht (mehr) existiert. */
  public long applyUpdate(int id, String warpName, boolean isPublic, String welcomeText, boolean particleEnabled, String particleEffect, boolean hologramEnabled, String hologramLinesJson) {
    try (PreparedStatement ps = this.plugin.getMySQL().getConnection().prepareStatement(
            "UPDATE `" + table() + "` SET warpName = ?, public = ?, welcome_text = ?, particle_enabled = ?, particle_effect = ?, hologram_enabled = ?, hologram_lines = ?, revision = revision + 1 WHERE id = ?")) {
      ps.setString(1, warpName);
      ps.setBoolean(2, isPublic);
      ps.setString(3, welcomeText);
      ps.setBoolean(4, particleEnabled);
      ps.setString(5, particleEffect);
      ps.setBoolean(6, hologramEnabled);
      ps.setString(7, hologramLinesJson);
      ps.setInt(8, id);
      if (ps.executeUpdate() == 0) return -1L;
      return getRevision(id);
    } catch (SQLException e) {
      e.printStackTrace();
      return -1L;
    }
  }

  public long applyStatus(int id, String status) {
    try (PreparedStatement ps = this.plugin.getMySQL().getConnection().prepareStatement("UPDATE `" + table() + "` SET status = ?, revision = revision + 1 WHERE id = ?")) {
      ps.setString(1, status);
      ps.setInt(2, id);
      if (ps.executeUpdate() == 0) return -1L;
      return getRevision(id);
    } catch (SQLException e) {
      e.printStackTrace();
      return -1L;
    }
  }

  public boolean applyDelete(int id) {
    String warpName = nameForId(id);
    try (PreparedStatement ps = this.plugin.getMySQL().getConnection().prepareStatement("DELETE FROM `" + table() + "` WHERE id = ?")) {
      ps.setInt(1, id);
      boolean ok = ps.executeUpdate() != 0;
      if (ok) fireDeleted(warpName);
      return ok;
    } catch (SQLException e) {
      e.printStackTrace();
      return false;
    }
  }

  private String nameForId(int id) {
    try (PreparedStatement ps = this.plugin.getMySQL().getConnection().prepareStatement("SELECT warpName FROM `" + table() + "` WHERE id = ?")) {
      ps.setInt(1, id);
      try (ResultSet rs = ps.executeQuery()) {
        return rs.next() ? rs.getString(1) : null;
      }
    } catch (SQLException e) {
      e.printStackTrace();
      return null;
    }
  }

  private Warps mapSyncRow(ResultSet rs) throws SQLException {
    Warps w = new Warps();
    w.setId(rs.getInt("id"));
    w.setWarpName(rs.getString("warpName"));
    w.setStatus(rs.getString("status"));
    w.setUUID(rs.getString("playerUUID"));
    w.setPlayerName(rs.getString("player_name"));
    double[] loc = { rs.getFloat("X"), rs.getFloat("Y"), rs.getFloat("Z"), rs.getFloat("YAW"), rs.getFloat("PITCH") };
    w.setLocation(loc);
    w.setWorld(rs.getString("world"));
    w.setIsPublic(rs.getBoolean("public"));
    w.setWelcomeText(rs.getString("welcome_text"));
    w.setParticleEnabled(rs.getBoolean("particle_enabled"));
    w.setParticleEffect(rs.getString("particle_effect"));
    w.setHologramEnabled(rs.getBoolean("hologram_enabled"));
    w.setHologramLines(rs.getString("hologram_lines"));
    w.setRevision(rs.getLong("revision"));
    w.setUses(rs.getLong("uses"));
    long lastUsed = rs.getLong("last_used_at");
    w.setLastUsedAt(rs.wasNull() ? null : lastUsed);
    return w;
  }

  /** Vollstaendige Snapshots fuer den 2s-Dirty-Push (siehe WarpSyncService.pushDirty()). */
  public List<Warps> loadForSync(Collection<Integer> ids) {
    List<Warps> out = new ArrayList<>();
    if (ids == null || ids.isEmpty()) return out;
    StringBuilder placeholders = new StringBuilder();
    for (int i = 0; i < ids.size(); i++) placeholders.append(i == 0 ? "?" : ",?");
    String sql = "SELECT id, warpName, status, playerUUID, player_name, X, Y, Z, YAW, PITCH, world, public, welcome_text, "
            + "particle_enabled, particle_effect, hologram_enabled, hologram_lines, revision, uses, last_used_at FROM `" + table() + "` WHERE id IN (" + placeholders + ")";
    try (PreparedStatement ps = this.plugin.getMySQL().getConnection().prepareStatement(sql)) {
      int i = 1;
      for (Integer id : ids) ps.setInt(i++, id);
      try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) out.add(mapSyncRow(rs));
      }
    } catch (SQLException e) {
      e.printStackTrace();
    }
    return out;
  }

  /** Vollstaendiger Bestand fuer den 5-Minuten-Reconcile (siehe WarpSyncService.fullSync()). */
  public List<Warps> loadAllForSync() {
    List<Warps> out = new ArrayList<>();
    String sql = "SELECT id, warpName, status, playerUUID, player_name, X, Y, Z, YAW, PITCH, world, public, welcome_text, "
            + "particle_enabled, particle_effect, hologram_enabled, hologram_lines, revision, uses, last_used_at FROM `" + table() + "`";
    try (PreparedStatement ps = this.plugin.getMySQL().getConnection().prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {
      while (rs.next()) out.add(mapSyncRow(rs));
    } catch (SQLException e) {
      e.printStackTrace();
    }
    return out;
  }

  public ArrayList<Warps> checkWarp(String name) {
    PreparedStatement ps = null;
    ArrayList<Warps> hah = new ArrayList<>();
    try {
      ps = this.plugin.getMySQL().getConnection().prepareStatement("SELECT `warpName`, `playerUUID`, `X`, `Y`, `Z`, `YAW`, `PITCH`, `world`, `public` FROM `" + table() + "` WHERE `warpName` = ?");
      ps.setString(1, name);
      ps.execute();
      ResultSet rs = ps.getResultSet();
      while (rs.next()) {
        Warps w = new Warps();
        double[] loc = { rs.getFloat(3), rs.getFloat(4), rs.getFloat(5), rs.getFloat(6), rs.getFloat(7) };
        w.setWarpName(rs.getString(1));
        w.setUUID(rs.getString(2));
        w.setLocation(loc);
        w.setWorld(rs.getString(8));
        w.setIsPublic(rs.getBoolean(9));
        hah.add(w);
      }
    } catch (SQLException e) {
      e.printStackTrace();
    } finally {
      try {
        if (ps != null)
          ps.close();
      } catch (SQLException e) {
        e.printStackTrace();
      }
    }
    return hah;
  }

  public Boolean isEmptyAntrag(Player p) {
    PreparedStatement ps = null;
    try {
      ps = this.plugin.getMySQL().getConnection().prepareStatement("SELECT COUNT(*) FROM `" + table() + "` WHERE `playerUUID` = ? AND `status` = ?");
      ps.setString(1, p.getUniqueId().toString());
      ps.setInt(2, 99999);
      ps.execute();
      ResultSet rs = ps.getResultSet();
      if (rs.next()) {
        return rs.getInt(1) > 1;
      }
    } catch (SQLException e) {
      e.printStackTrace();
    } finally {
      try {
        if (ps != null)
          ps.close();
      } catch (SQLException e) {
        e.printStackTrace();
      }
    }
    return null;
  }

  public ArrayList<Warps> checkWarpByUUID(String playerUuid, boolean withPublic) {
    PreparedStatement ps = null;
    ArrayList<Warps> hah = new ArrayList<>();
    String query = "SELECT `warpName`, `playerUUID`, `X`, `Y`, `Z`, `YAW`, `PITCH`, `world`, `public` FROM `" + table() + "` WHERE `playerUUID` = ? OR `public` = ? ORDER BY id";
    if (!withPublic)
      query = "SELECT `warpName`, `playerUUID`, `X`, `Y`, `Z`, `YAW`, `PITCH`, `world`, `public` FROM `" + table() + "` WHERE `playerUUID` = ? ORDER BY id";
    try {
      ps = this.plugin.getMySQL().getConnection().prepareStatement(query);
      ps.setString(1, playerUuid);
      if (withPublic)
        ps.setBoolean(2, true);
      ps.execute();
      ResultSet rs = ps.getResultSet();
      while (rs.next()) {
        Warps w = new Warps();
        double[] loc = { rs.getFloat(3), rs.getFloat(4), rs.getFloat(5), rs.getFloat(6), rs.getFloat(7) };
        w.setWarpName(rs.getString(1));
        w.setUUID(rs.getString(2));
        w.setLocation(loc);
        w.setWorld(rs.getString(8));
        w.setIsPublic(rs.getBoolean(9));
        hah.add(w);
      }
    } catch (SQLException e) {
      e.printStackTrace();
    } finally {
      try {
        if (ps != null)
          ps.close();
      } catch (SQLException e) {
        e.printStackTrace();
      }
    }
    return hah;
  }

  public ArrayList<Warps> getAllWarps() {
    PreparedStatement ps = null;
    ArrayList<Warps> hah = new ArrayList<>();
    String query = "SELECT `warpName`, `playerUUID`, `X`, `Y`, `Z`, `YAW`, `PITCH`, `world`, `public`, `status` FROM `" + table() + "`";
    try {
      ps = this.plugin.getMySQL().getConnection().prepareStatement(query);
      ps.execute();
      ResultSet rs = ps.getResultSet();
      while (rs.next()) {
        Warps w = new Warps();
        double[] loc = { rs.getFloat(3), rs.getFloat(4), rs.getFloat(5), rs.getFloat(6), rs.getFloat(7) };
        w.setWarpName(rs.getString(1));
        w.setUUID(rs.getString(2));
        w.setLocation(loc);
        w.setWorld(rs.getString(8));
        w.setIsPublic(rs.getBoolean(9));
        w.setStatus(rs.getString(10));
        hah.add(w);
      }
    } catch (SQLException e) {
      e.printStackTrace();
    } finally {
      try {
        if (ps != null)
          ps.close();
      } catch (SQLException e) {
        e.printStackTrace();
      }
    }
    return hah;
  }
}
