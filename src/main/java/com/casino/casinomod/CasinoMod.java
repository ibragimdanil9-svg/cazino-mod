package com.casino.casinomod;

import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(CasinoMod.MODID) // Указывает Forge, что это главный класс мода с ID "casinomod"
public class CasinoMod {
    public static final String MODID = "casinomod"; // Уникальный ID мода (должен совпадать с mods.toml)

    // Регистраторы предметов и интерфейсов (меню)
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, MODID);

    // Регистрация предмета "Рулетка Удачи" (не стакается — максимум 1 в слоте)
    public static final RegistryObject<Item> CASINO_ROULETTE = ITEMS.register("casino_roulette",
            () -> new CasinoRouletteItem(new Item.Properties().stacksTo(1)));

    // Регистрация окна/меню рулетки
    public static final RegistryObject<MenuType<CasinoMenu>> CASINO_MENU = MENUS.register("casino_menu",
            () -> IForgeMenuType.create(CasinoMenu::new));

    public CasinoMod() {
        // Подключаем регистраторы к шине событий мода
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modEventBus);
        MENUS.register(modEventBus);

        // Подписываемся на настройку сети и добавление предмета в креатив
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::addCreative);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        // Регистрируем сетевые пакеты между клиентом и сервером
        event.enqueueWork(CasinoNetwork::register);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        // Кладём рулетку во вкладку «Инструменты и полезности» в творческом режиме
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(CASINO_ROULETTE);
        }
    }
}