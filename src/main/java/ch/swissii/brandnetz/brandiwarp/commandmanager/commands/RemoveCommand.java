package ch.swissii.brandnetz.brandiwarp.commandmanager.commands;

import ch.swissii.brandnetz.brandiwarp.Warps;
import ch.swissii.brandnetz.brandiwarp.main.Utils;

import java.util.ArrayList;

public class RemoveCommand extends BaseCommand
{
    public RemoveCommand() {
        this.name = "remove:rem:delete:del";
        this.argLength = 1;
        this.bePlayer = false;
        this.usage = "{Warp}";
        this.permission = "warp.remove";
    }

    @Override
    public boolean execute() {
        final ArrayList<Warps> warp = this.plugin.db.checkWarp(this.args.get(0));
        if (warp.size() > 0) {
            for (final Warps w : warp) {
                if (w != null) {
                    boolean isAdmin = this.sender.hasPermission(String.valueOf(this.permission()) + "admin");
                    boolean isOwner = this.player != null && w.getPlayerUUID().equals(this.player.getUniqueId().toString());
                    if (isOwner || isAdmin) {
                        if (this.plugin.db.removeWarps(w)) {
                            Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "&fFolgender Warp: [&c" + w.getWarpName() + "&f] wurde erfolgreich gelöscht!");
                        }
                        else {
                            Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "&cOooooos... Da ist ein Fehler im System! Melde folgenden Code: 0x00012UEER");
                        }
                    }
                    else {
                        Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "&cDieser Warp gehört dir nicht!");
                    }
                }
                else {
                    Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "&cDieser Warp gibt es nicht!");
                }
            }
        }
        return true;
    }
}
