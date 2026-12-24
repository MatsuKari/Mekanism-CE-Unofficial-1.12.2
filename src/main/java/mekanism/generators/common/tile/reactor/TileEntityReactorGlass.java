package mekanism.generators.common.tile.reactor;

import mekanism.generators.common.tile.fission.TileEntityFissionReactorCasing;
import net.minecraft.tileentity.TileEntity;

public class TileEntityReactorGlass extends TileEntityReactorBlock {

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
    public boolean connectsTo(TileEntity neighbor) {
        return super.connectsTo(neighbor) || neighbor instanceof TileEntityFissionReactorCasing;
    }
}
