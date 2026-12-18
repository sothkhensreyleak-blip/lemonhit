package com.lemonhit;

import net.md_5.bungee.api.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerCommandSendEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class LemonHit extends JavaPlugin implements CommandExecutor, TabCompleter, Listener {

    private static final Pattern GRADIENT_PATTERN =
            Pattern.compile("<gradient:(#[0-9a-fA-F]{6}):(#[0-9a-fA-F]{6})>(.*?)</gradient>", Pattern.DOTALL);
    private static final Pattern SMALLCAPS_TAG_PATTERN =
            Pattern.compile("<smallcaps>(.*?)</smallcaps>", Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
    private static final Pattern HEX_AMP_PATTERN =
            Pattern.compile("&#([0-9a-fA-F]{6})");

    private static final Map<Character, Character> SMALL_CAPS_MAP = Map.ofEntries(
            Map.entry('a', 'ᴀ'), Map.entry('b', 'ʙ'), Map.entry('c', 'ᴄ'), Map.entry('d', 'ᴅ'),
            Map.entry('e', 'ᴇ'), Map.entry('f', 'ꜰ'), Map.entry('g', 'ɢ'), Map.entry('h', 'ʜ'),
            Map.entry('i', 'ɪ'), Map.entry('j', 'ᴊ'), Map.entry('k', 'ᴋ'), Map.entry('l', 'ʟ'),
            Map.entry('m', 'ᴍ'), Map.entry('n', 'ɴ'), Map.entry('o', 'ᴏ'), Map.entry('p', 'ᴘ'),
            Map.entry('q', 'ǫ'), Map.entry('r', 'ʀ'), Map.entry('s', 'ꜱ'), Map.entry('t', 'ᴛ'),
            Map.entry('u', 'ᴜ'), Map.entry('v', 'ᴠ'), Map.entry('w', 'ᴡ'), Map.entry('x', 'x'),
            Map.entry('y', 'ʏ'), Map.entry('z', 'ᴢ')
    );

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getServer().getPluginManager().registerEvents(this, this);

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

    private String toSmallCaps(String input) {
        StringBuilder out = new StringBuilder(input.length());
        boolean inTag = false;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == '<') {
                inTag = true;
                out.append(c);
                continue;
            }
            if (c == '>') {
                inTag = false;
                out.append(c);
                continue;
            }
            if (inTag) {
                out.append(c);
                continue;
            }
            char lower = Character.toLowerCase(c);
            out.append(SMALL_CAPS_MAP.getOrDefault(lower, c));
        }
        return out.toString();
    }

    private String applyGradients(String text) {
        Matcher matcher = GRADIENT_PATTERN.matcher(text);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String startHex = matcher.group(1);
            String endHex = matcher.group(2);
            String content = matcher.group(3);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(gradientText(content, startHex, endHex)));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private String gradientText(String text, String startHex, String endHex) {
        int startRgb = Integer.parseInt(startHex.substring(1), 16);
        int endRgb = Integer.parseInt(endHex.substring(1), 16);

        int r1 = (startRgb >> 16) & 0xFF;
        int g1 = (startRgb >> 8) & 0xFF;
        int b1 = startRgb & 0xFF;

        int r2 = (endRgb >> 16) & 0xFF;
        int g2 = (endRgb >> 8) & 0xFF;
        int b2 = endRgb & 0xFF;

        List<Integer> codePoints = new ArrayList<>();
        text.codePoints().forEach(codePoints::add);
        int len = codePoints.size();
        if (len == 0) {
            return "";
        }

        StringBuilder out = new StringBuilder(text.length() * 4);
        for (int i = 0; i < len; i++) {
            float ratio = (len == 1) ? 0f : (float) i / (float) (len - 1);
            int r = Math.round(r1 + (r2 - r1) * ratio);
            int g = Math.round(g1 + (g2 - g1) * ratio);
            int b = Math.round(b1 + (b2 - b1) * ratio);
            String hex = String.format("#%02x%02x%02x", r, g, b);
            out.append(ChatColor.of(hex));
            out.appendCodePoint(codePoints.get(i));
        }
        return out.toString();
    }

    private String formatMessage(String raw) {
        String msg = raw;

        // Explicit <smallcaps>...</smallcaps> tags
        Matcher scMatcher = SMALLCAPS_TAG_PATTERN.matcher(msg);
        StringBuffer scBuf = new StringBuffer();
        while (scMatcher.find()) {
            scMatcher.appendReplacement(scBuf, Matcher.quoteReplacement(toSmallCaps(scMatcher.group(1))));
        }
        scMatcher.appendTail(scBuf);
        msg = scBuf.toString();

        // Optional global small caps mode
        if (getConfig().getBoolean("small-caps-enabled", true) && !msg.contains("<nosmallcaps>")) {
            msg = toSmallCaps(msg);
        }
        msg = msg.replace("<nosmallcaps>", "");

        // RGB Gradients
        msg = applyGradients(msg);

        // &#RRGGBB hex codes
        Matcher hexMatcher = HEX_AMP_PATTERN.matcher(msg);
        StringBuffer hexBuf = new StringBuffer();
        while (hexMatcher.find()) {
            hexMatcher.appendReplacement(hexBuf, Matcher.quoteReplacement(ChatColor.of("#" + hexMatcher.group(1)).toString()));
        }
        hexMatcher.appendTail(hexBuf);
        msg = hexBuf.toString();

        // Legacy & codes
        return ChatColor.translateAlternateColorCodes('&', msg);
    }

    private String getPrefix() {
        return formatMessage(getConfig().getString("prefix", "<gradient:#FFAA00:#FFEE00><smallcaps>lemon hit</smallcaps></gradient> &8| &r"));
    }

    private String normalizeCommand(String raw) {
        String trimmed = raw.trim().toLowerCase(Locale.ROOT);
        if (trimmed.startsWith("/")) {
            trimmed = trimmed.substring(1);
        }
        int spaceIdx = trimmed.indexOf(' ');
        if (spaceIdx >= 0) {
            trimmed = trimmed.substring(0, spaceIdx);
        }
        int colonIdx = trimmed.indexOf(':');
        if (colonIdx >= 0 && colonIdx + 1 < trimmed.length()) {
            trimmed = trimmed.substring(colonIdx + 1);
        }
        return trimmed;
    }

    private boolean isBlocked(String commandLabel) {
        String normalized = normalizeCommand(commandLabel);
        if (normalized.isEmpty()) {
            return false;
        }
        List<String> blocked = getConfig().getStringList("blocked-commands").stream()
                .map(this::normalizeCommand)
                .toList();
        return blocked.contains(normalized);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        if (player.hasPermission("lemonhit.bypass")) {
            return;
        }

        String cmdName = normalizeCommand(event.getMessage());
        if (isBlocked(cmdName)) {
            event.setCancelled(true);
            String msg = getConfig().getString("messages.blocked-command", "&c<smallcaps>you cannot use</smallcaps> &f/%command%")
                    .replace("%command%", cmdName);
            player.sendMessage(getPrefix() + formatMessage(msg));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCommandSend(PlayerCommandSendEvent event) {
        if (!getConfig().getBoolean("hide-from-tab", true)) {
            return;
        }
        Player player = event.getPlayer();
        if (player.hasPermission("lemonhit.bypass")) {
            return;
        }

        event.getCommands().removeIf(this::isBlocked);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("lemonhit.admin")) {
            sender.sendMessage(getPrefix() + formatMessage(getConfig().getString("messages.no-permission", "&cNo permission.")));
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage(getPrefix() + formatMessage("&e/lemonhit <reload|add|remove|list> [command]"));
            return true;
        }

        String subCommand = args[0].toLowerCase(Locale.ROOT);

        switch (subCommand) {
            case "reload" -> {
                reloadConfig();
                sender.sendMessage(getPrefix() + formatMessage(getConfig().getString("messages.reloaded", "&aReloaded!")));
                return true;
            }
            case "add" -> {
                if (args.length < 2) {
                    sender.sendMessage(getPrefix() + formatMessage("&c/lemonhit add <command>"));
                    return true;
                }
                String cmdToAdd = normalizeCommand(args[1]);
                List<String> blocked = new ArrayList<>(getConfig().getStringList("blocked-commands"));
                if (blocked.stream().map(this::normalizeCommand).anyMatch(c -> c.equals(cmdToAdd))) {
                    String msg = getConfig().getString("messages.already-exists", "&cAlready blocked!")
                            .replace("%command%", cmdToAdd);
                    sender.sendMessage(getPrefix() + formatMessage(msg));
                } else {
                    blocked.add(cmdToAdd);
                    getConfig().set("blocked-commands", blocked);
                    saveConfig();
                    String msg = getConfig().getString("messages.added", "&aAdded /%command%!")
                            .replace("%command%", cmdToAdd);
                    sender.sendMessage(getPrefix() + formatMessage(msg));
                }
                return true;
            }
            case "remove" -> {
                if (args.length < 2) {
                    sender.sendMessage(getPrefix() + formatMessage("&c/lemonhit remove <command>"));
                    return true;
                }
                String cmdToRemove = normalizeCommand(args[1]);
                List<String> blocked = new ArrayList<>(getConfig().getStringList("blocked-commands"));
                boolean removed = blocked.removeIf(c -> normalizeCommand(c).equals(cmdToRemove));
                if (removed) {
                    getConfig().set("blocked-commands", blocked);
                    saveConfig();
                    String msg = getConfig().getString("messages.removed", "&aRemoved /%command%!")
                            .replace("%command%", cmdToRemove);
                    sender.sendMessage(getPrefix() + formatMessage(msg));
                } else {
                    String msg = getConfig().getString("messages.not-found", "&cNot found!")
                            .replace("%command%", cmdToRemove);
                    sender.sendMessage(getPrefix() + formatMessage(msg));
                }
                return true;
            }
            case "list" -> {
                List<String> blocked = getConfig().getStringList("blocked-commands");
                if (blocked.isEmpty()) {
                    sender.sendMessage(getPrefix() + formatMessage("&7No blocked commands."));
                } else {
                    sender.sendMessage(getPrefix() + formatMessage("&cBlocked: &f" + String.join(", ", blocked)));
                }
                return true;
            }
            default -> {
                sender.sendMessage(getPrefix() + formatMessage("&cUse: /lemonhit <reload|add|remove|list>"));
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
                    .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .collect(Collectors.toList());
        } else if (args.length == 2 && args[0].equalsIgnoreCase("remove")) {
            return getConfig().getStringList("blocked-commands").stream()
                    .filter(s -> s.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT)))
                    .collect(Collectors.toList());
        }
        return List.of();
    }
}
