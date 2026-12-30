package mekanism.common.integration.appliedenergistics;

import appeng.api.parts.IPartHost;
import appeng.helpers.IInterfaceHost;
import mekanism.api.gas.IGasHandler;
import mekanism.common.Mekanism;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.tile.prefab.TileEntityBasicBlock;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;

/**
 * The interface terminals of AE2 group the interfaces by the machine they face, but AE2 only knows machines that take items. Interfaces at a
 * machine that only takes gas or fluid were listed as "Nothing".
 * <p>
 * Called from DualityInterface, see MekanismCoreTransformer. This class must not be loaded without AE2.
 */
public final class InterfaceNames {

    private static boolean failed;

    private InterfaceNames() {
    }

    /**
     * @param original name that AE2 uses when it found no machine
     */
    public static String getMachineName(String original, IInterfaceHost host) {
        if (failed) {
            return original;
        }
        try {
            String name = findMachine(host);
            return name == null ? original : name;
        } catch (RuntimeException | LinkageError e) {
            //The terminal has to open even when another mod breaks this
            failed = true;
            Mekanism.logger.error("Failed to find the machine of an ME Interface", e);
            return original;
        }
    }

    private static String findMachine(IInterfaceHost host) {
        TileEntity hostTile = host.getTileEntity();
        World world = hostTile == null ? null : hostTile.getWorld();
        if (world == null) {
            return null;
        }
        for (EnumFacing direction : host.getTargets()) {
            BlockPos pos = hostTile.getPos().offset(direction);
            TileEntity tile = world.isBlockLoaded(pos) ? world.getTileEntity(pos) : null;
            if (tile == null || !isMachine(tile, direction.getOpposite())) {
                continue;
            }
            IBlockState state = world.getBlockState(pos);
            Block block = state.getBlock();
            ItemStack stack = new ItemStack(block, 1, block.damageDropped(state));
            return stack.getItem() == Items.AIR ? block.getTranslationKey() : stack.getItem().getTranslationKey(stack);
        }
        return null;
    }

    private static boolean isMachine(TileEntity tile, EnumFacing side) {
        if (tile instanceof IInterfaceHost || tile instanceof IPartHost) {
            return false;
        }
        if (tile.hasCapability(Capabilities.GAS_HANDLER_CAPABILITY, side)) {
            IGasHandler handler = tile.getCapability(Capabilities.GAS_HANDLER_CAPABILITY, side);
            //Tubes are not machines
            return handler != null && !tile.hasCapability(Capabilities.GRID_TRANSMITTER_CAPABILITY, side);
        }
        return tile instanceof TileEntityBasicBlock && tile.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side);
    }
}
