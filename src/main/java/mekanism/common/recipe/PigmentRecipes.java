package mekanism.common.recipe;

import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;
import mekanism.common.MekanismBlocks;
import mekanism.common.MekanismFluids;
import mekanism.common.MekanismItems;
import mekanism.common.block.states.BlockStateMachine.MachineType;
import mekanism.common.recipe.inputs.ItemStackInput;
import mekanism.common.util.StackUtils;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.BlockFlower;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

/**
 * Recipes of the pigment extractor, pigment mixer and painting machine, with the rates of Mekanism 10.
 */
public final class PigmentRecipes {

    public static final int DYE_RATE = 256;
    private static final int BANNER_RATE = DYE_RATE / 4;
    private static final int CONCRETE_POWDER_RATE = DYE_RATE / 8;
    private static final int CONCRETE_RATE = CONCRETE_POWDER_RATE * 3 / 4;
    private static final int STAINED_GLASS_RATE = DYE_RATE / 16;
    private static final int STAINED_GLASS_PANE_RATE = STAINED_GLASS_RATE * 3 / 8;
    private static final int WOOL_RATE = DYE_RATE * 3 / 4;
    private static final int CARPET_RATE = WOOL_RATE * 2 / 3;
    private static final int PLASTIC_RATE = 48;
    private static final int MODIFIED_PLASTIC_RATE = 42;
    private static final int FLOWER_RATE = 3 * DYE_RATE;
    private static final int LARGE_FLOWER_RATE = 2 * FLOWER_RATE;

    private PigmentRecipes() {
    }

    public static Gas getPigment(EnumDyeColor color) {
        return switch (color) {
            case WHITE -> MekanismFluids.WHITE;
            case ORANGE -> MekanismFluids.ORANGE;
            case MAGENTA -> MekanismFluids.MAGENTA;
            case LIGHT_BLUE -> MekanismFluids.LIGHT_BLUE;
            case YELLOW -> MekanismFluids.YELLOW;
            case LIME -> MekanismFluids.LIME;
            case PINK -> MekanismFluids.PINK;
            case GRAY -> MekanismFluids.GRAY;
            case SILVER -> MekanismFluids.SILVER;
            case CYAN -> MekanismFluids.CYAN;
            case PURPLE -> MekanismFluids.PURPLE;
            case BLUE -> MekanismFluids.BLUE;
            case BROWN -> MekanismFluids.BROWN;
            case GREEN -> MekanismFluids.GREEN;
            case RED -> MekanismFluids.RED;
            case BLACK -> MekanismFluids.BLACK;
        };
    }

    public static void addRecipes() {
        if (MachineType.PIGMENT_EXTRACTOR.isEnabled()) {
            addExtractingRecipes();
        }
        if (MachineType.PIGMENT_MIXER.isEnabled()) {
            addMixingRecipes();
        }
        if (MachineType.PAINTING_MACHINE.isEnabled()) {
            addPaintingRecipes();
        }
    }

    /**
     * Dyes of other mods, by their ore dictionary name
     */
    public static void addOreDictRecipes() {
        if (!MachineType.PIGMENT_EXTRACTOR.isEnabled()) {
            return;
        }
        for (EnumDyeColor color : EnumDyeColor.values()) {
            String name = color == EnumDyeColor.SILVER ? "LightGray" : color == EnumDyeColor.LIGHT_BLUE ? "LightBlue" :
                    Character.toUpperCase(color.getName().charAt(0)) + color.getName().substring(1);
            OreDictionary.getOres("dye" + name, false).forEach(dye -> {
                ItemStack input = StackUtils.size(dye, 1);
                if (RecipeHandler.getPigmentExtractingRecipe(new ItemStackInput(input)) == null) {
                    extract(input, color, DYE_RATE);
                }
            });
        }
    }

