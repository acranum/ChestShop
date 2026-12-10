package de.acranum.chestshop.Util;

import de.acranum.chestshop.ChestShop;
import de.acranum.chestshop.api.events.PostShopCreateEvent;
import de.acranum.chestshop.api.events.ShopCreateEvent;
import de.acranum.chestshop.api.events.ShopDestroyEvent;
import de.acranum.chestshop.api.shop.DestroyReason;
import de.acranum.chestshop.api.shop.Shop;
import de.acranum.chestshop.api.shop.ShopType;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Sign;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class ShopCreator {

    // Nachricht aus der Sprachdatei, sonst Standardtext (alte Sprachdateien kennen neue Keys nicht)
    public static String msg(String key, String fallback) {
        String m = lang.getMessage(key);
        return m == null ? fallback : m;
    }

    public static Block getTargetSign(Player p) {
        Block b = p.getTargetBlockExact(6);
        if (b == null || !b.getType().toString().endsWith("_WALL_SIGN")) return null;
        return b;
    }

    public static boolean create(Player p, Block signBlock, ItemStack hand, double price, boolean buying, int amount, boolean admin) {
        ChestShop plugin = ChestShop.getInstance();
        if (signBlock == null || !signBlock.getType().toString().endsWith("_WALL_SIGN")) {
            p.sendMessage(msg("noSignTarget", "§cLook at a wall sign on a chest"));
            return false;
        }
        if (admin ? !p.hasPermission("chestshop.admincreate") : !p.hasPermission("chestshop.create")) {
            p.sendMessage(lang.getMessage("noPermission"));
            return false;
        }
        if (hand == null || hand.getType() == Material.AIR) {
            p.sendMessage(lang.getMessage("noItem"));
            return false;
        }
        if (price < 0 || Double.isNaN(price) || Double.isInfinite(price) || amount < 1) {
            p.sendMessage(msg("guiBadPrice", "§cInvalid price"));
            return false;
        }
        if (plugin.getDefaultConfig().getBlackWorlds().contains(p.getWorld().getName())) {
            p.sendMessage(lang.getMessage("FalseWorld"));
            return false;
        }
        if (plugin.getDefaultConfig().getBlacklistedItems().contains(hand.getType())) {
            p.sendMessage(lang.getMessage("ItemBlacklist"));
            return false;
        }
        Block chestBlock = signBlock.getRelative(((org.bukkit.block.data.type.WallSign) signBlock.getBlockData()).getFacing().getOppositeFace());
        if (!admin && chestBlock.getType() != Material.CHEST && chestBlock.getType() != Material.TRAPPED_CHEST) {
            p.sendMessage(lang.getMessage("noChestBehindSign"));
            return false;
        }

        // bestehenden Shop nur als Besitzer oder Admin ersetzen
        Shop existing = plugin.getShopconfig().getShop(signBlock.getLocation());
        boolean replacing = existing != null;
        if (replacing) {
            Sign old = (Sign) signBlock.getState();
            if (!p.getName().equals(old.getLine(2)) && !p.hasPermission("chestshop.admincreate")) {
                p.sendMessage(lang.getMessage("noPermission"));
                return false;
            }
            ShopDestroyEvent destroy = new ShopDestroyEvent(existing, p, DestroyReason.EDIT);
            Bukkit.getPluginManager().callEvent(destroy);
            if (destroy.isCancelled()) return false;
            plugin.getShopconfig().RemoveShopFromShopConfig(signBlock.getLocation());
            if (existing.getShopType() != ShopType.ADMIN_SHOP) plugin.getShopconfig().removeShopFromPlayer(p);
        }
        if (!admin && !replacing && plugin.getShopconfig().getShopsFromPlayer(p) >= util.getMaxShops(p) && util.getMaxShops(p) != -1) {
            p.sendMessage(lang.getMessage("maxShops").replace("<amount>", String.valueOf(util.getMaxShops(p))));
            return false;
        }

        ItemStack item = hand.clone();
        item.setAmount(1);
        String itemName;
        if (item.hasItemMeta()) {
            String found = plugin.getItemconfig().searchForItemStack(item);
            if (found != null) {
                itemName = found;
            } else {
                plugin.getItemconfig().addCurrentID(item);
                itemName = item.getType() + "#" + plugin.getItemconfig().getCurrentID();
            }
        } else {
            itemName = item.getType().toString();
        }

        String num = price == Math.floor(price) ? String.valueOf((long) price) : String.valueOf(price);
        String priceStr = num + lang.getMessage("$") + (buying ? " (Buying)" : "");
        ShopType type = admin ? ShopType.ADMIN_SHOP : ShopType.SHOP;
        OfflinePlayer owner = admin ? null : Bukkit.getOfflinePlayer(p.getUniqueId());

        Shop shop = new Shop(signBlock, type, priceStr, owner, item, amount);
        ShopCreateEvent createEvent = new ShopCreateEvent(shop, p);
        Bukkit.getPluginManager().callEvent(createEvent);
        if (createEvent.isCancelled()) return false;

        Sign sign = (Sign) signBlock.getState();
        if (admin) {
            sign.setLine(0, lang.getMessage("AdminSignTitle"));
            sign.setLine(1, priceStr);
            sign.setLine(2, amount + "x §r");
            sign.setLine(3, itemName);
        } else {
            sign.setLine(0, lang.getMessage("SignTitle"));
            sign.setLine(1, priceStr);
            sign.setLine(2, p.getName());
            sign.setLine(3, amount + "x " + itemName);
        }
        sign.update();

        plugin.getShopconfig().AddShopToShopConfig(shop, itemName);
        if (!buying) {
            p.sendMessage(lang.getMessage("ShopCreateSells").replace("<item>", itemName).replace("<price>", priceStr));
        } else {
            p.sendMessage(lang.getMessage("ShopCreateBuys").replace("<item>", itemName).replace("<price>", priceStr).replace(" (Buying)", ""));
        }
        p.playSound(p.getLocation(), "block.amethyst_block.place", 1.0f, 1.0f);
        if (!admin) plugin.getShopconfig().addShopToPlayer(p);

        Bukkit.getPluginManager().callEvent(new PostShopCreateEvent(shop, p));
        return true;
    }
}
