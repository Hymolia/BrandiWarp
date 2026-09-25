// 
// Decompiled by Procyon v0.5.36
// 

package ch.swissii.brandnetz.brandiwarp.more;

import ch.swissii.brandnetz.brandiwarp.BrandiWarp;
import ch.swissii.brandnetz.brandiwarp.Warps;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;

public class getWarps
{
    protected static BrandiWarp plugin;

    public getWarps(final BrandiWarp plugin) {
        getWarps.plugin = plugin;
    }

    public static HashMap<Integer, ArrayList<Warps>> getWarItemPos(final Player player) {
        final HashMap<Integer, ArrayList<Warps>> wa = new HashMap<Integer, ArrayList<Warps>>();
        wa.clear();
        final ArrayList<Warps> wap = new ArrayList<Warps>();
        wap.clear();
        int i = 0;
        int page = 0;
        int p = 0;
        final String playerUuid = player.getUniqueId().toString();
        if (getWarps.plugin.db.checkWarpByUUID(playerUuid, true).size() > 0) {
            for (final Warps w : getWarps.plugin.db.checkWarpByUUID(playerUuid, true)) {
                wap.add(w);
                if (i > 25 || p == getWarps.plugin.db.checkWarpByUUID(playerUuid, true).size() - 1) {
                    ++page;
                    final ArrayList<Warps> test = new ArrayList<Warps>();
                    test.addAll(wap);
                    wa.put(page, test);
                    wap.clear();
                    i = 0;
                }
                ++i;
                ++p;
            }
        }
        return wa;
    }
}
