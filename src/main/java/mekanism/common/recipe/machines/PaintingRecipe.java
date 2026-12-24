package mekanism.common.recipe.machines;

import mekanism.api.gas.GasStack;
import mekanism.api.gas.IExtendedGasTank;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.recipe.inputs.NucleosynthesizerInput;
import mekanism.common.recipe.outputs.ItemStackOutput;
import net.minecraft.item.ItemStack;

/**
 * Item + pigment to item recipe of the painting machine. The item input may be a wildcard, an item that already is the output is never painted again.
 */
public class PaintingRecipe extends MachineRecipe<NucleosynthesizerInput, ItemStackOutput, PaintingRecipe> {

    public PaintingRecipe(NucleosynthesizerInput input, ItemStackOutput output) {
        super(input, output);
    }

    public PaintingRecipe(ItemStack inputSolid, GasStack inputPigment, ItemStack outputSolid) {
        this(new NucleosynthesizerInput(inputSolid, inputPigment), new ItemStackOutput(outputSolid));
    }

    @Override
    public PaintingRecipe copy() {
        return new PaintingRecipe(getInput().copy(), getOutput().copy());
    }

    /**
     * @return true if the stack is already painted in the color this recipe would paint it with
     */
    public boolean isAlreadyPainted(ItemStack stack) {
        ItemStack output = getOutput().output;
        return !stack.isEmpty() && stack.getItem() == output.getItem() && stack.getMetadata() == output.getMetadata();
    }

    public boolean canOperate(IInventorySlot inputSlot, IExtendedGasTank pigmentTank, IInventorySlot outputSlot) {
        return !isAlreadyPainted(inputSlot.getStack()) && getInput().use(inputSlot, pigmentTank, false) && getOutput().applyOutputs(outputSlot, false);
    }
}
