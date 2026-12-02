package eu.praxios.blocklords.service;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public final class ConstructionHammerRecipe {
    private static final String UNIVERSAL = "*";
    private final NamespacedKey hammerKey;
    private final NamespacedKey recipeKey;

    public ConstructionHammerRecipe(JavaPlugin plugin) {
        hammerKey = new NamespacedKey(plugin, "construction_hammer");
        recipeKey = new NamespacedKey(plugin, "universal_construction_hammer");
    }

    public ItemStack create() {
        ItemStack hammer = new ItemStack(Material.STICK);
        ItemMeta meta = hammer.getItemMeta();
        meta.displayName(Component.text("Universeller Bauhammer", NamedTextColor.GOLD));
        meta.lore(List.of(
                Component.text("Rechtsklick: Baustelle direkt oder eindeutig bis 8 Blöcke fokussieren", NamedTextColor.GRAY),
                Component.text("Sneak+Rechtsklick: Builder pausieren oder fortsetzen", NamedTextColor.GRAY),
                Component.text("Material kommt aus der Baustellenkiste", NamedTextColor.GRAY),
                Component.text("Rezept: 2 Holzbretter + 1 Bruchstein + 2 Stöcke", NamedTextColor.GRAY)));
        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer().set(hammerKey, PersistentDataType.STRING, UNIVERSAL);
        hammer.setItemMeta(meta);
        return hammer;
    }

    public String binding(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(hammerKey, PersistentDataType.STRING);
    }

    public boolean isHammer(ItemStack item) {
        return binding(item) != null;
    }

    public boolean isUniversal(ItemStack item) {
        return UNIVERSAL.equals(binding(item));
    }

    public boolean containsHammer(ItemStack... items) {
        for (ItemStack item : items) {
            if (isHammer(item)) return true;
        }
        return false;
    }

    public void register() {
        if (Bukkit.getRecipe(recipeKey) != null) return;
        ShapedRecipe recipe = new ShapedRecipe(recipeKey, create());
        recipe.shape("WCW", " S ", " S ");
        recipe.setIngredient('W', Material.OAK_PLANKS);
        recipe.setIngredient('C', Material.COBBLESTONE);
        recipe.setIngredient('S', Material.STICK);
        if (!Bukkit.addRecipe(recipe)) throw new IllegalStateException("Bauhammer-Rezept konnte nicht registriert werden.");
    }

    public void unregister() {
        Bukkit.removeRecipe(recipeKey);
    }

    public void discover(Player player) {
        player.discoverRecipe(recipeKey);
    }

    public NamespacedKey recipeKey() {
        return recipeKey;
    }
}
