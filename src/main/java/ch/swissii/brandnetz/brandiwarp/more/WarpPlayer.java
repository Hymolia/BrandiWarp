package ch.swissii.brandnetz.brandiwarp.more;

import ch.swissii.brandnetz.brandiwarp.BrandiWarp;
import ch.swissii.brandnetz.brandiwarp.Warps;
import ch.swissii.brandnetz.brandiwarp.main.Utils;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;

public class WarpPlayer
{
    public boolean playerTo(final String name, final Player player, final BrandiWarp plugin, final String arg2) {
        final ArrayList<Warps> warp = plugin.db.checkWarp(name);
        final HashMap<String, Warps> t = new HashMap<String, Warps>();
        int size = 1;
        if (warp.size() > 0) {
            for (Warps w : warp) {
                if (!w.isPublic() && arg2 == null && w.getPlayerUUID().equals(player.getUniqueId().toString())) {
                    t.put("true", w);
                }
                if (w.isPublic() && arg2 != null) {
                    try {
                        final UUIDFetcher uuidFetcher = new UUIDFetcher(Arrays.asList(arg2));
                        if (w.getPlayerUUID().equals(String.valueOf(UUIDFetcher.getUUIDOf(arg2)))) {
                            t.put("true", w);
                        }
                    }
                    catch (Exception e) {
                        e.printStackTrace();
                    }
                }
                if (size == warp.size()) {
                    if (t.size() > 0) {
                        if (!t.containsKey("true")) {
                            return false;
                        }
                        w = t.get("true");
                    }
                    try {
                        PreparedStatement st = plugin.getMySQL().getConnection().prepareStatement(
                                "SELECT * FROM `" + plugin.db.getTableName() + "` WHERE warpName = ? AND server = ?");
                        st.setString(1, name);
                        // Bugfix: addTo() legt Warps mit getName() ab (siehe DatabaseConnection#addTo), hier stand
                        // bisher getMotd() - je nach Server-MOTD fand diese Abfrage den eigenen Warp NIE wieder
                        // ("Dieser Warp wurde nicht auf diesem Server gefunden!").
                        st.setString(2, plugin.getServer().getName());
                        final ResultSet rs = st.executeQuery();
                        if (rs.next()) {
                            final int warpId = rs.getInt("id");
                            if (rs.getInt("status") > 0) {
                                if (player.isOp() || player.getUniqueId().toString().equals(rs.getString("playerUUID")) || player.hasPermission("bn.warp.bypass")) {
                                    if (rs.getString("welcome_text") == null) {
                                        player.teleport(w.getInLocation());
                                        plugin.db.recordUse(warpId);
                                        Utils.sendMessage((CommandSender)player, String.valueOf(plugin.PREFFIX) + " &fWillkommen bei: [&c" + name + "&f] - &c[Nicht freigeschalten!]");
                                    }
                                    else {
                                        player.teleport(w.getInLocation());
                                        plugin.db.recordUse(warpId);
                                        Utils.sendMessage((CommandSender)player, String.valueOf(plugin.PREFFIX) + " &f" + rs.getString("welcome_text") + " - &c[Nicht freigeschalten!]");
                                    }
                                }
                                else {
                                    Utils.sendMessage((CommandSender)player, String.valueOf(plugin.PREFFIX) + " &cDieser Warp ist nicht freigeschaltet");
                                }
                            }
                            else if (rs.getString("welcome_text") == null) {
                                player.teleport(w.getInLocation());
                                plugin.db.recordUse(warpId);
                                Utils.sendMessage((CommandSender)player, String.valueOf(plugin.PREFFIX) + " &fWillkommen bei: [&c" + name + "&f]");
                            }
                            else {
                                player.teleport(w.getInLocation());
                                plugin.db.recordUse(warpId);
                                Utils.sendMessage((CommandSender)player, String.valueOf(plugin.PREFFIX) + " &f" + rs.getString("welcome_text"));
                            }
                        }
                        else {
                            Utils.sendMessage((CommandSender)player, String.valueOf(plugin.PREFFIX) + " &cDieser Warp wurde nicht auf diesem Server gefunden!");
                        }
                        rs.close();
                        st.close();
                    }
                    catch (SQLException e2) {
                        e2.printStackTrace();
                    }
                }
                ++size;
            }
        }
        else {
            Utils.sendMessage((CommandSender)player, String.valueOf(plugin.PREFFIX) + " &fDieser Warp existiert nicht!");
        }
        return true;
    }
}
