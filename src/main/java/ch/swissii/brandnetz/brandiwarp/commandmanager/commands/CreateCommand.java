package ch.swissii.brandnetz.brandiwarp.commandmanager.commands;

import ch.swissii.brandnetz.brandiwarp.Warps;
import ch.swissii.brandnetz.brandiwarp.main.Utils;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;

public class CreateCommand extends BaseCommand
{
    public CreateCommand() {
        this.name = "set";
        this.argLength = 1;
        this.bePlayer = true;
        this.usage = "{Warp}";
        this.permission = "warp.create";
    }

    @Override
    public boolean execute() {
        if (this.args.get(0) != null) {
            final String playerUuid = this.player.getUniqueId().toString();
            final ArrayList<Warps> warp = this.plugin.db.checkWarp(this.args.get(0));
            if (warp.size() > 0) {
                for (final Warps w : warp) {
                    if (w.getPlayerUUID().equals(playerUuid)) {
                        Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "Du hast bereits einen Warp mit diesem Namen!");
                        return true;
                    }
                }
            }
            final Location l = this.player.getLocation();
            final double[] loc = { l.getX(), l.getY(), l.getZ(), l.getYaw(), l.getPitch() };
            boolean isPublic = false;
            if (this.args.size() > 1) {
                if (this.player.hasPermission(String.valueOf(this.permission()) + "public")) {
                    if (this.args.get(1).equalsIgnoreCase("public") || this.args.get(1).equalsIgnoreCase("p")) {
                        Utils.sendMessage(this.sender, this.args.get(1));
                        isPublic = true;
                    }
                }
                else if (this.args.get(1).equalsIgnoreCase("private") || this.args.get(1).equalsIgnoreCase("p")) {
                    Utils.sendMessage(this.sender, this.args.get(1));
                    isPublic = false;
                }
            }
            final int maxPerPlayer = this.plugin.getSettings() == null || this.plugin.getSettings().getInt("warp.max_per_player") == null
                    ? 3 : this.plugin.getSettings().getInt("warp.max_per_player");
            final ArrayList<Warps> w2 = this.plugin.db.checkWarpByUUID(playerUuid, false);
            if (w2.size() > maxPerPlayer) {
                Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "&cMax an Warps erreicht!");
                return true;
            }
            if (!this.args.get(0).equalsIgnoreCase("c")) {
                highlightLandLocation(this.player.getLocation(), Effect.ANVIL_BREAK, 1, "", this.player.getLocation().getChunk());
                final Warps newWarp = new Warps(playerUuid, this.args.get(0), loc, l.getWorld().getName(), isPublic, null);
                newWarp.setPlayerName(this.player.getName());
                this.plugin.db.addTo(newWarp);
                Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "Du hast erfolgreich einen Warp erstellt {&6" + this.args.get(0) + "&f]");
            }
        }
        return true;
    }

    public static void highlightLandLocation(final Location loc, final Effect e, final int amt, final String status, final Chunk currChunk) {
        final Chunk chunk = currChunk;
        final ArrayList<Location> edgeBlocks = new ArrayList<Location>();
        for (int i = 0; i < 16; ++i) {
            for (int ii = -1; ii <= 30; ++ii) {
                edgeBlocks.add(chunk.getBlock(i, (int)loc.getY() + ii, 15).getLocation());
                edgeBlocks.add(chunk.getBlock(i, (int)loc.getY() + ii, 0).getLocation());
                edgeBlocks.add(chunk.getBlock(0, (int)loc.getY() + ii, i).getLocation());
                edgeBlocks.add(chunk.getBlock(15, (int)loc.getY() + ii, i).getLocation());
            }
        }
        for (final Location edgeBlock : edgeBlocks) {
            edgeBlock.setZ(edgeBlock.getBlockZ() + 0.5);
            edgeBlock.setX(edgeBlock.getBlockX() + 0.5);
            for (final Player pi : Bukkit.getServer().getOnlinePlayers()) {
                pi.getWorld().playEffect(edgeBlock, e, 0, 0);
            }
        }
    }
}
