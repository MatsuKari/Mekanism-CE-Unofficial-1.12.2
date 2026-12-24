package mekanism.common.multiblock;

import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import mekanism.api.text.TextComponentGroup;
import mekanism.common.MekanismLang;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Set;

/**
 * Finds out and explains why the structure a block belongs to does not form.
 */
public final class StructureDiagnosis {

    private static final int MAX_SEARCHED_BLOCKS = 2048;

    private StructureDiagnosis() {
    }

    /**
     * Explains what is wrong with the unformed structure of the given block. Server side only.
     *
     * @return null if the block is not a part of a structure, if the structure is formed or if there is nothing to explain
     */
    @Nullable
    public static ITextComponent describe(World world, BlockPos start) {
        if (!(world.getTileEntity(start) instanceof IStructurePart clicked) || clicked.isPartOfFormedStructure()) {
            return null;
        }
        boolean missingController = false;
        Set<BlockPos> visited = new ObjectOpenHashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        visited.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            BlockPos current = queue.poll();
            if (!(world.getTileEntity(current) instanceof IStructurePart part) || part.isPartOfFormedStructure()) {
                continue;
            }
            if (part.canDescribeStructure()) {
                return part.describeStructureProblem();
            }
            missingController |= part.needsController();
            for (EnumFacing side : EnumFacing.VALUES) {
                BlockPos next = current.offset(side);
                if (visited.size() < MAX_SEARCHED_BLOCKS && !visited.contains(next) && world.isBlockLoaded(next, false)) {
                    TileEntity neighbor = world.getTileEntity(next);
                    if (neighbor instanceof IStructurePart && part.connectsTo(neighbor)) {
                        visited.add(next);
                        queue.add(next);
                    }
                }
            }
        }
        return missingController ? problem(MekanismLang.MULTIBLOCK_INVALID_NO_CONTROLLER) : null;
    }

    /**
     * Creates the message with its translation key, so that every player reads it in the language of their client.
     */
    public static ITextComponent problem(MekanismLang reason, Object... args) {
        return new TextComponentGroup(TextFormatting.GRAY).component(new TextComponentTranslation(reason.getKey(), args));
    }

    public static ITextComponent problemAt(MekanismLang reason, BlockPos pos) {
        return problem(reason, positionText(pos));
    }

    /**
     * Explains that a block of the shell is either missing or not allowed where it is.
     */
    public static ITextComponent invalidShell(World world, BlockPos pos) {
        return problemAt(world.isAirBlock(pos) ? MekanismLang.MULTIBLOCK_MISSING_BLOCK : MekanismLang.MULTIBLOCK_INVALID_FRAME, pos);
    }

    public static ITextComponent invalidInner(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        ItemStack stack = new ItemStack(state.getBlock(), 1, state.getBlock().damageDropped(state));
        ITextComponent name = stack.isEmpty() ? new TextComponentTranslation(state.getBlock().getTranslationKey() + ".name") : stack.getTextComponent();
        return problem(MekanismLang.MULTIBLOCK_INVALID_INNER, positionText(pos), name);
    }

    public static ITextComponent invalidSize(MekanismLang reason, String size, String limit) {
        return problem(reason, size, limit);
    }

    private static ITextComponent positionText(BlockPos pos) {
        ITextComponent text = new TextComponentString("(" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + ")");
        text.getStyle().setColor(TextFormatting.BLUE);
        return text;
    }
}
