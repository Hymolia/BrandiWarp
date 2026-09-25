package ch.swissii.brandnetz.brandiwarp.main;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.HashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Utils
{
    public static void sendMessage(final CommandSender sender, final String message) {
        sendMessage(sender, message, new HashMap<String, String>());
    }

    public static void sendMessageList(final CommandSender sender, final String[] message) {
        for (final String s : message) {
            sendMessage(sender, s, new HashMap<String, String>());
        }
    }

    public static void sendMessage(final CommandSender sender, final String message, final HashMap<String, String> tokens) {
        sender.sendMessage(buildString(message, tokens));
    }

    public static void broadcastMessage(final String message) {
        broadcastMessage(message, new HashMap<String, String>());
    }

    public static void broadcastMessage(final String message, final HashMap<String, String> tokens) {
        Bukkit.getServer().broadcastMessage(buildString(message, tokens));
    }

    public static String buildString(final String message) {
        return buildString(message, new HashMap<String, String>());
    }

    public static String buildString(final String message, final HashMap<String, String> tokens) {
        final Pattern pattern = Pattern.compile("\\{(.+?)\\}");
        final Matcher matcher = pattern.matcher(message);
        final StringBuilder builder = new StringBuilder();
        int i = 0;
        while (matcher.find()) {
            String replacement = tokens.get(matcher.group(1));
            builder.append(message.substring(i, matcher.start()));
            if (replacement == null) {
                builder.append(matcher.group(0));
            }
            else {
                builder.append(replacement);
            }
            i = matcher.end();
        }
        builder.append(message.substring(i));
        return ChatColor.translateAlternateColorCodes('&', builder.toString());
    }

    public static String removeChar(final String message) {
        return ChatColor.stripColor(message);
    }
}
