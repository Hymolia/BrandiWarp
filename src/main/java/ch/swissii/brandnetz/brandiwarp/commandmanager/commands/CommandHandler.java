package ch.swissii.brandnetz.brandiwarp.commandmanager.commands;

import ch.swissii.brandnetz.brandiwarp.BrandiWarp;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CommandHandler implements CommandExecutor, TabCompleter
{
    private final BrandiWarp plugin;

    public CommandHandler(final BrandiWarp plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(final CommandSender sender, final Command cmd, final String commandLabel, final String[] args) {
        final BaseCommand[] array = this.plugin.getCommands().toArray(new BaseCommand[0]);
        final int length = array.length;
        int j = 0;
    Label_0217:
        while (j < length) {
            final BaseCommand command = array[j];
            String[] cmds = null;
            int cmdl = 0;
            int argl = 0;
            if (args.length > 0) {
                cmds = command.name.split(" ");
                cmdl = cmds.length;
                argl = args.length;
            }
            else {
                cmdl = 0;
                argl = 1;
            }
            for (int i = 0; i < cmdl; ++i) {
                if (cmds[i].contains(":")) {
                    final String[] c = cmds[i].split(":");
                    for (final String cm : c) {
                        if (cm.equalsIgnoreCase(args[i])) {
                            cmds[i] = cm;
                        }
                    }
                }
                if (i >= argl || !cmds[i].equalsIgnoreCase(args[i])) {
                    ++j;
                    continue Label_0217;
                }
            }
            return command.run(this.plugin, sender, commandLabel, args);
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(final CommandSender sender, final Command cmd, final String alias, final String[] args) {
        if (!cmd.getName().equalsIgnoreCase("warp") || args.length != 1) return List.of();
        final String prefix = args[0].toLowerCase(Locale.ROOT);
        final List<String> options = new ArrayList<>();
        for (BaseCommand command : plugin.getCommands()) {
            if (!sender.hasPermission(command.permission())) continue;
            String root = command.name.trim().split("\\s+")[0];
            if (root.isBlank()) continue;
            for (String aliasName : root.split(":")) options.add(aliasName);
        }
        return options.stream().filter(option -> option.toLowerCase(Locale.ROOT).startsWith(prefix))
                .distinct().sorted().toList();
    }
}
