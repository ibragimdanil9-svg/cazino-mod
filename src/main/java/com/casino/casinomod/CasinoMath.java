package com.casino.casinomod;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;

public class CasinoMath {
    // Заданные вручную цены популярных предметов в условных очках
    private static final Map<Item, Double> CUSTOM_VALUES = new HashMap<>();

    static {
        CUSTOM_VALUES.put(Items.DIRT, 0.5);
        CUSTOM_VALUES.put(Items.COBBLESTONE, 0.8);
        CUSTOM_VALUES.put(Items.COAL, 3.0);
        CUSTOM_VALUES.put(Items.COPPER_INGOT, 4.0);
        CUSTOM_VALUES.put(Items.IRON_INGOT, 10.0);
        CUSTOM_VALUES.put(Items.LAPIS_LAZULI, 8.0);
        CUSTOM_VALUES.put(Items.REDSTONE, 6.0);
        CUSTOM_VALUES.put(Items.GOLD_INGOT, 22.0);
        CUSTOM_VALUES.put(Items.EMERALD, 35.0);
        CUSTOM_VALUES.put(Items.ENDER_PEARL, 30.0);
        CUSTOM_VALUES.put(Items.BLAZE_ROD, 40.0);
        CUSTOM_VALUES.put(Items.DIAMOND, 100.0);
        CUSTOM_VALUES.put(Items.DIAMOND_BLOCK, 900.0);
        CUSTOM_VALUES.put(Items.GOLDEN_APPLE, 180.0);
        CUSTOM_VALUES.put(Items.ENCHANTED_GOLDEN_APPLE, 2500.0);
        CUSTOM_VALUES.put(Items.TOTEM_OF_UNDYING, 800.0);
        CUSTOM_VALUES.put(Items.NETHERITE_SCRAP, 350.0);
        CUSTOM_VALUES.put(Items.NETHERITE_INGOT, 1500.0);
        CUSTOM_VALUES.put(Items.NETHERITE_BLOCK, 13500.0);
        CUSTOM_VALUES.put(Items.NETHER_STAR, 4000.0);
        CUSTOM_VALUES.put(Items.BEACON, 4500.0);
        CUSTOM_VALUES.put(Items.ELYTRA, 3000.0);
        CUSTOM_VALUES.put(Items.DRAGON_EGG, 10000.0);
    }

    // Определяет ценность 1 штуки любого предмета (даже если его нет в списке выше)
    public static double getSingleItemValue(Item item) {
        if (item == null || item == Items.AIR) return 0.0;
        if (CUSTOM_VALUES.containsKey(item)) {
            return CUSTOM_VALUES.get(item);
        }

        // Базовая ценность зависит от редкости предмета в Minecraft
        double base = 12.0;
        Rarity rarity = new ItemStack(item).getRarity();
        if (rarity == Rarity.UNCOMMON) base = 60.0;
        else if (rarity == Rarity.RARE) base = 250.0;
        else if (rarity == Rarity.EPIC) base = 1200.0;

        // Предметы, которые не стакаются или стакаются мало, обычно ценнее
        int maxStack = item.getMaxStackSize();
        if (maxStack == 1) base *= 4.0;
        else if (maxStack <= 16) base *= 1.8;

        // Дополнительный множитель по ключевым словам в ID предмета
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
        if (key != null) {
            String path = key.getPath();
            if (path.contains("netherite")) base *= 6.0;
            else if (path.contains("diamond")) base *= 3.0;
            else if (path.contains("emerald") || path.contains("gold")) base *= 1.5;
        }

        return base;
    }

    // Считает шанс победы в процентах (от 0.5% до 90.0%)
    public static double calculateWinChance(ItemStack betStack, Item targetItem, int targetCount) {
        if (betStack.isEmpty() || targetItem == null || targetItem == Items.AIR || targetCount <= 0) {
            return 0.0;
        }

        double betTotal = getSingleItemValue(betStack.getItem()) * betStack.getCount();
        double prizeTotal = getSingleItemValue(targetItem) * targetCount;

        if (prizeTotal <= 0) return 0.0;

        // Отношение стоимости ставки к стоимости приза с коэффициентом 85
        double rawChance = (betTotal / prizeTotal) * 85.0;

        // Ограничиваем минимальный и максимальный шанс
        if (rawChance < 0.5) return 0.5;
        if (rawChance > 90.0) return 90.0;
        return Math.round(rawChance * 10.0) / 10.0; // Округляем до 1 знака после запятой
    }
}