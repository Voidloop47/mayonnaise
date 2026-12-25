package ru.mayonnaise.item;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Consumable;
import io.papermc.paper.datacomponent.item.PotionContents;
import io.papermc.paper.datacomponent.item.consumable.ItemUseAnimation;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;

public final class MayonnaiseItems {
   public static final String MAYONNAISE_ID = "mayonnaise";
   public static final String SUPER_POTION_ID = "super_invisibility_potion";
   public static final int MAYONNAISE_DURATION_TICKS = 1200;
   public static final int SUPER_POTION_DURATION_TICKS = 36000;
   private final NamespacedKey itemIdKey;

   public MayonnaiseItems(Plugin plugin) {
      this.itemIdKey = new NamespacedKey(plugin, "custom_item");
   }

   public ItemStack createMayonnaise() {
      ItemStack item = ItemStack.of(Material.MILK_BUCKET);
      ItemMeta meta = item.getItemMeta();
      meta.displayName(text("Майонез", NamedTextColor.GOLD));
      meta.lore(List.of(
         text("Выпейте, чтобы получить эффект «Ожирение»", NamedTextColor.GRAY),
         text("Ожирение (1:00):", NamedTextColor.YELLOW),
         text(" • Замедление II", NamedTextColor.RED),
         text(" • Сопротивление урона I", NamedTextColor.AQUA)
      ));
      meta.getPersistentDataContainer().set(this.itemIdKey, PersistentDataType.STRING, "mayonnaise");
      item.setItemMeta(meta);
      item.setData(
         DataComponentTypes.CONSUMABLE,
         (Consumable)Consumable.consumable()
            .consumeSeconds(1.6F)
            .animation(ItemUseAnimation.DRINK)
            .sound(Sound.ENTITY_GENERIC_DRINK)
            .hasConsumeParticles(false)
            .build()
      );
      return item;
   }

   public ItemStack createSuperPotion() {
      ItemStack item = ItemStack.of(Material.POTION);
      ItemMeta meta = item.getItemMeta();
      meta.displayName(text("Супер зелье невидимости", NamedTextColor.LIGHT_PURPLE));
      meta.lore(List.of(
         text("Длительность: 30 минут", NamedTextColor.GRAY),
         text(" • Невидимость", NamedTextColor.WHITE),
         text(" • Скорость I", NamedTextColor.AQUA),
         text(" • Прыгучесть I", NamedTextColor.GREEN),
         text("Полностью скрывает броню,", NamedTextColor.DARK_PURPLE),
         text("предметы в обеих руках и частицы", NamedTextColor.DARK_PURPLE)
      ));
      meta.setEnchantmentGlintOverride(true);
      meta.getPersistentDataContainer().set(this.itemIdKey, PersistentDataType.STRING, "super_invisibility_potion");
      item.setItemMeta(meta);
      item.setData(
         DataComponentTypes.POTION_CONTENTS,
         (PotionContents)PotionContents.potionContents().potion(PotionType.INVISIBILITY).build()
      );
      return item;
   }

   public boolean isMayonnaise(ItemStack item) {
      return this.hasId(item, "mayonnaise");
   }

   public boolean isSuperPotion(ItemStack item) {
      return this.hasId(item, "super_invisibility_potion");
   }

   public boolean isInvisibilityPotion(ItemStack item) {
      if (item != null && !item.isEmpty() && this.customId(item) == null) {
         Material type = item.getType();
         if (type != Material.POTION && type != Material.SPLASH_POTION && type != Material.LINGERING_POTION) {
            return false;
         } else {
            PotionContents contents = (PotionContents)item.getData(DataComponentTypes.POTION_CONTENTS);
            if (contents == null) {
               return false;
            } else {
               PotionType base = contents.potion();
               if (!PotionType.INVISIBILITY.equals(base) && !PotionType.LONG_INVISIBILITY.equals(base)) {
                  for (PotionEffect effect : contents.allEffects()) {
                     if (PotionEffectType.INVISIBILITY.equals(effect.getType())) {
                        return true;
                     }
                  }
                  return false;
               } else {
                  return true;
               }
            }
         }
      } else {
         return false;
      }
   }

   private boolean hasId(ItemStack item, String expected) {
      return expected.equals(this.customId(item));
   }

   private String customId(ItemStack item) {
      if (item != null && !item.isEmpty()) {
         ItemMeta meta = item.getItemMeta();
         return meta == null ? null : (String)meta.getPersistentDataContainer().get(this.itemIdKey, PersistentDataType.STRING);
      } else {
         return null;
      }
   }

   private static Component text(String value, NamedTextColor color) {
      return Component.text(value, color).decoration(TextDecoration.ITALIC, false);
   }
}
