package dev.behemoon.menu;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.Musics;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.BooleanSupplier;

/**
 * Cumulus (by the Aether team) by reflection: no compile dependency, nothing happens if it is missing or changed.
 * Registers the "behemoon_menu:behemoon" menu (name, icon, screen, menu backgrounds) in its registry, and marks
 * it active when it is the one chosen in Menu List.
 */
final class CumulusCompat {

    static final String MENU_ID = BehemoonMenu.MODID + ":behemoon";
    static final ResourceLocation ICON = new ResourceLocation(BehemoonMenu.MODID, "textures/gui/icon.png");

    private static RegistryObject<Object> menu;
    private static Object activeMenuValue; // ForgeConfigSpec.ConfigValue<String>
    private static Object menuApiValue;
    private static Object menuHelper;
    private static Method prepareMenu;
    private static boolean failed;
    private static boolean defaultChecked;

    private CumulusCompat() {
    }

    /** One menu of Cumulus' list. */
    record MenuInfo(Object menu, String id, ResourceLocation icon, Component name) {
    }

    /** Menus of Cumulus' list (empty if Cumulus is missing or changed). */
    static java.util.List<MenuInfo> menus() {
        java.util.List<MenuInfo> out = new java.util.ArrayList<>();
        try {
            Class<?> menusClass = Class.forName("com.aetherteam.cumulus.api.Menus");
            Object list = menusClass.getMethod("getMenus").invoke(null);
            for (Object m : (java.util.List<?>) list) {
                ResourceLocation icon = (ResourceLocation) m.getClass().getMethod("getIcon").invoke(m);
                Component name = (Component) m.getClass().getMethod("getName").invoke(m);
                out.add(new MenuInfo(m, m.toString(), icon, name));
            }
        } catch (Throwable t) {
            BehemoonMenu.LOGGER.warn("[Behemoon Menu] Could not read Cumulus' menus: {}", t.toString());
        }
        return out;
    }

