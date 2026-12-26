package mekanism.common.integration.appliedenergistics;

import appeng.api.AEApi;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.IPartHost;
import appeng.api.storage.IMEInventory;
import appeng.fluids.helper.IFluidInterfaceHost;
import appeng.helpers.IInterfaceHost;
import appeng.me.GridAccessException;
import appeng.me.helpers.AENetworkProxy;
import appeng.me.helpers.MachineSource;
import com.mekeng.github.common.me.data.IAEGasStack;
import com.mekeng.github.common.me.duality.IGasInterfaceHost;
import com.mekeng.github.common.me.storage.IGasStorageChannel;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;
import mekanism.api.gas.IGasHandler;
import mekanism.common.Mekanism;
import mekanism.common.capabilities.Capabilities;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Lets the dual interfaces of AE2 Fluid Crafting, which only take items and fluids, accept gas. The gas goes straight to the ME network, like the
 * items and fluids that are pushed into an interface. Interfaces that handle gas on their own are left alone.
 * <p>
 * Requires AE2 and Mekanism Energistics, this class must not be loaded without them.
 */
public final class DualInterfaceGasHandler {

    private static final ResourceLocation NAME = new ResourceLocation(Mekanism.MODID, "dual_interface_gas");

    private DualInterfaceGasHandler() {
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new DualInterfaceGasHandler());
    }

    @SubscribeEvent
    public void attachCapabilities(AttachCapabilitiesEvent<TileEntity> event) {
        TileEntity tile = event.getObject();
        //The parts of a cable can change at any time, so they are looked up on use
        if (tile instanceof IPartHost || isDualInterface(tile)) {
            event.addCapability(NAME, new Provider(tile));
        }
    }

    private static boolean isDualInterface(@Nullable Object host) {
        return host instanceof IInterfaceHost && host instanceof IFluidInterfaceHost && !(host instanceof IGasInterfaceHost);
    }

    private static final class Provider implements ICapabilityProvider {

        private final TileEntity tile;
        private final NetworkGasHandler[] handlers = new NetworkGasHandler[EnumFacing.VALUES.length];

        private Provider(TileEntity tile) {
            this.tile = tile;
        }

        @Nullable
        private IFluidInterfaceHost getHost(@Nullable EnumFacing side) {
            if (side == null) {
                return null;
            }
            Object host = tile;
            if (tile instanceof IPartHost partHost) {
                host = partHost.getPart(side);
            }
            return isDualInterface(host) ? (IFluidInterfaceHost) host : null;
        }

        @Override
        public boolean hasCapability(@Nonnull Capability<?> capability, @Nullable EnumFacing side) {
            return capability == Capabilities.GAS_HANDLER_CAPABILITY && getHost(side) != null;
        }

        @Nullable
        @Override
        public <T> T getCapability(@Nonnull Capability<T> capability, @Nullable EnumFacing side) {
            if (capability != Capabilities.GAS_HANDLER_CAPABILITY) {
                return null;
            }
            IFluidInterfaceHost host = getHost(side);
            if (host == null) {
                return null;
            }
            NetworkGasHandler handler = handlers[side.ordinal()];
            if (handler == null || handler.host != host) {
                handlers[side.ordinal()] = handler = new NetworkGasHandler(host);
            }
            return Capabilities.GAS_HANDLER_CAPABILITY.cast(handler);
        }
    }

    private static final class NetworkGasHandler implements IGasHandler {

        private final IFluidInterfaceHost host;
        private final IActionSource source;
        private boolean inserting;

        private NetworkGasHandler(IFluidInterfaceHost host) {
            this.host = host;
            this.source = new MachineSource(host);
        }

        @Override
        public int receiveGas(EnumFacing side, GasStack stack, boolean doTransfer) {
            //A storage bus can point back at this interface
            if (inserting || stack == null || stack.getGas() == null || stack.amount <= 0) {
                return 0;
            }
            AENetworkProxy proxy = host.getProxy();
            if (proxy == null || !proxy.isActive()) {
                return 0;
            }
            inserting = true;
            try {
                IGasStorageChannel channel = AEApi.instance().storage().getStorageChannel(IGasStorageChannel.class);
                IAEGasStack toInsert = channel.createStack(stack);
                if (toInsert == null) {
                    return 0;
                }
                IMEInventory<IAEGasStack> storage = proxy.getStorage().getInventory(channel);
                IAEGasStack remainder = AEApi.instance().storage().poweredInsert(proxy.getEnergy(), storage, toInsert, source,
                        doTransfer ? Actionable.MODULATE : Actionable.SIMULATE);
                return remainder == null ? stack.amount : (int) Math.max(0, stack.amount - remainder.getStackSize());
            } catch (GridAccessException e) {
                //The interface left its network
                return 0;
            } finally {
                inserting = false;
            }
        }

        @Override
        public GasStack drawGas(EnumFacing side, int amount, boolean doTransfer) {
            return null;
        }

        @Override
        public boolean canReceiveGas(EnumFacing side, Gas type) {
            return type == null || receiveGas(side, new GasStack(type, 1), false) > 0;
        }

        @Override
        public boolean canDrawGas(EnumFacing side, Gas type) {
            return false;
        }
    }
}
