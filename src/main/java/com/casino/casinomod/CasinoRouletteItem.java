package com.casino.casinomod;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CasinoRouletteItem extends Item {
    public CasinoRouletteItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        // Берём предмет рулетки из руки игрока
        ItemStack stack = player.getItemInHand(hand);
        // На стороне сервера открываем меню рулетки и передаём туда сам предмет
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer,
                    new SimpleMenuProvider(
                            (id, inv, p) -> new CasinoMenu(id, inv, stack),
                            Component.literal("Рулетка Удачи")
                    ),
                    buf -> buf.writeItem(stack)
            );
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        // Читаем сохранённые в предмете данные (целевой приз и последний шанс)
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains("TargetItem")) {
            Item target = ForgeRegistries.ITEMS.getValue(new ResourceLocation(tag.getString("TargetItem")));
            int count = tag.getInt("TargetCount");
            double chance = tag.getDouble("LastChance");
            if (target != null && target != Items.AIR) {
                tooltip.add(Component.literal("Цель: ").withStyle(ChatFormatting.GRAY)
                        .append(target.getDescription().copy().withStyle(ChatFormatting.GOLD))
                        .append(Component.literal(" x" + count).withStyle(ChatFormatting.YELLOW)));
                if (chance > 0) {
                    tooltip.add(Component.literal("Последний шанс: ").withStyle(ChatFormatting.GRAY)
                            .append(Component.literal(String.format("%.1f%%", chance)).withStyle(ChatFormatting.GREEN)));
                }
            }
        }
        // Подсказка управления под предметом
        tooltip.add(Component.literal("ПКМ — открыть меню ставок и выбора приза").withStyle(ChatFormatting.DARK_GRAY));
    }
}