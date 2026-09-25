package ch.swissii.brandnetz.brandiwarp.commandmanager.commands;

import ch.swissii.brandnetz.brandiwarp.Warps;
import ch.swissii.brandnetz.brandiwarp.main.Utils;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.ArrayList;

public class ModifyCommand extends BaseCommand
{
    public ModifyCommand() {
        this.name = "mod";
        this.argLength = 1;
        this.bePlayer = true;
        this.usage = "{Warp} {Modus}";
        this.permission = "warp.modify";
    }

    @Override
    public boolean execute() {
        if (this.args.size() > 1) {
            final String playerUuid = this.player.getUniqueId().toString();
            final ArrayList<Warps> warp = this.plugin.db.checkWarp(this.args.get(0));
            if (warp.size() > 0) {
                for (final Warps w : warp) {
                    if (w != null) {
                        if (w.getPlayerUUID().equals(playerUuid) || this.player.hasPermission(String.valueOf(this.permission()) + "admin")) {
                            final Location l = this.player.getLocation();
                            if (this.args.get(1).equalsIgnoreCase("setpos")) {
                                w.setLocation(new double[] { l.getX(), l.getY(), l.getZ(), l.getYaw(), l.getPitch() });
                                w.setWorld(l.getWorld().getName());
                                if (this.plugin.db.updateWarp(w)) {
                                    Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "&fDu hast den Warp: [&c" + w.getWarpName() + "&f] erfolgreich verschoben!");
                                    return true;
                                }
                                Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "&cOooooos... Da ist ein Fehler im System! Melde folgenden Code: 0x000125EER");
                            }
                            else if (this.args.get(1).equalsIgnoreCase("freischalten")) {
                                if (this.player.isOp()) {
                                    w.setLocation(new double[] { l.getX(), l.getY(), l.getZ(), l.getYaw(), l.getPitch() });
                                    w.setWorld(l.getWorld().getName());
                                    if (this.plugin.db.freischaltenWarp(w)) {
                                        Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "&fDu hast den Warp: [&c" + w.getWarpName() + "&f] erfolgreich freigeschalten!");
                                        return true;
                                    }
                                    Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "&cOooooos... Da ist ein Fehler im System! Melde folgenden Code: 0x000125EER");
                                }
                                else {
                                    Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "&cKeinen Zugang zu diesem Command");
                                }
                            }
                            else if (this.args.get(1).equalsIgnoreCase("sperren")) {
                                if (this.player.isOp()) {
                                    w.setLocation(new double[] { l.getX(), l.getY(), l.getZ(), l.getYaw(), l.getPitch() });
                                    w.setWorld(l.getWorld().getName());
                                    if (this.plugin.db.sperrenWarp(w)) {
                                        Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "&fDu hast den Warp: [&c" + w.getWarpName() + "&f] erfolgreich gesperrt!");
                                        return true;
                                    }
                                    Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "&cOooooos... Da ist ein Fehler im System! Melde folgenden Code: 0x000125EER");
                                }
                                else {
                                    Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "&cKeinen Zugang zu diesem Command");
                                }
                            }
                            else if (this.args.get(1).equalsIgnoreCase("message")) {
                                String text = "";
                                for (final String arg : this.args) {
                                    text = String.valueOf(text) + arg + " ";
                                }
                                w.setLocation(new double[] { l.getX(), l.getY(), l.getZ(), l.getYaw(), l.getPitch() });
                                w.setWorld(l.getWorld().getName());
                                if (this.plugin.db.welcome_textWarp(w, text.replaceAll(String.valueOf(w.getWarpName()) + " " + this.args.get(1) + " ", ""))) {
                                    Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "&fDu hast den Warp: [&c" + w.getWarpName() + "&f] erfolgreich geändert!");
                                    return true;
                                }
                                Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "&cOooooos... Da ist ein Fehler im System! Melde folgenden Code: 0x000125EER");
                            }
                            else if (this.args.get(1).equalsIgnoreCase("setowner")) {
                                final OfflinePlayer target = this.plugin.getServer().getOfflinePlayer(this.args.get(2));
                                if (target.hasPlayedBefore()) {
                                    if (target.isOnline()) {
                                        final Player p = this.plugin.getServer().getPlayer(this.args.get(2));
                                        p.sendMessage(String.valueOf(this.plugin.PREFFIX) + this.sender.getName() + " hat: " + ChatColor.RED + w.getWarpName() + ChatColor.RESET + " auf deinen Namen überschrieben!");
                                    }
                                }
                                else {
                                    Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "&cSpieler war nie auf diesem Server!");
                                }
                                if (this.plugin.db.setOwner(w, target)) {
                                    Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "&fDu hast den Warp: [&c" + w.getWarpName() + "&f] erfolgreich geändert!");
                                    return true;
                                }
                                Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "&cOooooos... Da ist ein Fehler im System! Melde folgenden Code: 0x000125EER");
                            }
                        }
                        else {
                            Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "&cDir gehört dieser Warp nicht!");
                        }
                    }
                    else {
                        Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "&cDieser Warp existiert leider nicht!");
                    }
                }
            }
            else {
                Utils.sendMessage(this.sender, String.valueOf(this.plugin.PREFFIX) + "&cBitte benutze dafür: /w {Warpname} {Mode}!");
            }
        }
        else {
            Utils.sendMessageList(this.sender, this.help());
        }
        return true;
    }

    public String[] help() {
        final String[] ss = { String.valueOf(this.plugin.PREFFIX) + "&cBitte benutze dafür: /w {Warpname} {Mode}!" };
        return ss;
    }
}
