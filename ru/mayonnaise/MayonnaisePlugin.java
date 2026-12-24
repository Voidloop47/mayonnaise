package ru.mayonnaise;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.java.JavaPlugin;
import ru.mayonnaise.item.MayonnaiseItems;
import ru.mayonnaise.listener.CombinationListener;
import ru.mayonnaise.listener.ConsumeListener;
import ru.mayonnaise.listener.MooshroomMilkingListener;
import ru.mayonnaise.superinvisibility.SuperInvisibilityManager;

public final class MayonnaisePlugin extends JavaPlugin implements Listener {
   private MayonnaiseItems items;
   private SuperInvisibilityManager superInvisibility;
   private NamespacedKey recipeKey;

   public void onEnable() {
      this.items = new MayonnaiseItems(this);
      this.recipeKey = new NamespacedKey(this, "mayonnaise");
      this.registerRecipe();
      this.superInvisibility = new SuperInvisibilityManager(this, this.items);
      CombinationListener combinationListener = new CombinationListener(this, this.items);
      this.getServer().getPluginManager().registerEvents(this, this);
      this.getServer().getPluginManager().registerEvents(this.superInvisibility, this);
      this.getServer().getPluginManager().registerEvents(new ConsumeListener(this.items, this.superInvisibility), this);
      this.getServer().getPluginManager().registerEvents(new MooshroomMilkingListener(), this);
      this.getServer().getPluginManager().registerEvents(combinationListener, this);
      this.superInvisibility.start();
      combinationListener.scanExistingItems();

      for(Player player : Bukkit.getOnlinePlayers()) {
         player.discoverRecipe(this.recipeKey);
      }

      this.getLogger().info("Mayonnaise enabled: recipe and listeners registered.");
   }

   public void onDisable() {
      if (this.superInvisibility != null) {
         this.superInvisibility.shutdown();
      }

      if (this.recipeKey != null) {
         Bukkit.removeRecipe(this.recipeKey);
      }

   }

   private void registerRecipe() {
      Bukkit.removeRecipe(this.recipeKey);
      ShapedRecipe recipe = new ShapedRecipe(this.recipeKey, this.items.createMayonnaise());
      recipe.shape(new String[]{"BBB", "BMB", "BBB"});
      recipe.setIngredient('B', Material.BONE_MEAL);
      recipe.setIngredient('M', RecipeChoice.exactChoice(ItemStack.of(Material.MILK_BUCKET), new ItemStack[0]));
      if (!Bukkit.addRecipe(recipe)) {
         this.getLogger().warning("Failed to register the mayonnaise crafting recipe!");
      }

   }

   @EventHandler
   public void onPlayerJoin(PlayerJoinEvent event) {
      if (this.recipeKey != null) {
         event.getPlayer().discoverRecipe(this.recipeKey);
      }

   }
}
