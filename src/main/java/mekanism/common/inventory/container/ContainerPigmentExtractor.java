package mekanism.common.inventory.container;

import mekanism.common.tile.machine.TileEntityPigmentExtractor;
import net.minecraft.entity.player.InventoryPlayer;

public class ContainerPigmentExtractor extends MekanismTileContainer<TileEntityPigmentExtractor> {

    public ContainerPigmentExtractor(InventoryPlayer inventory, TileEntityPigmentExtractor tile) {
        super(tile, inventory);
    }

}
