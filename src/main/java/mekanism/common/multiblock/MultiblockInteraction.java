package mekanism.common.multiblock;

import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import mekanism.api.Coord4D;
import mekanism.common.tile.multiblock.TileEntityMultiblock;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Lets the blocks of a structure that hold no data themselves, such as glass, stand in for the casing next to them when a
 * player uses them.
 */
public final class MultiblockInteraction {

    private static final int MAX_SEARCHED_BLOCKS = 2048;

    private MultiblockInteraction() {
    }

    /**
     * Forwards the use of a passive block to the closest casing of the formed structure that contains it.
     *
     * @param passive tests for the tiles the search may pass through, normally other glass of the same wall
     * @return true if a structure handled the use
     */
    public static boolean activate(World world, BlockPos pos, Predicate<TileEntity> passive, EntityPlayer player, EnumHand hand, ItemStack stack) {
        SynchronizedData<?> structure = findStructure(world, pos, passive);
        return structure != null && activate(world, pos, structure, player, hand, stack);
    }

    public static boolean activate(World world, BlockPos pos, SynchronizedData<?> structure, EntityPlayer player, EnumHand hand, ItemStack stack) {
        TileEntityMultiblock<?> casing = findClosestCasing(world, pos, structure);
        return casing != null && casing.onActivate(player, hand, stack);
    }

    /**
     * Uses the closest casing instead of any casing, as the client and the packets of the opened screen expect the block that
     * was used to be close to the player.
     */
    @Nullable
    public static TileEntityMultiblock<?> findClosestCasing(World world, BlockPos pos, SynchronizedData<?> structure) {
        TileEntityMultiblock<?> closest = null;
        double closestDistance = Double.MAX_VALUE;
        for (Coord4D coord : structure.locations) {
            double distance = pos.distanceSq(coord.x, coord.y, coord.z);
            if (distance < closestDistance) {
                TileEntity tile = coord.getTileEntity(world);
                if (tile instanceof TileEntityMultiblock<?> multiblock && multiblock.structure == structure && multiblock.opensStructureGui()) {
                    closest = multiblock;
                    closestDistance = distance;
                }
            }
        }
        return closest;
    }

    @Nullable
    public static SynchronizedData<?> findStructure(World world, BlockPos start, Predicate<TileEntity> passive) {
        Set<BlockPos> visited = new ObjectOpenHashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        visited.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            BlockPos current = queue.poll();
            for (EnumFacing side : EnumFacing.VALUES) {
                BlockPos next = current.offset(side);
                if (visited.size() >= MAX_SEARCHED_BLOCKS || !world.isBlockLoaded(next, false) || !visited.add(next)) {
                    continue;
                }
                TileEntity tile = world.getTileEntity(next);
                if (tile instanceof TileEntityMultiblock<?> multiblock) {
                    //Structures can share an edge with unrelated glass, the block has to be a part of the shell
                    SynchronizedData<?> structure = multiblock.structure;
                    if (structure != null && structure.isFormed() && structure.isOnShell(start.getX(), start.getY(), start.getZ())) {
                        return structure;
                    }
                } else if (passive.test(tile)) {
                    queue.add(next);
                }
            }
        }
        return null;
    }
}
