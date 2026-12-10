package de.acranum.chestshop.commands;

import de.acranum.chestshop.ChestShop;
import de.acranum.chestshop.GUIs.InfoGUI;
import de.acranum.chestshop.GUIs.ShopSearchGUI;
import de.acranum.chestshop.Util.lang;
import de.acranum.chestshop.api.addon;
import de.acranum.chestshop.api.events.command.CommandEvent;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import java.util.*;

public class ChestShopCommand implements CommandExecutor, TabExecutor {

    ChestShop plugin = ChestShop.getPlugin(ChestShop.class);

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String s, String[] args) {

        CommandEvent commandEvent = new CommandEvent(commandSender, command, s, args);
        Bukkit.getPluginManager().callEvent(commandEvent);
        if (commandEvent.isCancelled()) {
            return true;
        }
        InfoGUI InfoGUI = new InfoGUI();
        if (!(commandSender instanceof Player)) {
            commandSender.sendMessage(Objects.requireNonNull(lang.getMessage("PlayerOnly")));
            return true;
        }
        Player player = (Player) commandSender;
        if (args.length > 0) {
            switch (args[0].toLowerCase()) {
                case "info":
                    InfoGUI.InfoGUI(commandSender);
                    return true;
                case "create":
                    create(player, args);
                    return true;
                case "gui":
                    if (Bukkit.getPluginManager().isPluginEnabled("floodgate") && de.acranum.chestshop.GUIs.FloodgateForm.isBedrock(player)) {
                        de.acranum.chestshop.GUIs.FloodgateForm.open(player);
                    } else player.sendMessage(lang.getMessage("guiOnlyBedrock"));
                    return true;
                case "search":
                    if (args.length > 1) search(args[1].toUpperCase(), player);
                    else player.sendMessage(lang.getMessage("noArr"));
                    return true;
                case "reload":
                    reload(player);
                    return true;
                case "cleanup":
                    cleanup(player);
                    return true;
            }
        } else player.sendMessage(lang.getMessage("noArr"));
        return false;
    }

    // /cs create <Preis> <sell|buy> [Menge]
    private void create(Player p, String[] args) {
        String usage = de.acranum.chestshop.Util.ShopCreator.msg("createUsage", "§cUsage: /cs create <price> <sell|buy> [amount]");
        if (args.length < 3 || args.length > 4) {
            p.sendMessage(usage);
            return;
        }
        double price;
        int amount = 1;
        try {
            price = Double.parseDouble(args[1].replace(",", "."));
            if (args.length == 4) amount = Integer.parseInt(args[3]);
        } catch (NumberFormatException e) {
            p.sendMessage(usage);
            return;
        }
        boolean buying;
        if (args[2].equalsIgnoreCase("buy")) buying = true;
        else if (args[2].equalsIgnoreCase("sell")) buying = false;
        else {
            p.sendMessage(usage);
            return;
        }
        de.acranum.chestshop.Util.ShopCreator.create(p, de.acranum.chestshop.Util.ShopCreator.getTargetSign(p), p.getInventory().getItemInMainHand(), price, buying, amount, false);
    }

    private void search(String mat, Player p) {
        if (mat != null) {
            List<String> shops = plugin.getShopconfig().SearchItemFromShopConfig(mat, 7);
            if (shops == null) {
                shops = new ArrayList<>();
            }
            new ShopSearchGUI().ShopSearch(p, shops, mat);
        }
    }
    private void reload(Player p) {
        if (p.isOp()) {
            addon.reloadAddons();
            p.sendMessage(lang.getMessage("reloadComplete"));
        } else p.sendMessage(lang.getMessage("noPermission"));
    }
    private void cleanup(Player p) {
        if (p.isOp()) {

            List<Location> locations = plugin.getShopconfig().getShops();
            int index = 0;

            for (Location loc : locations) {
                Block block = loc.getWorld().getBlockAt(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
                if (!(block.getState() instanceof Sign)) {
                    plugin.getShopconfig().removeShopFromPlayer(plugin.getShopconfig().getShop(loc).getOwner().getPlayer());
                    plugin.getShopconfig().RemoveShopFromShopConfig(loc);
                    p.sendMessage("Removed invalid Shop at: " + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + " (" + index + "/" + (locations.size()-1) + ")");
                }
                index++;
            }
            addon.reloadAddons();
            p.sendMessage(ChatColor.GREEN + "Success");
        } else p.sendMessage(lang.getMessage("noPermission"));
    }

    @Override
    public List<String> onTabComplete(CommandSender commandSender, Command command, String s, String[] args) {
        Player p = (Player) commandSender;
        final List<String> valdArguments = new ArrayList<>();
        if (args.length == 1) {
            if (p.isOp()) StringUtil.copyPartialMatches(args[0], Arrays.asList("info", "search", "create", "reload", "cleanup"), valdArguments);
            else StringUtil.copyPartialMatches(args[0], Arrays.asList("info", "search", "create"), valdArguments);

            return valdArguments;
        }
        if (args.length == 2 && args[0].toString().equals("search")) {
            ArrayList<String> list = new ArrayList<>();
            for (Material mat : Material.values()) {
                list.add(mat.toString().toLowerCase());
            }
            List<String> spcialItems = plugin.getItemconfig().AllSpecialItems();
            for (String str : spcialItems) {
                list.add(str.toLowerCase());
            }
            StringUtil.copyPartialMatches(args[1], list, valdArguments);
            return valdArguments;
        }

        if (args[0].equalsIgnoreCase("create")) {
            if (args.length == 2) return Arrays.asList("10", "100", "1000");
            if (args.length == 3) {
                StringUtil.copyPartialMatches(args[2], Arrays.asList("sell", "buy"), valdArguments);
                return valdArguments;
            }
            if (args.length == 4) return Arrays.asList("1", "16", "64");
        }

        return Arrays.asList("");
    }

}