package dev.behemoon.menu;

import com.mojang.logging.LogUtils;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

/**
 * Behemoon main menu. With Cumulus (the "Menu List" button) it is one more menu of the list, chosen once by
 * default; without Cumulus it replaces the vanilla title screen. Client only.
 */
@Mod(BehemoonMenu.MODID)
public final class BehemoonMenu {

    public static final String MODID = "behemoon_menu";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static BehemoonTitleScreen screen;

    public BehemoonMenu() {
        if (FMLEnvironment.dist != Dist.CLIENT) {
            return;
        }
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, MenuConfig.SPEC, "behemoon_menu-client.toml");
        if (ModList.get().isLoaded("cumulus_menus")) {
            CumulusCompat.register(modBus);
        }
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH, BehemoonMenu::onOpeningHigh);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, BehemoonMenu::onOpeningLowest);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, BehemoonMenu::onOpeningList);
    }

    /** One screen, kept (like Cumulus' menus). */
    public static BehemoonTitleScreen screen() {
        if (screen == null) {
            screen = new BehemoonTitleScreen();
        }
        return screen;
    }

    /** Cumulus: mark our menu active if it is the chosen one (between Cumulus' HIGHEST and LOW listeners). */
    private static void onOpeningHigh(ScreenEvent.Opening event) {
        if (CumulusCompat.active()) {
            CumulusCompat.prepare(event.getNewScreen());
        }
    }

    /** Cumulus' grey "Choose a Main Menu" screen becomes the Behemoon one (same choices, same result). */
    private static void onOpeningList(ScreenEvent.Opening event) {
        if (MenuConfig.THEMED_MENU_LIST.get() && CumulusCompat.isMenuList(event.getNewScreen())
                && !CumulusCompat.menus().isEmpty()) {
            event.setNewScreen(new MenuChoiceScreen(event.getCurrentScreen() != null ? event.getCurrentScreen() : screen()));
        }
    }

    /** Without Cumulus (or with its menu API turned off): replaces the vanilla title screen. */
    private static void onOpeningLowest(ScreenEvent.Opening event) {
        if (event.getNewScreen() == null || event.getNewScreen().getClass() != TitleScreen.class) {
            return;
        }
        if (CumulusCompat.active() || !MenuConfig.REPLACE_WITHOUT_CUMULUS.get()) {
            return;
        }
        event.setNewScreen(screen());
    }
}
