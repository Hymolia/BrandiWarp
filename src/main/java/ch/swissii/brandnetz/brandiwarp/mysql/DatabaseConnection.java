package ch.swissii.brandnetz.brandiwarp.mysql;

import ch.swissii.brandnetz.brandiwarp.BrandiWarp;
import ch.swissii.brandnetz.brandiwarp.Warps;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

public class DatabaseConnection {
  private final BrandiWarp plugin;

  public DatabaseConnection(BrandiWarp plugin) {
    this.plugin = plugin;
  }

  public String getTableName() {
    String configured = this.plugin.getSettings() == null ? null : this.plugin.getSettings().getString("db.warp_table");
    return (configured == null || configured.isBlank()) ? "brandiwarp_warps" : configured;
  }

  private String table() {
    return getTableName();
  }

  public boolean addTo(Warps warp) {
    PreparedStatement ps = null;
    try {
      ps = this.plugin.getMySQL().getConnection().prepareStatement("INSERT INTO `" + table() + "` (warpName,status, playerUUID, X, Y, Z, YAW, PITCH, world, public, server, player_name) VALUES (?,99999, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)");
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
      ps.setString(11, warp.getPlayer().getName());
      return (ps.executeUpdate() != 0);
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
    return false;
  }

  public boolean updateWarp(Warps w) {
    PreparedStatement ps = null;
    try {
      ps = this.plugin.getMySQL().getConnection().prepareStatement("UPDATE `" + table() + "` SET X = (?), Y = (?), Z = (?), YAW = (?), PITCH = (?), world = (?), public = (?) WHERE warpName = (?)");
      ps.setFloat(1, (float)w.getLocation()[0]);
      ps.setFloat(2, (float)w.getLocation()[1]);
      ps.setFloat(3, (float)w.getLocation()[2]);
      ps.setFloat(4, (float)w.getLocation()[3]);
      ps.setFloat(5, (float)w.getLocation()[4]);
      ps.setString(6, w.getWorld());
      ps.setBoolean(7, w.isPublic());
      ps.setString(8, w.getWarpName());
      return (ps.executeUpdate() != 0);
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
    return false;
  }

  public boolean freischaltenWarp(Warps w) {
    PreparedStatement ps = null;
    try {
      ps = this.plugin.getMySQL().getConnection().prepareStatement("UPDATE `" + table() + "` SET status = (?) WHERE warpName = (?)");
      ps.setString(1, "-1");
      ps.setString(2, w.getWarpName());
      return (ps.executeUpdate() != 0);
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
    return false;
  }

  public boolean sperrenWarp(Warps w) {
    PreparedStatement ps = null;
    try {
      ps = this.plugin.getMySQL().getConnection().prepareStatement("UPDATE `" + table() + "` SET status = (?) WHERE warpName = (?)");
      ps.setString(1, "999999");
      ps.setString(2, w.getWarpName());
      return (ps.executeUpdate() != 0);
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
    return false;
  }

  public boolean welcome_textWarp(Warps w, String text) {
    PreparedStatement ps = null;
    try {
      ps = this.plugin.getMySQL().getConnection().prepareStatement("UPDATE `" + table() + "` SET welcome_text = (?) WHERE warpName = (?)");
      ps.setString(1, text);
      ps.setString(2, w.getWarpName());
      return (ps.executeUpdate() != 0);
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
    return false;
  }

  public boolean setOwner(Warps w, OfflinePlayer target) {
    PreparedStatement ps = null;
    try {
      ps = this.plugin.getMySQL().getConnection().prepareStatement("UPDATE `" + table() + "` SET playerUUID = (?) WHERE warpName = (?)");
      ps.setString(1, target.getUniqueId().toString());
      ps.setString(2, w.getWarpName());
      return (ps.executeUpdate() != 0);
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
    return false;
  }

  public boolean removeOwner(Warps w, OfflinePlayer target) {
    PreparedStatement ps = null;
    try {
      ps = this.plugin.getMySQL().getConnection().prepareStatement("UPDATE `" + table() + "` SET playerUUID = (?) WHERE warpName = (?)");
      ps.setString(1, target.getUniqueId().toString());
      ps.setString(2, w.getWarpName());
      return (ps.executeUpdate() != 0);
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
    return false;
  }

  public boolean removeWarps(Warps w) {
    PreparedStatement ps = null;
    try {
      ps = this.plugin.getMySQL().getConnection().prepareStatement("DELETE FROM `" + table() + "` WHERE warpName = (?)");
      ps.setString(1, w.getWarpName());
      return (ps.executeUpdate() != 0);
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
    return false;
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
