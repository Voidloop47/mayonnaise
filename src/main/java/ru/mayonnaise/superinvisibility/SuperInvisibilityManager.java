package ru.mayonnaise.superinvisibility;

import io.papermc.paper.event.entity.EntityEquipmentChangedEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import ru.mayonnaise.item.MayonnaiseItems;

public final class SuperInvisibilityManager implements Listener {
   private static final EnumSet<EquipmentSlot> HIDDEN_SLOTS = EnumSet.of(
      EquipmentSlot.HAND, EquipmentSlot.OFF_HAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
   );
   private static final long REFRESH_PERIOD_TICKS = 10L;
   private final Plugin plugin;
   private final NamespacedKey activeKey;
   private final Map<UUID, Long> activeUntilTick = new HashMap<>();
   private final Map<EquipmentSlot, ItemStack> hiddenEquipment = emptyEquipment();
   private BukkitTask refreshTask;

   public SuperInvisibilityManager(Plugin plugin, MayonnaiseItems items) {
      this.plugin = plugin;
      this.activeKey = new NamespacedKey(plugin, "super_invisibility_active");
   }

   public void start() {
      for (Player player : Bukkit.getOnlinePlayers()) {
         this.resume(player);
      }

      this.refreshTask = Bukkit.getScheduler().runTaskTimer(this.plugin, this::refresh, 20L, 10L);
   }

   public void shutdown() {
      if (this.refreshTask != null) {
         this.refreshTask.cancel();
         this.refreshTask = null;
      }

      for (UUID id : new ArrayList<>(this.activeUntilTick.keySet())) {
         Player player = Bukkit.getPlayer(id);
         if (player != null) {
            this.restoreToViewers(player);
         }
      }

      this.activeUntilTick.clear();
   }

   public void activate(Player player, int durationTicks) {
      player.getPersistentDataContainer().set(this.activeKey, PersistentDataType.BYTE, (byte)1);
      this.activeUntilTick.put(player.getUniqueId(), (long)Bukkit.getCurrentTick() + durationTicks);
      this.hideFromViewers(player);
   }

   private void resume(Player player) {
      if (player.getPersistentDataContainer().has(this.activeKey, PersistentDataType.BYTE)) {
         PotionEffect invisibility = player.getPotionEffect(PotionEffectType.INVISIBILITY);
         if (invisibility == null) {
            this.removeActiveTag(player);
         } else {
            this.activeUntilTick.put(player.getUniqueId(), (long)Bukkit.getCurrentTick() + invisibility.getDuration());
            this.hideFromViewers(player);
         }
      }
   }

   private void refresh() {
      int now = Bukkit.getCurrentTick();
      Iterator<Entry<UUID, Long>> iterator = this.activeUntilTick.entrySet().iterator();

      while (iterator.hasNext()) {
         Entry<UUID, Long> entry = iterator.next();
         Player player = Bukkit.getPlayer(entry.getKey());
         if (player != null && player.isOnline()) {
            boolean expired = now >= entry.getValue();
            boolean lostInvisibility = player.getPotionEffect(PotionEffectType.INVISIBILITY) == null;
            if (!expired && !lostInvisibility) {
               this.hideFromViewers(player);
            } else {
               iterator.remove();
               this.removeActiveTag(player);
               this.restoreToViewers(player);
            }
         } else {
            iterator.remove();
         }
      }
   }

   private void removeActiveTag(Player player) {
      player.getPersistentDataContainer().remove(this.activeKey);
   }

   private void hideFromViewers(Player target) {
      // Вместо скрытия брони от зрителей — физически удаляем её из инвентаря игрока
      PlayerInventory inv = target.getInventory();
      for (EquipmentSlot slot : HIDDEN_SLOTS) {
         if (slot == EquipmentSlot.HAND || slot == EquipmentSlot.OFF_HAND) continue;
         ItemStack item = inv.getItem(slot);
         if (item != null && !item.isEmpty()) {
            inv.setItem(slot, null); // Удаляем предмет
         }
      }
   }

   private void restoreToViewers(Player target) {
      Map<EquipmentSlot, ItemStack> actualEquipment = new EnumMap<>(EquipmentSlot.class);
      PlayerInventory inventory = target.getInventory();

      for (EquipmentSlot slot : HIDDEN_SLOTS) {
         ItemStack item = inventory.getItem(slot);
         actualEquipment.put(slot, item != null && !item.isEmpty() ? item : null);
      }

      for (Player viewer : target.getWorld().getPlayers()) {
         if (!viewer.getUniqueId().equals(target.getUniqueId())) {
            viewer.sendEquipmentChange(target, actualEquipment);
         }
      }
   }

   private void hideTrackedFrom(Player viewer) {
      for (UUID id : this.activeUntilTick.keySet()) {
         Player target = Bukkit.getPlayer(id);
         if (target != null && !target.getUniqueId().equals(viewer.getUniqueId()) && target.getWorld().equals(viewer.getWorld())) {
            viewer.sendEquipmentChange(target, this.hiddenEquipment);
         }
      }
   }

   private static Map<EquipmentSlot, ItemStack> emptyEquipment() {
      EnumMap<EquipmentSlot, ItemStack> map = new EnumMap<>(EquipmentSlot.class);

      for (EquipmentSlot slot : HIDDEN_SLOTS) {
         map.put(slot, null);
      }

      return Collections.unmodifiableMap(map);
   }

   @EventHandler
   public void onJoin(PlayerJoinEvent event) {
      Player player = event.getPlayer();
      this.resume(player);
      this.hideTrackedFrom(player);
   }

   @EventHandler
   public void onQuit(PlayerQuitEvent event) {
      this.activeUntilTick.remove(event.getPlayer().getUniqueId());
   }

   @EventHandler
   public void onDeath(PlayerDeathEvent event) {
      Player player = event.getPlayer();
      if (this.activeUntilTick.remove(player.getUniqueId()) != null) {
         this.removeActiveTag(player);
         this.restoreToViewers(player);
      }
   }

   @EventHandler
   public void onChangedWorld(PlayerChangedWorldEvent event) {
      Player changed = event.getPlayer();
      if (this.activeUntilTick.containsKey(changed.getUniqueId())) {
         this.hideFromViewers(changed);
      }

      this.hideTrackedFrom(changed);
   }

   @EventHandler
   public void onEquipmentChanged(EntityEquipmentChangedEvent event) {
      if (event.getEntity() instanceof Player player && this.activeUntilTick.containsKey(player.getUniqueId())) {
         this.hideFromViewers(player);
      }
   }
}