    private static void addExtractingRecipes() {
        for (EnumDyeColor color : EnumDyeColor.values()) {
            int meta = color.getMetadata();
            int dye = color.getDyeDamage();
            //Lapis lazuli, bone meal, cocoa beans and ink sacs are the dyes themselves before 1.14. They have to give the rate of a dye,
            // and not the one of a flower that Mekanism 10 has for them, or painting dye bases would multiply them for free
            extract(new ItemStack(Items.DYE, 1, dye), color, DYE_RATE);
            extract(new ItemStack(Items.BANNER, 1, dye), color, BANNER_RATE);
            extract(new ItemStack(Blocks.CONCRETE, 1, meta), color, CONCRETE_RATE);
            extract(new ItemStack(Blocks.CONCRETE_POWDER, 1, meta), color, CONCRETE_POWDER_RATE);
            extract(new ItemStack(Blocks.CARPET, 1, meta), color, CARPET_RATE);
            extract(new ItemStack(Blocks.STAINED_HARDENED_CLAY, 1, meta), color, CONCRETE_RATE);
            extract(new ItemStack(Blocks.STAINED_GLASS, 1, meta), color, STAINED_GLASS_RATE);
            extract(new ItemStack(Blocks.STAINED_GLASS_PANE, 1, meta), color, STAINED_GLASS_PANE_RATE);
            extract(new ItemStack(Blocks.WOOL, 1, meta), color, WOOL_RATE);

            extract(new ItemStack(MekanismBlocks.PlasticBlock, 1, dye), color, PLASTIC_RATE);
            extract(new ItemStack(MekanismBlocks.SlickPlasticBlock, 1, dye), color, MODIFIED_PLASTIC_RATE);
            extract(new ItemStack(MekanismBlocks.GlowPlasticBlock, 1, dye), color, MODIFIED_PLASTIC_RATE);
            extract(new ItemStack(MekanismBlocks.ReinforcedPlasticBlock, 1, dye), color, MODIFIED_PLASTIC_RATE);
            extract(new ItemStack(MekanismBlocks.RoadPlasticBlock, 1, dye), color, MODIFIED_PLASTIC_RATE);
        }
        extract(new ItemStack(Items.BEETROOT), EnumDyeColor.RED, FLOWER_RATE);
        extract(new ItemStack(Blocks.CACTUS), EnumDyeColor.GREEN, FLOWER_RATE);
        for (BlockFlower.EnumFlowerType flower : BlockFlower.EnumFlowerType.values()) {
            extract(new ItemStack(flower.getBlockType().getBlock(), 1, flower.getMeta()), getColor(flower), FLOWER_RATE);
        }
        extract(largeFlower(BlockDoublePlant.EnumPlantType.ROSE), EnumDyeColor.RED, LARGE_FLOWER_RATE);
        extract(largeFlower(BlockDoublePlant.EnumPlantType.PAEONIA), EnumDyeColor.PINK, LARGE_FLOWER_RATE);
        extract(largeFlower(BlockDoublePlant.EnumPlantType.SUNFLOWER), EnumDyeColor.YELLOW, LARGE_FLOWER_RATE);
        extract(largeFlower(BlockDoublePlant.EnumPlantType.SYRINGA), EnumDyeColor.MAGENTA, LARGE_FLOWER_RATE);
    }

    private static void addMixingRecipes() {
        mix(EnumDyeColor.BLUE, EnumDyeColor.RED, EnumDyeColor.PURPLE);
        mix(EnumDyeColor.BLUE, EnumDyeColor.GREEN, EnumDyeColor.CYAN);
        mix(EnumDyeColor.GRAY, EnumDyeColor.WHITE, EnumDyeColor.SILVER);
        mix(EnumDyeColor.BLACK, EnumDyeColor.WHITE, EnumDyeColor.GRAY);
        mix(EnumDyeColor.RED, EnumDyeColor.WHITE, EnumDyeColor.PINK);
        mix(EnumDyeColor.GREEN, EnumDyeColor.WHITE, EnumDyeColor.LIME);
        mix(EnumDyeColor.BLUE, EnumDyeColor.WHITE, EnumDyeColor.LIGHT_BLUE);
        mix(EnumDyeColor.PURPLE, EnumDyeColor.PINK, EnumDyeColor.MAGENTA);
        mix(EnumDyeColor.RED, EnumDyeColor.YELLOW, EnumDyeColor.ORANGE);
        mix(EnumDyeColor.LIGHT_BLUE, EnumDyeColor.RED, EnumDyeColor.MAGENTA);
    }

