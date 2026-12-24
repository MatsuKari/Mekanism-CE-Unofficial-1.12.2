package mekanism.common.recipe;

import mekanism.common.MekanismItems;
import mekanism.common.block.states.BlockStateMachine.MachineType;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.BlockFlower;
import net.minecraft.block.BlockPrismarine;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

/**
 * Recipes Mekanism 10 has for items that also exist in Minecraft 1.12.2. The ones that already existed are left as they are.
 */
public final class ParityRecipes {

    private static final int[][] POLISHED_STONES = {{1, 2}, {3, 4}, {5, 6}};

    private ParityRecipes() {
    }

    public static void addRecipes() {
        if (MachineType.CRUSHER.isEnabled()) {
            addCrushingRecipes();
        }
        if (MachineType.ENRICHMENT_CHAMBER.isEnabled()) {
            addEnrichingRecipes();
        }
        if (MachineType.COMBINER.isEnabled()) {
            addCombiningRecipes();
        }
    }

    private static void addCrushingRecipes() {
        for (int[] stone : POLISHED_STONES) {
            crush(new ItemStack(Blocks.STONE, 1, stone[1]), new ItemStack(Blocks.STONE, 1, stone[0]));
        }
        for (int meta = 1; meta < 3; meta++) {
            crush(new ItemStack(Blocks.SANDSTONE, 1, meta), new ItemStack(Blocks.SAND, 2));
            crush(new ItemStack(Blocks.RED_SANDSTONE, 1, meta), new ItemStack(Blocks.SAND, 2, 1));
        }
        crush(new ItemStack(Blocks.PRISMARINE, 1, BlockPrismarine.EnumType.ROUGH.getMetadata()), new ItemStack(Items.PRISMARINE_SHARD, 4));
        crush(new ItemStack(Blocks.PRISMARINE, 1, BlockPrismarine.EnumType.BRICKS.getMetadata()), new ItemStack(Items.PRISMARINE_SHARD, 9));
        crush(new ItemStack(Blocks.PURPUR_PILLAR), new ItemStack(Blocks.PURPUR_BLOCK));
        crush(new ItemStack(Blocks.QUARTZ_BLOCK, 1, 1), new ItemStack(Blocks.QUARTZ_BLOCK, 1, 2));
        crush(new ItemStack(Blocks.QUARTZ_BLOCK, 1, 2), new ItemStack(Blocks.QUARTZ_BLOCK));

        bioFuel(Blocks.LEAVES, 2);
        bioFuel(Blocks.LEAVES2, 2);
        bioFuel(Blocks.YELLOW_FLOWER, 5);
        bioFuel(Blocks.RED_FLOWER, 5);
        for (BlockDoublePlant.EnumPlantType plant : BlockDoublePlant.EnumPlantType.values()) {
            crush(new ItemStack(Blocks.DOUBLE_PLANT, 1, plant.getMeta()), new ItemStack(MekanismItems.BioFuel, plant == BlockDoublePlant.EnumPlantType.GRASS ? 4 : 5));
        }
        crush(new ItemStack(Blocks.TALLGRASS, 1, 1), new ItemStack(MekanismItems.BioFuel, 2));
        crush(new ItemStack(Blocks.TALLGRASS, 1, 2), new ItemStack(MekanismItems.BioFuel, 5));
        bioFuel(Blocks.VINE, 4);
        bioFuel(Blocks.WATERLILY, 5);
        bioFuel(Blocks.BROWN_MUSHROOM, 5);
        bioFuel(Blocks.RED_MUSHROOM, 5);
        bioFuel(Blocks.BROWN_MUSHROOM_BLOCK, 7);
        bioFuel(Blocks.RED_MUSHROOM_BLOCK, 7);
        bioFuel(Blocks.NETHER_WART_BLOCK, 7);
        bioFuel(Blocks.HAY_BLOCK, 7);
        bioFuel(Blocks.MELON_BLOCK, 5);
        crush(new ItemStack(Items.NETHER_WART), new ItemStack(MekanismItems.BioFuel, 5));
        crush(new ItemStack(Items.CAKE), new ItemStack(MekanismItems.BioFuel, 8));
        crush(new ItemStack(Items.PUMPKIN_PIE), new ItemStack(MekanismItems.BioFuel, 8));
        crush(new ItemStack(Items.COOKIE), new ItemStack(MekanismItems.BioFuel, 7));
        crush(new ItemStack(Items.DYE, 1, EnumDyeColor.BROWN.getDyeDamage()), new ItemStack(MekanismItems.BioFuel, 5));
    }

