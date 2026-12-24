package mekanism.client.jei.machine.other;

import mekanism.api.gas.GasStack;
import mekanism.client.gui.element.gauge.GuiGasGauge;
import mekanism.client.gui.element.gauge.GuiGasGauge.GaugeColor;
import mekanism.client.gui.element.gauge.GuiGauge;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.IProgressInfoHandler;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.slot.GuiSlot;
import mekanism.client.gui.element.slot.SlotType;
import mekanism.client.jei.BaseRecipeCategory;
import mekanism.client.jei.MekanismJEI;
import mekanism.common.recipe.RecipeHandler.Recipe;
import mekanism.common.recipe.machines.PaintingRecipe;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IGuiIngredientGroup;
import mezz.jei.api.gui.IGuiItemStackGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;

public class PaintingRecipeCategory<WRAPPER extends PaintingRecipeWrapper<PaintingRecipe>> extends BaseRecipeCategory<WRAPPER> {

    private GuiGauge<?> pigment;
    private GuiSlot input;
    private GuiSlot output;

    public PaintingRecipeCategory(IGuiHelper helper) {
        super(helper, DUMMY_GUI_TEXTURE, Recipe.PAINTING_MACHINE.getJEICategory(), "tile.MachineBlock4.PaintingMachine.name", 25, 13, 146, 60, ProgressType.LARGE_RIGHT);
    }

    @Override
    protected void addGuiElements() {
        pigment = addElement(dummyGasGauge(GuiGasGauge.Type.STANDARD, GaugeColor.RED, 25, 13));
        input = addElement(new GuiSlot(SlotType.INPUT, this, 45, 35).setRenderAboveSlots());
        output = addElement(new GuiSlot(SlotType.OUTPUT, this, 116, 35).setRenderAboveSlots());
        guiElements.add(new GuiProgress(new IProgressInfoHandler() {
            @Override
            public double getProgress() {
                return timer.getValue() / 20D;
            }

            @Override
            public boolean isGuiInJei() {
                return true;
            }
        }, progressType, this, 64, 39));
    }

    @Override
    public void setRecipe(IRecipeLayout recipeLayout, WRAPPER recipeWrapper, IIngredients ingredients) {
        PaintingRecipe recipe = recipeWrapper.getRecipe();
        IGuiItemStackGroup itemStacks = recipeLayout.getItemStacks();
        initItem(itemStacks, 0, true, input, recipeWrapper.getPaintableInputs());
        initItem(itemStacks, 1, false, output, recipe.recipeOutput.output);
        IGuiIngredientGroup<GasStack> gasStacks = recipeLayout.getIngredientsGroup(MekanismJEI.TYPE_GAS);
        initGas(gasStacks, 0, true, pigment, recipe.recipeInput.getGas());
    }
}
