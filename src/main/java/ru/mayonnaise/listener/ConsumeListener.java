package ru.mayonnaise.listener;

import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import ru.mayonnaise.item.MayonnaiseItems;
import ru.mayonnaise.superinvisibility.SuperInvisibilityManager;

public final class ConsumeListener implements Listener {
   private final MayonnaiseItems items;
   private final SuperInvisibilityManager superInvisibility;

   public ConsumeListener(MayonnaiseItems items, SuperInvisibilityManager superInvisibility) {
      this.items = items;
      this.superInvisibility = superInvisibility;
   }

   @EventHandler(
      priority = EventPriority.NORMAL,
      ignoreCancelled = true
   )
   public void onConsume(PlayerItemConsumeEvent event) {
      ItemStack consumed = event.getItem();
      if (this.items.isMayonnaise(consumed)) {
         event.setCancelled(true);
         Player player = event.getPlayer();
         consumeOne(player, handOf(event));
         this.applyObesity(player);
         player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PLAYER_BURP, 0.8F, 1.0F);
      } else if (this.items.isSuperPotion(consumed)) {
         event.setCancelled(true);
         Player player = event.getPlayer();
         consumeOne(player, handOf(event));
         this.applySuperInvisibility(player);
      }
   }

   private void applyObesity(Player player) {
      int duration = 1200;
      player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, duration, 1, false, true, true));
      player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, duration, 0, false, true, true));
   }

   private void applySuperInvisibility(Player player) {
      int duration = 36000; // 30 минут (можно Integer.MAX_VALUE для "вечного")

      // Невидимость С частицами (последний параметр true)
      player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, duration, 0, false, true, true));

      // Отравление I
      player.addPotionEffect(new PotionEffect(PotionEffectType.POISON, duration, 0, false, true, true));

      // Медлительность I
      player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, duration, 0, false, true, true));

      // Активация (удаляет броню благодаря правкам в SuperInvisibilityManager)
      this.superInvisibility.activate(player, duration);
   }

   @EventHandler(
      priority = EventPriority.NORMAL,
      ignoreCancelled = true
   )
   public void onInteractEntity(PlayerInteractEntityEvent event) {
      ItemStack item = event.getPlayer().getInventory().getItem(event.getHand());
      if (this.items.isMayonnaise(item)) {
         event.setCancelled(true);
      }
   }

   private static EquipmentSlot handOf(PlayerItemConsumeEvent event) {
      EquipmentSlot hand = event.getHand();
      return hand != null ? hand : EquipmentSlot.HAND;
   }

   private static void consumeOne(Player player, EquipmentSlot hand) {
      PlayerInventory inventory = player.getInventory();
      ItemStack stack = inventory.getItem(hand);
      if (stack != null && !stack.isEmpty()) {
         if (stack.getAmount() <= 1) {
            inventory.setItem(hand, ItemStack.empty());
         } else {
            stack.setAmount(stack.getAmount() - 1);
            inventory.setItem(hand, stack);
         }
      }
   }
}
