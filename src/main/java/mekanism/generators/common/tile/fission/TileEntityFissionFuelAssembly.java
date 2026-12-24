package mekanism.generators.common.tile.fission;

import mekanism.common.multiblock.TileEntityInternalMultiblock;

public class TileEntityFissionFuelAssembly extends TileEntityInternalMultiblock {

    @Override
    public void doRestrictedTick() {
        //This block is only counted by its multiblock and does not do anything by itself
        if (getClass() == TileEntityFissionFuelAssembly.class && playersUsing.isEmpty()) {
            doIdleTick();
        } else {
            super.doRestrictedTick();
        }
    }
}
