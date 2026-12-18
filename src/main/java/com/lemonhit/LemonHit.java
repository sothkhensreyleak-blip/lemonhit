package com.lemonhit;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class LemonHit extends JavaPlugin implements CommandExecutor, TabCompleter {

    @Override
    public void onEnable() {
        // Save default config.yml if it doesn't exist
        saveDefaultConfig();

        // Register command executor and tab completer
        if (getCommand("lemonhit") != null) {
            getCommand("lemonhit").setExecutor(this);
            getCommand("lemonhit").setTabCompleter(this);
        }

        getLogger().info("Lemon Hit has been enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("Lemon Hit has been disabled!");
    }

    private String color(String msg) {
        return ChatColor.translateAlternateColorCodes('&', msg);
    }

    private String getPrefix() {
        return color(getConfig().getString("prefix", "&e[Lemon Hit] &r"));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("lemonhit.admin")) {
            sender.sendMessage(getPrefix() + color(getConfig().getString("messages.no-permission", "&cNo permission.")));
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage(getPrefix() + color("&eUsage: /lemonhit <reload|add|remove|list> [name]"));
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "reload" -> {
                reloadConfig();
                sender.sendMessage(getPrefix() + color(getConfig().getString("messages.reloaded", "&aConfig reloaded!")));
                return true;
            }
            case "add" -> {
                if (args.length < 2) {
                    sender.sendMessage(getPrefix() + color("&cUsage: /lemonhit add <name>"));
                    return true;
                }
                String itemToAdd = args[1];
                List<String> items = new ArrayList<>(getConfig().getStringList("items"));
                if (items.contains(itemToAdd)) {
                    String msg = getConfig().getString("messages.already-exists", "&cAlready exists!").replace("%item%", itemToAdd);
                    sender.sendMessage(getPrefix() + color(msg));
                } else {
                    items.add(itemToAdd);
                    getConfig().set("items", items);
                    saveConfig();
                    String msg = getConfig().getString("messages.added", "&aAdded %item%!").replace("%item%", itemToAdd);
                    sender.sendMessage(getPrefix() + color(msg));
                }
                return true;
            }
            case "remove" -> {
                if (args.length < 2) {
                    sender.sendMessage(getPrefix() + color("&cUsage: /lemonhit remove <name>"));
                    return true;
                }
                String itemToRemove = args[1];
                List<String> items = new ArrayList<>(getConfig().getStringList("items"));
                if (items.remove(itemToRemove)) {
                    getConfig().set("items", items);
                    saveConfig();
                    String msg = getConfig().getString("messages.removed", "&aRemoved %item%!").replace("%item%", itemToRemove);
                    sender.sendMessage(getPrefix() + color(msg));
                } else {
                    String msg = getConfig().getString("messages.not-found", "&cNot found!").replace("%item%", itemToRemove);
                    sender.sendMessage(getPrefix() + color(msg));
                }
                return true;
            }
            case "list" -> {
                List<String> items = getConfig().getStringList("items");
                if (items.isEmpty()) {
                    sender.sendMessage(getPrefix() + color("&7The list is currently empty."));
                } else {
                    sender.sendMessage(getPrefix() + color("&eItems: &f" + String.join(", ", items)));
                }
                return true;
            }
            default -> {
                sender.sendMessage(getPrefix() + color("&cUnknown subcommand! Use: /lemonhit <reload|add|remove|list>"));
                return true;
            }
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("lemonhit.admin")) {
            return List.of();
        }
        if (args.length == 1) {
            return Arrays.asList("reload", "add", "remove", "list").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        } else if (args.length == 2 && args[0].equalsIgnoreCase("remove")) {
            return getConfig().getStringList("items").stream()
                    .filter(s -> s.toLowerCase().startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
        }
        return List.of();
    }
}