    private static void addEnrichingRecipes() {
        for (int[] stone : POLISHED_STONES) {
            enrich(new ItemStack(Blocks.STONE, 1, stone[0]), new ItemStack(Blocks.STONE, 1, stone[1]));
        }
        enrich(new ItemStack(Blocks.PURPUR_BLOCK), new ItemStack(Blocks.PURPUR_PILLAR));
        for (int meta = 0; meta < 3; meta++) {
            enrich(new ItemStack(Blocks.QUARTZ_BLOCK, 1, meta), new ItemStack(Items.QUARTZ, 4));
        }
        enrich(new ItemStack(Blocks.COBBLESTONE_WALL, 1, 1), new ItemStack(Blocks.COBBLESTONE_WALL));

        enrich(new ItemStack(Blocks.CACTUS), dye(EnumDyeColor.GREEN, 2));
        enrich(new ItemStack(Items.BEETROOT), dye(EnumDyeColor.RED, 2));
        for (BlockFlower.EnumFlowerType flower : BlockFlower.EnumFlowerType.values()) {
            enrich(new ItemStack(flower.getBlockType().getBlock(), 1, flower.getMeta()), dye(PigmentRecipes.getColor(flower), 2));
        }
        enrich(PigmentRecipes.largeFlower(BlockDoublePlant.EnumPlantType.ROSE), dye(EnumDyeColor.RED, 4));
        enrich(PigmentRecipes.largeFlower(BlockDoublePlant.EnumPlantType.PAEONIA), dye(EnumDyeColor.PINK, 4));
        enrich(PigmentRecipes.largeFlower(BlockDoublePlant.EnumPlantType.SUNFLOWER), dye(EnumDyeColor.YELLOW, 4));
        enrich(PigmentRecipes.largeFlower(BlockDoublePlant.EnumPlantType.SYRINGA), dye(EnumDyeColor.MAGENTA, 4));
    }

    private static void addCombiningRecipes() {
        RecipeHandler.addCombinerRecipe(dye(EnumDyeColor.BLACK, 1), dye(EnumDyeColor.WHITE, 2), dye(EnumDyeColor.SILVER, 6));
        combine(EnumDyeColor.BLUE, EnumDyeColor.GREEN, EnumDyeColor.CYAN);
        combine(EnumDyeColor.GRAY, EnumDyeColor.WHITE, EnumDyeColor.SILVER);
        combine(EnumDyeColor.BLUE, EnumDyeColor.WHITE, EnumDyeColor.LIGHT_BLUE);
        combine(EnumDyeColor.GREEN, EnumDyeColor.WHITE, EnumDyeColor.LIME);
        combine(EnumDyeColor.PURPLE, EnumDyeColor.PINK, EnumDyeColor.MAGENTA);
        combine(EnumDyeColor.RED, EnumDyeColor.YELLOW, EnumDyeColor.ORANGE);
        combine(EnumDyeColor.RED, EnumDyeColor.WHITE, EnumDyeColor.PINK);
        combine(EnumDyeColor.BLUE, EnumDyeColor.RED, EnumDyeColor.PURPLE);
    }

    private static ItemStack dye(EnumDyeColor color, int amount) {
        return new ItemStack(Items.DYE, amount, color.getDyeDamage());
    }

    private static void combine(EnumDyeColor main, EnumDyeColor extra, EnumDyeColor output) {
        RecipeHandler.addCombinerRecipe(dye(main, 1), dye(extra, 1), dye(output, 4));
    }

    private static void bioFuel(Block block, int amount) {
        crush(new ItemStack(Item.getItemFromBlock(block), 1, OreDictionary.WILDCARD_VALUE), new ItemStack(MekanismItems.BioFuel, amount));
    }

    private static void crush(ItemStack input, ItemStack output) {
        RecipeHandler.addCrusherRecipe(input, output);
    }

    private static void enrich(ItemStack input, ItemStack output) {
        RecipeHandler.addEnrichmentChamberRecipe(input, output);
    }
}