    private static void addPaintingRecipes() {
        int eightAtATime = DYE_RATE / 8;
        for (EnumDyeColor color : EnumDyeColor.values()) {
            int meta = color.getMetadata();
            paint(new ItemStack(MekanismItems.DYE_BASE), color, DYE_RATE, new ItemStack(Items.DYE, 1, color.getDyeDamage()));
            recolor(Blocks.WOOL, color, DYE_RATE, new ItemStack(Blocks.WOOL, 1, meta));
            //10.1 asked for an eighth of this, which gave more pigment back than it took. Later versions of Mekanism fixed it with this amount
            recolor(Blocks.CARPET, color, DYE_RATE, new ItemStack(Blocks.CARPET, 1, meta));
            recolor(Items.BED, color, DYE_RATE, new ItemStack(Items.BED, 1, meta));
            recolor(Items.BANNER, color, DYE_RATE, new ItemStack(Items.BANNER, 1, color.getDyeDamage()));
            ItemStack glass = new ItemStack(Blocks.STAINED_GLASS, 1, meta);
            paint(new ItemStack(Blocks.GLASS), color, eightAtATime, glass);
            recolor(Blocks.STAINED_GLASS, color, eightAtATime, glass);
            ItemStack pane = new ItemStack(Blocks.STAINED_GLASS_PANE, 1, meta);
            paint(new ItemStack(Blocks.GLASS_PANE), color, eightAtATime, pane);
            recolor(Blocks.STAINED_GLASS_PANE, color, eightAtATime, pane);
            ItemStack terracotta = new ItemStack(Blocks.STAINED_HARDENED_CLAY, 1, meta);
            paint(new ItemStack(Blocks.HARDENED_CLAY), color, eightAtATime, terracotta);
            recolor(Blocks.STAINED_HARDENED_CLAY, color, eightAtATime, terracotta);
            recolor(Blocks.CONCRETE, color, eightAtATime, new ItemStack(Blocks.CONCRETE, 1, meta));
            recolor(Blocks.CONCRETE_POWDER, color, eightAtATime, new ItemStack(Blocks.CONCRETE_POWDER, 1, meta));
        }
    }

    public static EnumDyeColor getColor(BlockFlower.EnumFlowerType flower) {
        return switch (flower) {
            case DANDELION -> EnumDyeColor.YELLOW;
            case POPPY, RED_TULIP -> EnumDyeColor.RED;
            case BLUE_ORCHID -> EnumDyeColor.LIGHT_BLUE;
            case ALLIUM -> EnumDyeColor.MAGENTA;
            case HOUSTONIA, WHITE_TULIP, OXEYE_DAISY -> EnumDyeColor.SILVER;
            case ORANGE_TULIP -> EnumDyeColor.ORANGE;
            case PINK_TULIP -> EnumDyeColor.PINK;
        };
    }

    public static ItemStack largeFlower(BlockDoublePlant.EnumPlantType type) {
        return new ItemStack(Blocks.DOUBLE_PLANT, 1, type.getMeta());
    }

    private static void extract(ItemStack input, EnumDyeColor color, int amount) {
        RecipeHandler.addPigmentExtractingRecipe(input, new GasStack(getPigment(color), amount));
    }

    private static void mix(EnumDyeColor left, EnumDyeColor right, EnumDyeColor output) {
        RecipeHandler.addPigmentMixingRecipe(new GasStack(getPigment(left), 1), new GasStack(getPigment(right), 1), new GasStack(getPigment(output), 2));
    }

    private static void recolor(Block block, EnumDyeColor color, int amount, ItemStack output) {
        recolor(Item.getItemFromBlock(block), color, amount, output);
    }

    private static void recolor(Item item, EnumDyeColor color, int amount, ItemStack output) {
        paint(new ItemStack(item, 1, OreDictionary.WILDCARD_VALUE), color, amount, output);
    }

    private static void paint(ItemStack input, EnumDyeColor color, int amount, ItemStack output) {
        RecipeHandler.addPaintingRecipe(input, new GasStack(getPigment(color), amount), output);
    }
}
