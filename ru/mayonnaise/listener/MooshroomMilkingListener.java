package ru.mayonnaise.listener;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.MushroomCow;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

public final class MooshroomMilkingListener implements Listener {
   private final Map<UUID, Integer> lastMilkedTick = new HashMap<>();

   @EventHandler(
      priority = EventPriority.NORMAL,
      ignoreCancelled = true
   )
   public void onInteractEntity(PlayerInteractEntityEvent event) {
      Player player = event.getPlayer();
      if (player.isSneaking()) {
         Entity clicked = event.getRightClicked();
         if (clicked instanceof MushroomCow cow && cow.isAdult()) {
            EquipmentSlot hand = event.getHand() != null ? event.getHand() : EquipmentSlot.HAND;
            PlayerInventory inventory = player.getInventory();
            ItemStack held = inventory.getItem(hand);

            if (!isShulkerBox(held)) {
               return;
            }

            int currentTick = Bukkit.getCurrentTick();
            Integer previousTick = this.lastMilkedTick.put(player.getUniqueId(), currentTick);
            if (previousTick != null && previousTick == currentTick) {
               return;
            }

            // Удаляем оригинальный шалкер (он исчезает)
            held.setAmount(0);

            // Выдаём ОДИН ПУСТОЙ шалкер (без содержимого)
            ItemStack emptyShulker = new ItemStack(held.getType(), 1);
            Map<Integer, ItemStack> leftovers = inventory.addItem(emptyShulker);

            for (ItemStack leftover : leftovers.values()) {
               player.getWorld().dropItemNaturally(player.getLocation(), leftover);
            }

            event.setCancelled(true);
            player.getWorld().playSound(cow.getLocation(), Sound.ENTITY_COW_MILK, 1.0F, 1.0F);
         }
      }
   }

   @EventHandler
   public void onQuit(PlayerQuitEvent event) {
      this.lastMilkedTick.remove(event.getPlayer().getUniqueId());
   }

   private static boolean isShulkerBox(ItemStack item) {
      return item != null && !item.isEmpty() && item.getType().name().endsWith("SHULKER_BOX");
   }
}
