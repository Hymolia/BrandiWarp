package ch.swissii.brandnetz.brandiwarp.commandmanager.commands;

import ch.swissii.brandnetz.brandiwarp.BrandiWarp;
import ch.swissii.brandnetz.brandiwarp.main.Utils;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public abstract class BaseCommand
{
    private static final String PERMISSION_PREFIX = "brandiwarp.";

    public BrandiWarp plugin;
    public CommandSender sender;
    public String cmd;
    public String name;
    public List<String> args;
    public Player player;
    public int argLength;
    public String usage;
    public boolean bePlayer;
    public String usedCmd;
    public String permission;

    public BaseCommand() {
        this.args = new ArrayList<String>();
        this.argLength = 0;
        this.bePlayer = true;
    }

    public boolean run(final BrandiWarp plugin, final CommandSender sender, final String cmd, final String[] preArgs) {
        this.plugin = plugin;
        this.sender = sender;
        this.usedCmd = cmd;
        this.args.clear();
        for (final String arg : preArgs) {
            this.args.add(arg);
        }
        for (int i = 0; i < this.name.split(" ").length && i < this.args.size(); ++i) {
            this.args.remove(0);
        }
        if (this.argLength > this.args.size()) {
            this.sendUsage(preArgs);
            return true;
        }
        if (!(sender instanceof Player) && this.bePlayer) {
            return true;
        }
        if (sender instanceof Player) {
            this.player = (Player)sender;
        }
        return this.execute();
    }

    public abstract boolean execute();

    public void sendUsage(final String[] ar) {
        final StringBuilder builder = new StringBuilder();
        for (final String a : ar) {
            builder.append(String.valueOf(a) + " ");
        }
        Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "/" + this.usedCmd + " " + builder.toString() + this.usage);
    }

    public String permission() {
        return PERMISSION_PREFIX + this.permission;
    }
}
