package ch.swissii.brandnetz.brandiwarp.commandmanager.commands;

import ch.swissii.brandnetz.brandiwarp.main.Utils;
import org.bukkit.entity.Player;

public class HelpCommand extends BaseCommand
{
    public HelpCommand() {
        this.name = "help";
        this.argLength = 0;
        this.bePlayer = true;
        this.usage = "<Warp name> <What to do>";
        this.permission = "warp.list";
    }

    @Override
    public boolean execute() {
        this.player = (Player)this.sender;
        if (this.player.hasPermission(String.valueOf(this.permission()) + "admin")) {
            Utils.sendMessage(this.sender, "&6-----------------------------------------------------");
            Utils.sendMessage(this.sender, "&6[BrandiWarp] &fHilfe für das Warp Plugin:");
            Utils.sendMessage(this.sender, "&b/w {Warp} -> &cTeleport zu einem Warp");
            Utils.sendMessage(this.sender, "&b/w mod {Warp} setpos -> &cändert den Standort von dem Warp");
            Utils.sendMessage(this.sender, "&b/w mod {Warp} freischalten -> &cStellt einen Warp auf öffentlich");
            Utils.sendMessage(this.sender, "&b/w mod {Warp} sperren -> &cSperrt einen Warp");
            Utils.sendMessage(this.sender, "&6-----------------------------------------------------");
        }
        return true;
    }
}
