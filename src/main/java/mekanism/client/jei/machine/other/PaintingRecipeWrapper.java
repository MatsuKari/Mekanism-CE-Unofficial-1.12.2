package mekanism.client.jei.machine.other;

import mekanism.client.jei.MekanismJEI;
import mekanism.client.jei.machine.MekanismRecipeWrapper;
import mekanism.common.recipe.machines.PaintingRecipe;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraftforge.oredict.OreDictionary;

import java.util.Collections;
import java.util.List;

public class PaintingRecipeWrapper<RECIPE extends PaintingRecipe> extends MekanismRecipeWrapper<RECIPE> {

    private final List<ItemStack> paintableInputs;

    public PaintingRecipeWrapper(RECIPE recipe) {
        super(recipe);
        paintableInputs = expand(recipe);
    }

    /**
     * Every variant of a wildcard input, except for the one that already has the color of the output
     */
    private static List<ItemStack> expand(PaintingRecipe recipe) {
        ItemStack solid = recipe.getInput().getSolid();
        if (solid.getMetadata() != OreDictionary.WILDCARD_VALUE) {
            return Collections.singletonList(solid);
        }
        NonNullList<ItemStack> variants = NonNullList.create();
        solid.getItem().getSubItems(CreativeTabs.SEARCH, variants);
        variants.removeIf(recipe::isAlreadyPainted);
        return variants.isEmpty() ? Collections.singletonList(solid) : variants;
    }

    public List<ItemStack> getPaintableInputs() {
        return paintableInputs;
    }

    @Override
    public void getIngredients(IIngredients ingredients) {
        ingredients.setInputLists(VanillaTypes.ITEM, Collections.singletonList(paintableInputs));
        ingredients.setInput(MekanismJEI.TYPE_GAS, recipe.getInput().getGas());
        ingredients.setOutput(VanillaTypes.ITEM, recipe.getOutput().output);
    }
}
