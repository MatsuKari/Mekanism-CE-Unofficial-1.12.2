package mekanism.common.inventory.container;

import mekanism.common.tile.machine.TileEntityPaintingMachine;
import net.minecraft.entity.player.InventoryPlayer;

public class ContainerPaintingMachine extends MekanismTileContainer<TileEntityPaintingMachine> {

    public ContainerPaintingMachine(InventoryPlayer inventory, TileEntityPaintingMachine tile) {
        super(tile, inventory);
    }

}
