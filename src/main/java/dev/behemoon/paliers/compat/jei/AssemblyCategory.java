package dev.behemoon.paliers.compat.jei;

import dev.behemoon.paliers.Paliers;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** How a robot is put together in the world: three blocks on top of each other, the head last. */
final class AssemblyCategory implements IRecipeCategory<AssemblyCategory.Assembly> {

    record Assembly(String name, ItemStack base, ItemStack torso, ItemStack head, ItemStack robot) {
    }

    static final RecipeType<Assembly> TYPE = RecipeType.create(Paliers.MODID, "robot_assembly", Assembly.class);

    private static final int WIDTH = 160;
    private static final int HEIGHT = 92;

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawable slot;

    AssemblyCategory(IGuiHelper gui, ItemStack icon) {
        this.background = gui.createBlankDrawable(WIDTH, HEIGHT);
        this.icon = gui.createDrawableItemStack(icon);
        this.slot = gui.getSlotDrawable();
    }

    @Override
    public RecipeType<Assembly> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("paliers.jei.assembly");
    }

    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Assembly robot, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 5, 5).addItemStack(robot.head()).setBackground(slot, -1, -1);
        builder.addSlot(RecipeIngredientRole.INPUT, 5, 25).addItemStack(robot.torso()).setBackground(slot, -1, -1);
        builder.addSlot(RecipeIngredientRole.INPUT, 5, 45).addItemStack(robot.base()).setBackground(slot, -1, -1);
        if (!robot.robot().isEmpty()) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, 138, 25).addItemStack(robot.robot()).setBackground(slot, -1, -1);
        }
    }

    @Override
    public void draw(Assembly robot, IRecipeSlotsView view, GuiGraphics g, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        g.drawString(font, Component.translatable("paliers.jei.assembly.head"), 28, 9, 0xFF404040, false);
        g.drawString(font, Component.translatable("paliers.jei.assembly.torso"), 28, 29, 0xFF404040, false);
        g.drawString(font, Component.translatable("paliers.jei.assembly.base"), 28, 49, 0xFF404040, false);
        int y = 67;
        for (FormattedCharSequence line : font.split(Component.translatable("paliers.jei.assembly.how"), WIDTH - 4)) {
            g.drawString(font, line, 2, y, 0xFF6A3F8F, false);
            y += 9;
        }
    }
}
