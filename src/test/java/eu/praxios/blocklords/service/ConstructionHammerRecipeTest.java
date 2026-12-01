package eu.praxios.blocklords.service;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.plugin.PluginMock;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConstructionHammerRecipeTest {
    private ServerMock server;
    private PluginMock plugin;
    private ConstructionHammerRecipe recipe;

    @BeforeEach
    void setup() {
        server = MockBukkit.mock();
        plugin = MockBukkit.createMockPlugin();
        recipe = new ConstructionHammerRecipe(plugin);
    }

    @AfterEach
    void close() {
        recipe.unregister();
        MockBukkit.unmock();
    }

    @Test
    void registersCheapUniversalGlowingStickRecipe() {
        recipe.register();
        recipe.register();

        ShapedRecipe registered = (ShapedRecipe) Bukkit.getRecipe(recipe.recipeKey());
        assertNotNull(registered);
        assertArrayEquals(new String[]{"CCC", " S ", " S "}, registered.getShape());
        assertTrue(registered.getChoiceMap().get('C').test(new ItemStack(Material.COBBLESTONE)));
        assertTrue(registered.getChoiceMap().get('S').test(new ItemStack(Material.STICK)));
        ItemStack result = registered.getResult();
        assertEquals(Material.STICK, result.getType());
        assertTrue(result.getItemMeta().hasEnchantmentGlintOverride());
        assertTrue(recipe.isHammer(result));
        assertTrue(recipe.isUniversal(result));
        assertEquals("*", recipe.binding(result));
        assertEquals(List.of("CCC", " S ", " S "), List.of(registered.getShape()));
    }

    @Test
    void protectsOnlyMarkedHammersAndRecognizesLegacyRods() {
        ItemStack universal = recipe.create();
        ItemStack legacy = new ItemStack(Material.BLAZE_ROD);
        var meta = legacy.getItemMeta();
        meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "construction_hammer"),
                PersistentDataType.STRING, "20");
        legacy.setItemMeta(meta);

        assertTrue(recipe.containsHammer(new ItemStack(Material.STICK), universal));
        assertTrue(recipe.containsHammer(legacy));
        assertFalse(recipe.isUniversal(legacy));
        assertEquals("20", recipe.binding(legacy));
        assertFalse(recipe.containsHammer(new ItemStack(Material.STICK), new ItemStack(Material.BLAZE_ROD)));
        assertFalse(recipe.containsHammer(null, new ItemStack(Material.COBBLESTONE)));
    }
}
