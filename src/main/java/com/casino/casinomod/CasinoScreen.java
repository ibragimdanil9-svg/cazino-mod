filteredItems.add(item);
            }
        }
        if (!filteredItems.isEmpty()) {
            selectedIndex = 0;
            applySelectedTarget(filteredItems.get(0), menu.targetCount);
        }
    }

    private void cycleItem(int delta) {
        if (filteredItems.isEmpty()) return;
        selectedIndex = (selectedIndex + delta + filteredItems.size()) % filteredItems.size();
        applySelectedTarget(filteredItems.get(selectedIndex), menu.targetCount);
    }

    private void changeCount(int delta) {
        int step = hasShiftDown() ? 16 : 1;
        int nextCount = menu.targetCount + delta * step;
        applySelectedTarget(menu.targetItem, nextCount);
    }

    private void applySelectedTarget(Item item, int count) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        if (id != null) {
            menu.updateTarget(id, count);
            CasinoNetwork.CHANNEL.sendToServer(new CasinoNetwork.UpdateTargetPacket(id, menu.targetCount));
        }
    }

    @Override
    protected void renderBg(GuiGraphics gfx, float partialTick, int mouseX, int mouseY) {
        // Фон окна и рамка в стиле классического интерфейса Minecraft
        gfx.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFFC6C6C6);
        gfx.renderOutline(leftPos, topPos, imageWidth, imageHeight, 0xFF373737);

        // Рамки слотов ставки и превью приза
        drawSlotBox(gfx, leftPos + 35, topPos + 41);
        drawSlotBox(gfx, leftPos + 124, topPos + 41);

        // Отрисовка выбранного предмета-приза
        ItemStack preview = new ItemStack(menu.targetItem, menu.targetCount);
        gfx.renderItem(preview, leftPos + 125, topPos + 42);
        gfx.renderItemDecorations(this.font, preview, leftPos + 125, topPos + 42);

        // Рамки слотов инвентаря и хотбара игрока
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotBox(gfx, leftPos + 7 + col * 18, topPos + 123 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlotBox(gfx, leftPos + 7 + col * 18, topPos + 181);
        }
    }

    private void drawSlotBox(GuiGraphics gfx, int x, int y) {
        // Рисует объёмную рамку одного слота без внешней картинки
        gfx.fill(x, y, x + 18, y + 18, 0xFF8B8B8B);
        gfx.fill(x, y, x + 17, y + 1, 0xFF373737);
        gfx.fill(x, y, x + 1, y + 17, 0xFF373737);
        gfx.fill(x + 1, y + 17, x + 18, y + 18, 0xFFFFFFFF);
        gfx.fill(x + 17, y + 1, x + 18, y + 18, 0xFFFFFFFF);
    }

    @Override
    public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(gfx);
        super.render(gfx, mouseX, mouseY, partialTick);

        // Подписи над слотами, шанс победы и количество приза
        gfx.drawString(this.font, "Ставка", leftPos + 27, topPos + 28, 0x404040, false);
        gfx.drawString(this.font, "Приз", leftPos + 121, topPos + 28, 0x404040, false);

        double chance = menu.getCurrentChance();
        String chanceText = chance > 0 ? String.format("%.1f%%", chance) : "---";
        int color = chance >= 40 ? 0x008800 : (chance >= 10 ? 0xAA6600 : 0xAA0000);
        gfx.drawCenteredString(this.font, "Шанс:", leftPos + 88, topPos + 38, 0x404040);
        gfx.drawCenteredString(this.font, chanceText, leftPos + 88, topPos + 49, color);

        gfx.drawCenteredString(this.font, "x" + menu.targetCount, leftPos + 133, topPos + 73, 0x202020);

        // Подсказка с названием приза при наведении мыши на слот приза
        if (mouseX >= leftPos + 124 && mouseX <= leftPos + 142 && mouseY >= topPos + 41 && mouseY <= topPos + 59) {
            gfx.renderTooltip(this.font, new ItemStack(menu.targetItem, menu.targetCount), mouseX, mouseY);
        }

        this.renderTooltip(gfx, mouseX, mouseY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Позволяет вводить текст в строку поиска, не закрывая окно по нажатию букв инвентаря
        if (searchBox.isFocused() && keyCode != 256) {
            return searchBox.keyPressed(keyCode, scanCode, modifiers);
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Mod.EventBusSubscriber(modid = CasinoMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientRegistration {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            // Привязывает визуальный экран CasinoScreen к серверному меню CasinoMenu
            event.enqueueWork(() -> MenuScreens.register(CasinoMod.CASINO_MENU.get(), CasinoScreen::new));
        }
    }
}