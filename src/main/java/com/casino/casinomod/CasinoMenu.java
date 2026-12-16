package com.casino.casinomod;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Random;

public class CasinoMenu extends AbstractContainerMenu {
    private static final Random RANDOM = new Random();
    public final SimpleContainer betContainer = new SimpleContainer(1); // Контейнер на 1 слот ставки
    public final ItemStack rouletteStack; // Сам предмет рулетки, которым открыли меню

    public Item targetItem = Items.DIAMOND; // Выбранный приз по умолчанию — алмаз
    public int targetCount = 1; // Количество приза по умолчанию — 1

    // Конструктор для открытия на клиенте (читает предмет из сетевого буфера)
    public CasinoMenu(int id, Inventory playerInv, FriendlyByteBuf extraData) {
        this(id, playerInv, extraData.readItem());
    }

    // Основной конструктор меню
    public CasinoMenu(int id, Inventory playerInv, ItemStack rouletteStack) {
        super(CasinoMod.CASINO_MENU.get(), id);
        this.rouletteStack = rouletteStack;

        // Загружаем сохранённый приз из NBT предмета, если он уже выбирался ранее
        CompoundTag tag = rouletteStack.getTag();
        if (tag != null && tag.contains("TargetItem")) {
            Item saved = ForgeRegistries.ITEMS.getValue(new ResourceLocation(tag.getString("TargetItem")));
            if (saved != null && saved != Items.AIR) {
                this.targetItem = saved;
            }
            this.targetCount = Math.max(1, tag.getInt("TargetCount"));
        }

        // Слот ставки (запрещаем класть туда саму рулетку)
        this.addSlot(new Slot(betContainer, 0, 36, 42) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return !(stack.getItem() instanceof CasinoRouletteItem);
            }
        });

        // 27 слотов основного инвентаря игрока (3 ряда по 9)
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 124 + row * 18));
            }
        }
        // 9 слотов хотбара игрока
        for (int col = 0; col < 9; ++col) {
            this.addSlot(new Slot(playerInv, col, 8 + col * 18, 182));
        }
    }

    // Обновляет выбранный предмет и количество приза
    public void updateTarget(ResourceLocation itemId, int count) {
        Item item = ForgeRegistries.ITEMS.getValue(itemId);
        if (item != null && item != Items.AIR && !(item instanceof CasinoRouletteItem)) {
            this.targetItem = item;
            int maxAllowed = Math.max(1, item.getMaxStackSize());
            this.targetCount = Math.max(1, Math.min(count, maxAllowed));
            saveToRouletteTag();
        }
    }

    // Сохраняет выбранный приз и шанс в NBT самой рулетки
    private void saveToRouletteTag() {
        if (rouletteStack.isEmpty()) return;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(targetItem);
        if (id != null) {
            CompoundTag tag = rouletteStack.getOrCreateTag();
            tag.putString("TargetItem", id.toString());
            tag.putInt("TargetCount", targetCount);
            tag.putDouble("LastChance", getCurrentChance());
        }
    }

    // Возвращает текущий шанс победы
    public double getCurrentChance() {
        return CasinoMath.calculateWinChance(betContainer.getItem(0), targetItem, targetCount);
    }

    // Выполняет прокрутку рулетки на сервере
    public void spin(Player player) {
        if (player.level().isClientSide) return;

        ItemStack bet = betContainer.getItem(0);
        if (bet.isEmpty()) {
            player.sendSystemMessage(Component.literal("Положите предмет в слот ставки!").withStyle(ChatFormatting.RED));
            return;
        }

        double chance = getCurrentChance();
        if (chance <= 0) return;

        saveToRouletteTag();

        // Забираем ставку из слота
        betContainer.setItem(0, ItemStack.EMPTY);
        broadcastChanges();

        // Бросаем случайное число от 0.0 до 100.0
        double roll = RANDOM.nextDouble() * 100.0;
        if (roll < chance) {
            // Победа: выдаём приз в инвентарь (или бросаем под ноги, если инвентарь полон)
            ItemStack reward = new ItemStack(targetItem, targetCount);
            player.sendSystemMessage(
                    Component.literal(String.format("★ ПОБЕДА! (шанс %.1f%%) Вы выиграли ", chance))
                            .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                            .append(reward.getHoverName().copy().withStyle(ChatFormatting.GOLD))
                            .append(Component.literal(" x" + targetCount).withStyle(ChatFormatting.YELLOW))
            );
            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.1f);

            if (!player.getInventory().add(reward)) {
                player.level().addFreshEntity(new ItemEntity(player.level(), player.getX(), player.getY() + 0.5, player.getZ(), reward));
            }
        } else {
            // Проигрыш: ставка сгорает, иногда при низком шансе бьёт молния
            player.sendSystemMessage(
                    Component.literal(String.format("✖ Проигрыш! Шанс был %.1f%%. Ставка сгорела.", chance))
                            .withStyle(ChatFormatting.RED)
            );
            player.level().playSound(null, player.blockPosition(), SoundEvents.ANVIL_BREAK, SoundSource.PLAYERS, 0.9f, 0.8f);

            if (chance < 10.0 && RANDOM.nextInt(100) < 20 && player.level() instanceof ServerLevel serverLevel) {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(serverLevel);
                if (bolt != null) {
                    bolt.moveTo(player.getX(), player.getY(), player.getZ());
                    serverLevel.addFreshEntity(bolt);
                }
            }
        }
    }

    @Override
    public void removed(Player player) {
        // При закрытии окна возвращаем неиспользованную ставку игроку
        super.removed(player);
        if (!player.level().isClientSide) {
            ItemStack leftover = betContainer.removeItemNoUpdate(0);
            if (!leftover.isEmpty()) {
                if (!player.getInventory().add(leftover)) {
                    player.drop(leftover, false);
                }
            }
        }
    }

    @Override
    public boolean stillValid(Player player) {
        // Меню активно, пока рулетка остаётся в руке игрока
        return player.getMainHandItem() == rouletteStack || player.getOffhandItem() == rouletteStack;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        // Быстрое перемещение предметов по Shift+клик между инвентарём и слотом ставки
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack slotStack = slot.getItem();
            itemstack = slotStack.copy();
            if (index == 0) {
                if (!this.moveItemStackTo(slotStack, 1, 37, true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (!this.moveItemStackTo(slotStack, 0, 1, false)) {
                    return ItemStack.EMPTY;
                }
            }
            if (slotStack.isEmpty()) slot.set(ItemStack.EMPTY);
            else slot.setChanged();
        }
        return itemstack;
    }
}