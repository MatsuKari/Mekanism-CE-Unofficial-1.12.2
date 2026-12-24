package mekanism.generators.common.tile.turbine;

import mekanism.api.Coord4D;
import mekanism.common.multiblock.TileEntityInternalMultiblock;
import mekanism.generators.common.content.turbine.SynchronizedTurbineData;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;

public class TileEntityRotationalComplex extends TileEntityInternalMultiblock {

    @Override
    public void doRestrictedTick() {
        //This block is only counted by its multiblock and does not do anything by itself
        if (getClass() == TileEntityRotationalComplex.class && playersUsing.isEmpty()) {
            doIdleTick();
        } else {
            super.doRestrictedTick();
        }
    }

    @Override
    public void setMultiblock(String id) {
        if (id == null && multiblockUUID != null) {
            SynchronizedTurbineData.clientRotationMap.remove(multiblockUUID);
        }

        super.setMultiblock(id);

        Coord4D coord = Coord4D.get(this).offset(EnumFacing.DOWN);
        TileEntity tile = coord.getTileEntity(world);
        if (tile instanceof TileEntityTurbineRotor rotor) {
            rotor.updateRotors();
        }
    }
}
