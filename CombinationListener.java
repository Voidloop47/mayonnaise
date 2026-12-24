package ru.mayonnaise.listener;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import ru.mayonnaise.item.MayonnaiseItems;

public final class CombinationListener implements Listener {
   private static final double MERGE_RADIUS = (double)3.0F;
   private static final long CHECK_DELAY_TICKS = 2L;
   private static final int MAX_COMBINATIONS_PER_CHECK = 64;
   private static final int RESULT_PICKUP_DELAY_TICKS = 10;
   private final Plugin plugin;
   private final MayonnaiseItems items;
   private final Set<UUID> scheduled = new HashSet();

   public CombinationListener(Plugin plugin, MayonnaiseItems items) {
      this.plugin = plugin;
      this.items = items;
   }

   public void scanExistingItems() {
      for(World world : Bukkit.getWorlds()) {
         for(Item item : world.getEntitiesByClass(Item.class)) {
            ItemStack stack = item.getItemStack();
            if (this.items.isMayonnaise(stack) || this.items.isInvisibilityPotion(stack)) {
               this.scheduleCheck(item);
            }
         }
      }

   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void onItemSpawn(ItemSpawnEvent event) {
      Item item = event.getEntity();
      ItemStack stack = item.getItemStack();
      if (this.items.isMayonnaise(stack) || this.items.isInvisibilityPotion(stack)) {
         this.scheduleCheck(item);
      }

   }

   private void scheduleCheck(Item item) {
      UUID id = item.getUniqueId();
      if (this.scheduled.add(id)) {
         Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
            this.scheduled.remove(id);
            if (item.isValid()) {
               this.combineAround(item.getLocation());
            }
         }, 2L);
      }
   }

   private void combineAround(Location center) {
      World world = center.getWorld();
      if (world != null) {
         double radius = (double)3.0F;
         Collection<Entity> nearby = world.getNearbyEntities(center, radius, radius, radius);
         List<Item> mayonnaises = new ArrayList();
         List<Item> potions = new ArrayList();

         for(Entity entity : nearby) {
            if (entity instanceof Item) {
               Item item = (Item)entity;
               if (item.isValid()) {
                  ItemStack stack = item.getItemStack();
                  if (this.items.isMayonnaise(stack)) {
                     mayonnaises.add(item);
                  } else if (this.items.isInvisibilityPotion(stack)) {
                     potions.add(item);
                  }
               }
            }
         }

         if (!mayonnaises.isEmpty() && !potions.isEmpty()) {
            double maxDistanceSquared = radius * radius;
            int combinations = 0;
            Iterator var22 = mayonnaises.iterator();

            while(var22.hasNext()) {
               for(Item mayo = (Item)var22.next(); combinations < 64 && mayo.isValid() && this.items.isMayonnaise(mayo.getItemStack()); ++combinations) {
                  Item bestPotion = null;
                  double bestDistance = Double.MAX_VALUE;

                  for(Item potion : potions) {
                     if (potion.isValid() && this.items.isInvisibilityPotion(potion.getItemStack())) {
                        double distance = mayo.getLocation().distanceSquared(potion.getLocation());
                        if (distance <= maxDistanceSquared && distance < bestDistance) {
                           bestDistance = distance;
                           bestPotion = potion;
                        }
                     }
                  }

                  if (bestPotion == null) {
                     break;
                  }

                  this.combineOne(mayo, bestPotion);
               }

               if (combinations >= 64) {
                  break;
               }
            }

            if (combinations >= 64) {
               Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
                  if (center.getWorld() != null) {
                     this.combineAround(center);
                  }

               }, 1L);
            }

         }
      }
   }

   private void combineOne(Item mayo, Item potion) {
      Location mayoLocation = mayo.getLocation();
      Location potionLocation = potion.getLocation();
      World world = mayoLocation.getWorld();
      Location resultLocation = new Location(world, (mayoLocation.getX() + potionLocation.getX()) / (double)2.0F, (mayoLocation.getY() + potionLocation.getY()) / (double)2.0F + 0.15, (mayoLocation.getZ() + potionLocation.getZ()) / (double)2.0F);
      takeOne(mayo);
      takeOne(potion);
      Item result = world.dropItem(resultLocation, this.items.createSuperPotion());
      result.setVelocity(new Vector(0, 0, 0));
      result.setPickupDelay(10);
      world.playSound(resultLocation, Sound.BLOCK_BREWING_STAND_BREW, 1.0F, 1.2F);
      world.spawnParticle(Particle.WITCH, resultLocation, 12, 0.3, 0.3, 0.3, 0.02);
   }

   private static void takeOne(Item item) {
      ItemStack stack = item.getItemStack();
      if (stack.getAmount() <= 1) {
         item.remove();
      } else {
         stack.setAmount(stack.getAmount() - 1);
         item.setItemStack(stack);
      }
   }
}
