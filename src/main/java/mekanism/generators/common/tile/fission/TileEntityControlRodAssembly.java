package mekanism.generators.common.tile.fission;

import mekanism.common.multiblock.TileEntityInternalMultiblock;

public class TileEntityControlRodAssembly extends TileEntityInternalMultiblock {

    @Override
    public void doRestrictedTick() {
        //This block is only counted by its multiblock and does not do anything by itself
        if (getClass() == TileEntityControlRodAssembly.class && playersUsing.isEmpty()) {
            doIdleTick();
        } else {
            super.doRestrictedTick();
        }
    }
}
