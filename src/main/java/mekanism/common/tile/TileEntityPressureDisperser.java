package mekanism.common.tile;

import mekanism.common.tile.prefab.TileEntityBasicBlock;

public class TileEntityPressureDisperser extends TileEntityBasicBlock {

    @Override
    public void doRestrictedTick() {
        //This block is only counted by its multiblock and does not do anything by itself
        if (getClass() == TileEntityPressureDisperser.class && playersUsing.isEmpty()) {
            doIdleTick();
        } else {
            super.doRestrictedTick();
        }
    }
}
