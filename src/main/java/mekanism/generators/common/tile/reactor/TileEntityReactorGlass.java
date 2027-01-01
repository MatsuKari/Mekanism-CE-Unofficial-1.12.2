package mekanism.generators.common.tile.reactor;

import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import mekanism.common.tile.multiblock.TileEntityMultiblock;
import mekanism.common.tile.multiblock.TileEntitySPSCasing;
import mekanism.generators.common.tile.fission.TileEntityFissionReactorCasing;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Set;

public class TileEntityReactorGlass extends TileEntityReactorBlock {

    private static final int MAX_SEARCHED_GLASS = 2048;

    @Override
    public boolean isFrame() {
        return false;
    }

    @Override
    public boolean needsController() {
        //Fission reactors use the same glass and have no controller
        return false;
    }

    @Override
    public boolean isUniversalGlass() {
        return true;
    }

    @Override
    public boolean connectsTo(TileEntity neighbor) {
        return super.connectsTo(neighbor) || neighbor instanceof TileEntityFissionReactorCasing || neighbor instanceof TileEntitySPSCasing;
    }

    /**
     * Glass in the middle of a wall does not touch a casing, so it has to tell the structure about changes next to it.
     */
    public void updateConnectedStructure(BlockPos changed) {
        Set<BlockPos> visited = new ObjectOpenHashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        visited.add(pos);
        queue.add(pos);
        while (!queue.isEmpty()) {
            BlockPos current = queue.poll();
            for (EnumFacing side : EnumFacing.VALUES) {
                BlockPos next = current.offset(side);
                if (visited.size() >= MAX_SEARCHED_GLASS || visited.contains(next) || !world.isBlockLoaded(next, false)) {
                    continue;
                }
                TileEntity tile = world.getTileEntity(next);
                if (tile instanceof TileEntityFissionReactorCasing || tile instanceof TileEntitySPSCasing) {
                    ((TileEntityMultiblock<?>) tile).onStructureNeighborChange(changed);
                    return;
                } else if (tile instanceof TileEntityReactorGlass) {
                    visited.add(next);
                    queue.add(next);
                }
            }
        }
    }
}
