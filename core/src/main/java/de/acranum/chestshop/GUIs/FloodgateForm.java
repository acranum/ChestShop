package de.acranum.chestshop.GUIs;

import de.acranum.chestshop.ChestShop;
import de.acranum.chestshop.Util.ShopCreator;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.geysermc.cumulus.form.CustomForm;
import org.geysermc.floodgate.api.FloodgateApi;

// Formular zum Erstellen eines Shops für Bedrock-Spieler (über Floodgate)
public class FloodgateForm {

    public static boolean isBedrock(Player p) {
        if (!Bukkit.getPluginManager().isPluginEnabled("floodgate")) return false;
        try {
            return FloodgateApi.getInstance().isFloodgatePlayer(p.getUniqueId());
        } catch (Throwable t) {
            return false;
        }
    }

    public static void open(Player p) {
        Block sign = ShopCreator.getTargetSign(p);
        if (sign == null) {
            p.sendMessage(ShopCreator.msg("noSignTarget", "§cLook at a wall sign on a chest"));
            return;
        }
        ItemStack hand = p.getInventory().getItemInMainHand();
        if (hand == null || hand.getType() == Material.AIR) {
            p.sendMessage(de.acranum.chestshop.Util.lang.getMessage("noItem"));
            return;
        }
        final ItemStack item = hand.clone();
        boolean admin = p.hasPermission("chestshop.admincreate");

        CustomForm.Builder b = CustomForm.builder()
                .title(ShopCreator.msg("createGuiTitle", "Create Shop"))
                .label(item.getType().name())
                .input(ShopCreator.msg("guiPrice", "Price"), "10", "10")
                .dropdown(ShopCreator.msg("guiMode", "Type"), 0,
                        ShopCreator.msg("guiSell", "Shop sells items"),
                        ShopCreator.msg("guiBuy", "Shop buys items"))
                .input(ShopCreator.msg("guiAmount", "Amount"), "1", "1");
        if (admin) b.toggle(ShopCreator.msg("guiAdmin", "Admin shop"), false);

        b.validResultHandler(response -> {
            // index 0 = Label
            String priceText = response.asInput(1);
            int mode = response.asDropdown(2);
            String amountText = response.asInput(3);
            boolean adminShop = admin && response.asToggle(4);
            Bukkit.getScheduler().runTask(ChestShop.getInstance(), () -> {
                double price;
                int amount;
                try {
                    price = Double.parseDouble(priceText.trim().replace(",", "."));
                    amount = Integer.parseInt(amountText.trim());
                } catch (Exception ex) {
                    p.sendMessage(ShopCreator.msg("guiBadPrice", "§cInvalid price"));
                    return;
                }
                ItemStack now = p.getInventory().getItemInMainHand();
                if (now == null || !now.isSimilar(item)) {
                    p.sendMessage(ShopCreator.msg("guiItemChanged", "§cHold the same item in your hand"));
                    return;
                }
                ShopCreator.create(p, sign, now, price, mode == 1, amount, adminShop);
            });
        });
        FloodgateApi.getInstance().sendForm(p.getUniqueId(), b);
    }
}
