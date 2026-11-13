package dev.behemoon.menu;

import net.minecraftforge.common.ForgeConfigSpec;

public final class MenuConfig {

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue SET_DEFAULT_ONCE;
    public static final ForgeConfigSpec.BooleanValue REPLACE_WITHOUT_CUMULUS;
    public static final ForgeConfigSpec.ConfigValue<String> PACK_VERSION;
    public static final ForgeConfigSpec.BooleanValue PARALLAX;
    public static final ForgeConfigSpec.BooleanValue PARTICLES;
    public static final ForgeConfigSpec.BooleanValue THEMED_MENU_LIST;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("menu");
        SET_DEFAULT_ONCE = b.comment("With Cumulus: choose the Behemoon menu once, on the first launch (the player can pick another one in Menu List afterwards).")
                .define("set_as_default_once", true);
        REPLACE_WITHOUT_CUMULUS = b.comment("Without Cumulus: replace the vanilla title screen.")
                .define("replace_without_cumulus", true);
        PACK_VERSION = b.comment("Version of the modpack, shown at the bottom left.")
                .define("pack_version", "1.0");
        PARALLAX = b.comment("Layers follow the mouse a little.").define("parallax", true);
        PARTICLES = b.comment("Petals, fireflies, embers, ash, smoke, bolts.").define("particles", true);
        THEMED_MENU_LIST = b.comment("Cumulus' \"Choose a Main Menu\" screen in the Behemoon style.").define("themed_menu_list", true);
        b.pop();
        SPEC = b.build();
    }

    private MenuConfig() {
    }
}