    /** Same as Cumulus' "Launch Menu": remember the choice, then show it (with Cumulus' fade). */
    static void launch(MenuInfo menu) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        try {
            if (activeMenuValue == null) {
                loadConfigValues();
            }
            activeMenuValue.getClass().getMethod("set", Object.class).invoke(activeMenuValue, menu.id());
            activeMenuValue.getClass().getMethod("save").invoke(activeMenuValue);
            Class<?> client = Class.forName("com.aetherteam.cumulus.client.CumulusClient");
            Object helper = client.getField("MENU_HELPER").get(null);
            helper.getClass().getMethod("setShouldFade", boolean.class).invoke(helper, true);
        } catch (Throwable t) {
            BehemoonMenu.LOGGER.warn("[Behemoon Menu] Could not choose the menu: {}", t.toString());
        }
        // opening a title screen lets Cumulus (and this mod) put the chosen menu in its place
        mc.setScreen(new TitleScreen(true));
        mc.getMusicManager().stopPlaying();
    }

    /** Cumulus' "Choose a Main Menu" screen, replaced by the Behemoon one. */
    static boolean isMenuList(@javax.annotation.Nullable Screen screen) {
        return screen != null && screen.getClass().getName().equals("com.aetherteam.cumulus.client.gui.screen.MenuSelectionScreen");
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void register(IEventBus modBus) {
        try {
            ResourceKey<Registry<Object>> key = ResourceKey.createRegistryKey(new ResourceLocation("cumulus_menus", "menu"));
            DeferredRegister<Object> register = DeferredRegister.create(key, BehemoonMenu.MODID);
            menu = register.register("behemoon", CumulusCompat::create);
            register.register(modBus);
        } catch (Throwable t) {
            failed = true;
            BehemoonMenu.LOGGER.warn("[Behemoon Menu] Cumulus not usable, the menu replaces the title screen instead: {}", t.toString());
        }
    }

    private static Object create() {
        try {
            Class<?> menuClass = Class.forName("com.aetherteam.cumulus.api.Menu");
            Class<?> bgClass = Class.forName("com.aetherteam.cumulus.api.Menu$Background");
            Class<?> propsClass = Class.forName("com.aetherteam.cumulus.api.Menu$Properties");
            Object bg = bgClass.getConstructor().newInstance();
            bg = bgClass.getMethod("regularBackground", ResourceLocation.class).invoke(bg, tex("bg_regular"));
            bg = bgClass.getMethod("darkBackground", ResourceLocation.class).invoke(bg, tex("bg_dark"));
            bg = bgClass.getMethod("headerSeparator", ResourceLocation.class).invoke(bg, tex("header_separator"));
            bg = bgClass.getMethod("footerSeparator", ResourceLocation.class).invoke(bg, tex("footer_separator"));
            Object props = propsClass.getConstructor().newInstance();
            props = propsClass.getMethod("background", bgClass).invoke(props, bg);
            props = propsClass.getMethod("music", net.minecraft.sounds.Music.class).invoke(props, Musics.MENU);
            BooleanSupplier chosen = () -> MENU_ID.equals(activeMenuId());
            return menuClass.getConstructor(ResourceLocation.class, Component.class, TitleScreen.class, BooleanSupplier.class, propsClass)
                    .newInstance(ICON, Component.translatable("behemoon_menu.menu_name"), BehemoonMenu.screen(), chosen, props);
        } catch (Throwable t) {
            failed = true;
            throw new IllegalStateException("[Behemoon Menu] Could not create the Cumulus menu", t);
        }
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(BehemoonMenu.MODID, "textures/gui/" + name + ".png");
    }

    /** Cumulus is there, works, and its menu API is on. */
    static boolean active() {
        if (failed || menu == null || !menu.isPresent()) {
            return false;
        }
        try {
            if (menuApiValue == null) {
                loadConfigValues();
            }
            return Boolean.TRUE.equals(get(menuApiValue));
        } catch (Throwable t) {
            failed = true;
            BehemoonMenu.LOGGER.warn("[Behemoon Menu] Cumulus config unreadable: {}", t.toString());
            return false;
        }
    }

    private static void loadConfigValues() throws ReflectiveOperationException {
        Class<?> configClass = Class.forName("com.aetherteam.cumulus.CumulusConfig");
        Object client = configClass.getField("CLIENT").get(null);
        activeMenuValue = client.getClass().getField("active_menu").get(client);
        menuApiValue = client.getClass().getField("enable_menu_api").get(client);
    }

    private static Object get(Object configValue) throws ReflectiveOperationException {
        return configValue.getClass().getMethod("get").invoke(configValue);
    }

    static String activeMenuId() {
        try {
            if (activeMenuValue == null) {
                loadConfigValues();
            }
            return String.valueOf(get(activeMenuValue));
        } catch (Throwable t) {
            return "";
        }
    }

    /** Before Cumulus applies the active menu: ours if it is the chosen one; chosen once by default. */
    static void prepare(Screen newScreen) {
        if (!(newScreen instanceof TitleScreen)) {
            return;
        }
        try {
            setDefaultOnce();
            if (menuHelper == null) {
                Class<?> client = Class.forName("com.aetherteam.cumulus.client.CumulusClient");
                Field helperField = client.getField("MENU_HELPER");
                menuHelper = helperField.get(null);
                prepareMenu = menuHelper.getClass().getMethod("prepareMenu", Class.forName("com.aetherteam.cumulus.api.Menu"));
            }
            prepareMenu.invoke(menuHelper, menu.get());
        } catch (Throwable t) {
            failed = true;
            BehemoonMenu.LOGGER.warn("[Behemoon Menu] Could not prepare the Cumulus menu: {}", t.toString());
        }
    }

    /** First launch of the pack: the Behemoon menu becomes Cumulus' active menu (once; marker file). */
    private static void setDefaultOnce() {
        if (defaultChecked) {
            return;
        }
        defaultChecked = true;
        if (!MenuConfig.SET_DEFAULT_ONCE.get()) {
            return;
        }
        Path marker = FMLPaths.CONFIGDIR.get().resolve("behemoon_menu").resolve("menu_par_defaut_applique.txt");
        if (Files.exists(marker)) {
            return;
        }
        try {
            activeMenuValue.getClass().getMethod("set", Object.class).invoke(activeMenuValue, MENU_ID);
            activeMenuValue.getClass().getMethod("save").invoke(activeMenuValue);
            Files.createDirectories(marker.getParent());
            Files.writeString(marker, "Le menu Behemoon a ete choisi par defaut dans Cumulus (une seule fois).\n"
                    + "Supprimer ce fichier le rechoisit au prochain lancement.\n");
        } catch (Throwable t) {
            BehemoonMenu.LOGGER.warn("[Behemoon Menu] Could not choose the menu by default: {}", t.toString());
        }
    }
}
