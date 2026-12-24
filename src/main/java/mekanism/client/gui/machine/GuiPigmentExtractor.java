package mekanism.client.gui.machine;

import mekanism.api.gas.Gas;
import mekanism.common.recipe.machines.PigmentExtractingRecipe;
import mekanism.client.gui.GuiConfigurableTile;
import mekanism.client.gui.element.GuiElement;
import mekanism.client.gui.element.bar.GuiHorizontalPowerBar;
import mekanism.client.gui.element.gauge.GuiGasGauge;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.client.gui.warning.WarningTracker.WarningType;
import mekanism.client.recipe_viewer.type.RecipeViewerRecipeType;
import mekanism.common.inventory.container.ContainerPigmentExtractor;
import mekanism.common.recipe.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.common.tile.machine.TileEntityPigmentExtractor;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class GuiPigmentExtractor extends GuiConfigurableTile<TileEntityPigmentExtractor, ContainerPigmentExtractor> {

    private GuiElement energyBar;

    public GuiPigmentExtractor(InventoryPlayer inventory, TileEntityPigmentExtractor tile) {
        super(tile, new ContainerPigmentExtractor(inventory, tile));
        titleLabelY = 5;
        dynamicSlots = true;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        energyBar = addButton(new GuiHorizontalPowerBar(this, tileEntity.getEnergyContainer(), 115, 75)
                .warning(WarningType.NOT_ENOUGH_ENERGY, tileEntity.getWarningCheck(RecipeError.NOT_ENOUGH_ENERGY)));
        addButton(new GuiEnergyTab(this, tileEntity.getEnergyContainer(), tileEntity::getActive));
        addButton(new GuiGasGauge(this, tileEntity.pigmentTank, 131, 13)
                .warning(WarningType.NO_SPACE_IN_OUTPUT, tileEntity.getWarningCheck(RecipeError.NOT_ENOUGH_OUTPUT_SPACE)));
        addButton(new GuiProgress(tileEntity::getScaledProgress, ProgressType.LARGE_RIGHT, this, 64, 40))
                .colored(() -> 0xFFFFFFFF, this::getOutputColor)
                .recipeViewerCategories(RecipeViewerRecipeType.PIGMENT_EXTRACTING)
                .warning(WarningType.INPUT_DOESNT_PRODUCE_OUTPUT, tileEntity.getWarningCheck(RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT));
    }

    @Override
    protected void drawForegroundText(int mouseX, int mouseY) {
        drawTitleText(new TextComponentString(tileEntity.getName()), titleLabelY);
        renderInventoryText(energyBar.getRelativeX());
        super.drawForegroundText(mouseX, mouseY);
    }

    private int getOutputColor() {
        Gas pigment = tileEntity.pigmentTank.getGasType();
        if (pigment == null && !tileEntity.getRecipeInputSlot().isEmpty()) {
            PigmentExtractingRecipe recipe = tileEntity.getRecipe();
            pigment = recipe == null ? null : recipe.getOutput().output.getGas();
        }
        return GuiProgress.getColor(pigment);
    }
}
