package mekanism.generators.common.tile.turbine;

import mekanism.common.tile.prefab.TileEntityBasicBlock;

public class TileEntitySaturatingCondenser extends TileEntityBasicBlock {

    @Override
    public void doRestrictedTick() {
        //This block is only counted by its multiblock and does not do anything by itself
        if (getClass() == TileEntitySaturatingCondenser.class && playersUsing.isEmpty()) {
            doIdleTick();
        } else {
            super.doRestrictedTick();
        }
    }
}
