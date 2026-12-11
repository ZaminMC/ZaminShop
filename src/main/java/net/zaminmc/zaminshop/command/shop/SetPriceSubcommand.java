package net.zaminmc.zaminshop.command.shop;

import net.zaminmc.zaminshop.bootstrap.lifecycle.ReloadResult;
import net.zaminmc.zaminshop.bootstrap.lifecycle.ReloadScope;
import net.zaminmc.zaminshop.common.support.ZaminSubCommand;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopTransactionResult;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.feature.shop.loading.ShopConfigSource;
import net.zaminmc.zaminshop.util.ItemUtils;
import java.io.File;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

/**
 * Edits a shop item's prices in place from the held item, so owners tweak
 * prices in game instead of hand-editing category YAML. Writes the category
 * file and reloads the category scope.
 */
public class SetPriceSubcommand extends ZaminSubCommand {
   public SetPriceSubcommand() {
      this.aliases.add("setprice");
      this.aliases.add("price");
      this.correctUsage = "/zaminshop setprice <buy> [sell]";
      this.permission = "zaminshop.admin.setprice";
      this.senderMustBePlayer = true;
   }

   @Override
   public void execute() {
      if (this.args.length < 1 || this.args.length > 2) {
         this.sendCorrectUsage();
         return;
      }

      Double buyPrice = this.parsePrice(this.args[0], "buy");
      if (buyPrice == null) {
         return;
      }

      Double sellPrice = null;
      if (this.args.length == 2) {
         sellPrice = this.parsePrice(this.args[1], "sell");
         if (sellPrice == null) {
            return;
         }
      }

      ItemStack heldItem = net.zaminmc.zaminshop.util.InventoryUtils.getItemInPlayersMainHand(this.player);
      if (heldItem == null || heldItem.getType() == org.bukkit.Material.AIR) {
         this.msg("&cHold the shop item you want to reprice.");
         return;
      }

      ShopItem shopItem = this.main.getShopManager().findShopItemByItemStack(this.player, heldItem, true);
      if (shopItem == null) {
         this.msg("&cThat item is not part of any category. Hold an item that the shop sells.");
         return;
      }

      Shop shop = shopItem.getShop();
      String shopId = shop == null ? null : shop.getId();
      ShopConfigSource source = shopId == null ? null : this.main.getShopFileManager().getShopSource(shopId);
      if (source == null || source.getFile() == null || !source.getFile().isFile()) {
         this.msg("&cCould not locate the category file for &f" + shopId + "&c.");
         return;
      }

      File categoryFile = source.getFile();
      YamlConfiguration category = YamlConfiguration.loadConfiguration(categoryFile);
      String basePath = "items." + shopItem.getId();
      if (!category.isConfigurationSection(basePath)) {
         this.msg("&cCategory file does not contain item &f" + shopItem.getId() + "&c; nothing was changed.");
         return;
      }

      Double previousBuy = readOptionalPrice(category, basePath + ".buy-price");
      Double previousSell = readOptionalPrice(category, basePath + ".sell-price");
      category.set(basePath + ".buy-price", buyPrice);
      if (sellPrice != null) {
         category.set(basePath + ".sell-price", sellPrice);
      }

      try {
         category.save(categoryFile);
      } catch (Exception exception) {
         this.msg("&cCould not write " + categoryFile.getName() + ": " + exception.getMessage());
         return;
      }

      this.msg("&aUpdated &f" + ItemUtils.formatItemName(heldItem, this.player) + "&a in &f" + source.getShopId() + "&a:");
      this.msg("&7Buy: &f" + this.describe(previousBuy) + " &7> &f" + buyPrice);
      if (sellPrice != null) {
         this.msg("&7Sell: &f" + this.describe(previousSell) + " &7> &f" + sellPrice);
      }
      this.msg("&7Note: comments in " + categoryFile.getName() + " are not preserved by this edit.");

      String[] parts = source.getShopId().split(":", 2);
      ReloadResult result = parts.length == 2
         ? this.main.getLifecycle().reloadScoped(ReloadScope.category(parts[0], parts[1]))
         : this.main.getLifecycle().reloadFull(false);
      if (result == null || !result.isSuccess()) {
         this.msg("&eThe file was saved but the reload reported problems. Run /zaminshop check for details.");
      }
   }

   private Double parsePrice(String raw, String label) {
      double value;
      try {
         value = Double.parseDouble(raw.trim());
      } catch (NumberFormatException exception) {
         this.msg("&c" + label + " price must be a number, got '&f" + raw + "&c'.");
         return null;
      }

      if (!Double.isFinite(value) || value < 0.0D) {
         this.msg("&c" + label + " price must be zero or positive.");
         return null;
      }

      return value;
   }

   private static Double readOptionalPrice(YamlConfiguration category, String path) {
      if (!category.isSet(path)) {
         return null;
      }

      return category.getDouble(path);
   }

   private String describe(Double price) {
      return price == null ? "not set" : String.valueOf(price);
   }
}
