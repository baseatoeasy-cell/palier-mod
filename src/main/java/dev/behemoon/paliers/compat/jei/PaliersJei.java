package dev.behemoon.paliers.compat.jei;

import dev.behemoon.paliers.Paliers;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.IFocusFactory;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

/**
 * 1.9.0 - JEI (only loaded by JEI itself, compiled against its API):
 * <ul>
 *   <li>the assembly of AutonomRobotic's three robots, block by block, and an information page for each of its objects;</li>
 *   <li>the link FTB Quests lacks without "FTB XMod Compat": a click on an object of a quest opens its recipes.</li>
 * </ul>
 */
@JeiPlugin
public class PaliersJei implements IModPlugin {

    private static final String ROBOTICS = "behemoon_robotics";
    private static final String[] PAGES = {"mechanical_head", "arcane_head", "technological_head", "robot_controller", "charging_station",
            "energy_weapon", "heavy_laser_turret", "dual_laser_turret"};

    private static IJeiRuntime runtime;

    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation(Paliers.MODID, "jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        if (ModList.get().isLoaded(ROBOTICS)) {
            registration.addRecipeCategories(new AssemblyCategory(registration.getJeiHelpers().getGuiHelper(), stack(ROBOTICS + ":mechanical_head")));
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (!ModList.get().isLoaded(ROBOTICS)) {
            return;
        }
        try {
            List<AssemblyCategory.Assembly> robots = new ArrayList<>();
            add(robots, "mechanical", "create:andesite_casing", "create:brass_casing", "mechanical_head", "create_robot_spawn_egg");
            add(robots, "arcane", "ars_nouveau:sourcestone", "ars_nouveau:source_gem_block", "arcane_head", "ars_robot_spawn_egg");
            add(robots, "technological", "mekanism:block_steel", "mekanism:steel_casing", "technological_head", "mekanism_robot_spawn_egg");
            registration.addRecipes(AssemblyCategory.TYPE, robots);
            for (String page : PAGES) {
                ItemStack stack = stack(ROBOTICS + ":" + page);
                if (!stack.isEmpty()) {
                    registration.addItemStackInfo(stack, Component.translatable("paliers.jei.robot." + page));
                }
            }
        } catch (Throwable t) {
            Paliers.LOGGER.warn("[Paliers] JEI pages of the robots failed: {}", t.toString());
        }
    }

    private static void add(List<AssemblyCategory.Assembly> list, String name, String base, String torso, String head, String egg) {
        AssemblyCategory.Assembly a = new AssemblyCategory.Assembly(name, stack(base), stack(torso), stack(ROBOTICS + ":" + head), stack(ROBOTICS + ":" + egg));
        if (!a.base().isEmpty() && !a.torso().isEmpty() && !a.head().isEmpty()) {
            list.add(a);
        }
    }

    private static ItemStack stack(String id) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        return item == null || item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    // ------------------------------------------------------------------ quests -> recipes

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
        if (ModList.get().isLoaded("ftbquests")) {
            linkQuests();
        }
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
    }

    /** FTB Quests asks a "recipe mod helper" to show recipes; nobody answers without FTB XMod Compat: this does. */
    private static void linkQuests() {
        try {
            Class<?> quests = Class.forName("dev.ftb.mods.ftbquests.FTBQuests");
            Class<?> helper = Class.forName("dev.ftb.mods.ftbquests.integration.RecipeModHelper");
            Object current = quests.getMethod("getRecipeModHelper").invoke(null);
            if (current != null && (boolean) helper.getMethod("isRecipeModAvailable").invoke(current)) {
                return; // FTB XMod Compat is there
            }
            Object ours = Proxy.newProxyInstance(helper.getClassLoader(), new Class<?>[]{helper}, (self, method, args) -> answer(self, method, args));
            quests.getMethod("setRecipeModHelper", helper).invoke(null, ours);
            Paliers.LOGGER.info("[Paliers] quests: a click on an object opens JEI");
        } catch (Throwable t) {
            Paliers.LOGGER.warn("[Paliers] quests could not be linked to JEI: {}", t.toString());
        }
    }

    private static Object answer(Object self, Method method, Object[] args) {
        return switch (method.getName()) {
            case "isRecipeModAvailable" -> runtime != null;
            case "getHelperName" -> "JEI (Behemoon : Paliers)";
            case "showRecipes" -> {
                show((ItemStack) args[0]);
                yield null;
            }
            case "equals" -> self == args[0];
            case "hashCode" -> System.identityHashCode(self);
            case "toString" -> "PaliersJeiHelper";
            default -> null;
        };
    }

    /** The recipes that make the object, and the pages that explain it. */
    private static void show(ItemStack stack) {
        if (runtime == null || stack == null || stack.isEmpty()) {
            return;
        }
        try {
            IFocusFactory factory = runtime.getJeiHelpers().getFocusFactory();
            IFocus<ItemStack> made = factory.createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, stack);
            boolean any = runtime.getRecipeManager().createRecipeCategoryLookup().limitFocus(List.of(made)).get().findAny().isPresent();
            if (any) {
                runtime.getRecipesGui().show(made);
            } else {
                // nothing makes it: at least what it is used for
                runtime.getRecipesGui().show(List.of(factory.createFocus(RecipeIngredientRole.INPUT, VanillaTypes.ITEM_STACK, stack),
                        factory.createFocus(RecipeIngredientRole.CATALYST, VanillaTypes.ITEM_STACK, stack)));
            }
        } catch (Throwable t) {
            Paliers.LOGGER.warn("[Paliers] JEI could not show {}: {}", stack, t.toString());
        }
    }
}
