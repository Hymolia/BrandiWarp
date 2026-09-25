package ch.swissii.brandnetz.brandiwarp.commandmanager.commands;

import ch.swissii.brandnetz.brandiwarp.more.WarpPlayer;
import org.bukkit.entity.Player;

public class WarpCommand extends BaseCommand
{
    public WarpCommand() {
        this.bePlayer = true;
        this.name = " ";
        this.argLength = 0;
        this.usage = "{Warp}";
        this.permission = "warp";
    }

    @Override
    public boolean execute() {
        this.player = (Player)this.sender;
        if (this.args.isEmpty()) {
            return true;
        }
        String targetArg = null;
        if (this.args.size() > 1) {
            targetArg = this.args.get(1);
        }
        final WarpPlayer warp = new WarpPlayer();
        warp.playerTo(this.args.get(0), this.player, this.plugin, targetArg);
        return true;
    }
}
