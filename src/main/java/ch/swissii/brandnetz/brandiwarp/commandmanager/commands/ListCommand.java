package ch.swissii.brandnetz.brandiwarp.commandmanager.commands;

import ch.swissii.brandnetz.brandiwarp.Warps;
import ch.swissii.brandnetz.brandiwarp.main.Utils;

import java.util.ArrayList;

public class ListCommand extends BaseCommand
{
    public ListCommand() {
        this.name = "list:l";
        this.argLength = 0;
        this.bePlayer = true;
        this.usage = "{Warp} <What to do>";
        this.permission = "warp.list";
    }

    @Override
    public boolean execute() {
        final String playerUuid = this.player.getUniqueId().toString();
        final ArrayList<Warps> w = this.plugin.db.checkWarpByUUID(playerUuid, true);
        if (w.size() > 0) {
            final StringBuilder builder = new StringBuilder();
            for (final Warps warp : w) {
                if (warp.getPlayerUUID().equals(playerUuid) || this.player.hasPermission(String.valueOf(this.permission()) + "admin")) {
                    builder.append(String.valueOf(warp.getWarpName()) + ", ");
                }
            }
            Utils.sendMessage(this.sender, "&6-----------------------------------------------------");
            if (builder.length() >= 2) {
                builder.setLength(builder.length() - 2);
            }
            Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "Warp Liste:");
            Utils.sendMessage(this.sender, "&b" + builder.toString());
            Utils.sendMessage(this.sender, "&6-----------------------------------------------------");
        }
        return true;
    }
}
