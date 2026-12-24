package mekanism.client.jei.machine.chemical;

import mekanism.client.jei.MekanismJEI;
import mekanism.client.jei.machine.MekanismRecipeWrapper;
import mekanism.common.recipe.machines.PigmentMixingRecipe;
import mezz.jei.api.ingredients.IIngredients;

import java.util.Arrays;

public class PigmentMixerRecipeWrapper<RECIPE extends PigmentMixingRecipe> extends MekanismRecipeWrapper<RECIPE> {

    public PigmentMixerRecipeWrapper(RECIPE recipe) {
        super(recipe);
    }

    @Override
    public void getIngredients(IIngredients ingredients) {
        ingredients.setInputs(MekanismJEI.TYPE_GAS, Arrays.asList(recipe.recipeInput.leftGas, recipe.recipeInput.rightGas));
        ingredients.setOutput(MekanismJEI.TYPE_GAS, recipe.recipeOutput.output);
    }
}
