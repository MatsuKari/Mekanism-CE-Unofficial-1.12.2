package mekanism.common.inventory.container;

import mekanism.common.tile.machine.TileEntityPigmentMixer;
import net.minecraft.entity.player.InventoryPlayer;

public class ContainerPigmentMixer extends MekanismTileContainer<TileEntityPigmentMixer> {

    public ContainerPigmentMixer(InventoryPlayer inventory, TileEntityPigmentMixer tile) {
        super(tile, inventory);
    }

}
