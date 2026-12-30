package mekanism.common.tile.multiblock;

import io.netty.buffer.ByteBuf;
import mekanism.api.*;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.energy.IStrictEnergyAcceptor;
import mekanism.api.energy.IStrictEnergyStorage;
import mekanism.api.gas.IExtendedGasTank;
import mekanism.api.text.TextComponentGroup;
import mekanism.api.transmitters.TransmissionType;
import mekanism.common.Mekanism;
import mekanism.common.MekanismLang;
import mekanism.common.base.IActiveState;
import mekanism.common.base.IComparatorSupport;
import mekanism.common.capabilities.CapabilityWrapperManager;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.energy.ProxiedEnergyContainerHolder;
import mekanism.common.capabilities.holder.gas.IGasTankHolder;
import mekanism.common.capabilities.holder.gas.ProxiedGasTankHolder;
import mekanism.common.config.MekanismConfig;
import mekanism.common.integration.computer.IComputerIntegration;
import mekanism.common.integration.forgeenergy.ForgeEnergyIntegration;
import mekanism.common.util.GasUtils;
import mekanism.common.util.MekanismUtils;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fml.common.FMLCommonHandler;

import javax.annotation.Nonnull;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;

public class TileEntitySPSPort extends TileEntitySPSCasing implements IConfigurable, IActiveState, IStrictEnergyStorage, IStrictEnergyAcceptor, IEnergyContainer, IComputerIntegration, IComparatorSupport {

    private static final String[] methods = new String[]{"isFormed", "getInput", "getInputCapacity", "getOutput", "getOutputCapacity", "getProcessRate", "getCoils",
                                                         "getMode", "setMode"};

    private boolean outputMode;
    private double energy;
    private final CapabilityWrapperManager<TileEntitySPSPort, SPSPortForgeEnergyStorage> forgeEnergyManager = new CapabilityWrapperManager<>(TileEntitySPSPort.class, SPSPortForgeEnergyStorage.class);

    public TileEntitySPSPort() {
        super("SpsPort");
        initializeInventorySlots();
    }

    @Override
    protected IGasTankHolder getInitialGasTanks(IContentsListener listener) {
        return ProxiedGasTankHolder.create(
                side -> isFormed() && !outputMode,
                side -> isFormed() && outputMode,
                this::getSPSGasTanks
        );
    }

    @Override
    protected IEnergyContainerHolder getInitialEnergyContainers(IContentsListener listener) {
        return ProxiedEnergyContainerHolder.create(
                side -> side != null && canReceiveEnergy(side),
                side -> false,
                side -> Collections.singletonList(this)
        );
    }

    private List<IExtendedGasTank> getSPSGasTanks(EnumFacing side) {
        if (!isFormed()) {
            return Collections.emptyList();
        }
        return outputMode ? Collections.singletonList(structure.outputTank) : Collections.singletonList(structure.inputTank);
    }

    private boolean isFormed() {
        return structure != null && structure.isFormed();
    }

    @Override
    public void onUpdateServer() {
        super.onUpdateServer();
        if (isFormed() && outputMode) {
            EnumFacing innerSide = structure.getPortInnerSide(Coord4D.get(this));
            if (innerSide != null) {
                GasUtils.emit(EnumSet.of(innerSide.getOpposite()), structure.outputTank, this);
            }
        }
        if (isFormed() && energy > 0) {
            Coord4D portPos = Coord4D.get(this);
            if (structure.canSupplyPortEnergy(portPos)) {
                double toSupply = energy;
                structure.addEnergy(portPos, toSupply);
                extract(toSupply, Action.EXECUTE, AutomationType.INTERNAL);
            }
        }
        wakeOutputAcceptors(isFormed() && outputMode ? structure.outputTank.getStored() : 0);
        updateSharedComparatorSignal();
    }

    @Override
    public boolean isComparatorInput(TransmissionType type) {
        return type == TransmissionType.GAS;
    }

    @Override
    public int getRedstoneLevel() {
        return structure == null ? 0 : structure.getCurrentRedstoneLevel();
    }

    @Override
    public int getCurrentRedstoneLevel() {
        return supportsComparator() ? getRedstoneLevel() : 0;
    }

    @Override
    public String[] getMethods() {
        return methods;
    }

    @Override
    public Object[] invoke(int method, Object[] arguments) throws NoSuchMethodException {
        if (method == 0) {
            return new Object[]{isFormed()};
        } else if (method == 7) {
            return new Object[]{outputMode};
        } else if (method == 8) {
            if (arguments.length == 0 || !(arguments[0] instanceof Boolean output)) {
                return new Object[]{"Expected true for output or false for input."};
            }
            //Computers do not call from the server thread
            Mekanism.EXECUTE_MANAGER.addSyncTask(() -> changeMode(output));
            return new Object[]{output};
        } else if (!isFormed()) {
            return new Object[]{"Unformed"};
        }
        return switch (method) {
            case 1 -> new Object[]{structure.inputTank.getStored()};
            case 2 -> new Object[]{structure.inputTank.getCapacity()};
            case 3 -> new Object[]{structure.outputTank.getStored()};
            case 4 -> new Object[]{structure.outputTank.getCapacity()};
            case 5 -> new Object[]{structure.getProcessRate()};
            case 6 -> new Object[]{structure.portToCoilMap.size()};
            default -> throw new NoSuchMethodException();
        };
    }

    private void changeMode(boolean output) {
        if (outputMode != output) {
            setActive(output);
            Mekanism.packetHandler.sendUpdatePacket(this);
            markNoUpdateSync();
            //Tubes and cables next to the port have to notice what it accepts now
            MekanismUtils.notifyLoadedNeighborsOfTileChange(world, Coord4D.get(this));
        }
    }

    @Override
    public double getEnergy() {
        return energy;
    }

    @Override
    public void setEnergy(double energy) {
        double clamped = Math.max(0, Math.min(energy, getMaxEnergy()));
        if (this.energy != clamped) {
            this.energy = clamped;
            markNoUpdateSync();
        }
    }

    @Override
    public double getMaxEnergy() {
        return MekanismConfig.current().general.spsPortEnergyCapacity.val();
    }

    @Override
    public double acceptEnergy(EnumFacing side, double amount, boolean simulate) {
        if (amount <= 0 || !canReceiveEnergy(side)) {
            return 0;
        }
        return amount - insert(amount, Action.get(!simulate), AutomationType.handler(side));
    }

    @Override
    public boolean canReceiveEnergy(EnumFacing side) {
        return !outputMode;
    }

    @Override
    public boolean hasCapability(@Nonnull Capability<?> capability, EnumFacing side) {
        if (capability == CapabilityEnergy.ENERGY) {
            return true;
        }
        return super.hasCapability(capability, side);
    }

    @Override
    public <T> T getCapability(@Nonnull Capability<T> capability, EnumFacing side) {
        if (capability == CapabilityEnergy.ENERGY) {
            return CapabilityEnergy.ENERGY.cast(forgeEnergyManager.getWrapper(this, side));
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void readCustomNBT(NBTTagCompound nbtTags) {
        super.readCustomNBT(nbtTags);
        outputMode = nbtTags.getBoolean("spsOutputMode");
        energy = nbtTags.getDouble("spsPortEnergy");
    }

    @Override
    public void writeCustomNBT(NBTTagCompound nbtTags) {
        super.writeCustomNBT(nbtTags);
        nbtTags.setBoolean("spsOutputMode", outputMode);
        nbtTags.setDouble("spsPortEnergy", energy);
    }

    @Override
    public TileNetworkList getNetworkedData(TileNetworkList data) {
        super.getNetworkedData(data);
        data.add(outputMode);
        return data;
    }

    @Override
    public void handlePacketData(ByteBuf dataStream) {
        super.handlePacketData(dataStream);
        if (FMLCommonHandler.instance().getEffectiveSide().isClient()) {
            boolean prevMode = outputMode;
            outputMode = dataStream.readBoolean();
            if (prevMode != outputMode) {
                MekanismUtils.updateBlock(world, getPos());
            }
        }
    }

    @Override
    public EnumActionResult onSneakRightClick(EntityPlayer player, EnumFacing side) {
        if (!isRemote()) {
            changeMode(!outputMode);
            player.sendMessage(new TextComponentGroup().string(Mekanism.LOG_TAG + " ", TextFormatting.DARK_BLUE)
                    .component(MekanismLang.SPS_PORT_MODE.translateColored(EnumColor.GREY, new TextComponentTranslation(outputMode ? "gui.output" : "gui.input"))));
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public EnumActionResult onRightClick(EntityPlayer player, EnumFacing side) {
        return EnumActionResult.PASS;
    }

    @Override
    public boolean getActive() {
        return outputMode;
    }

    @Override
    public void setActive(boolean active) {
        outputMode = active;
    }

    @Override
    public boolean renderUpdate() {
        return true;
    }

    @Override
    public boolean lightUpdate() {
        return false;
    }

    public static class SPSPortForgeEnergyStorage implements IEnergyStorage {

        private final TileEntitySPSPort tile;
        private final EnumFacing side;

        public SPSPortForgeEnergyStorage(TileEntitySPSPort tile, EnumFacing side) {
            this.tile = tile;
            this.side = side;
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            return ForgeEnergyIntegration.toForge(tile.acceptEnergy(side, ForgeEnergyIntegration.fromForge(maxReceive), simulate));
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return ForgeEnergyIntegration.toForge(tile.getEnergy());
        }

        @Override
        public int getMaxEnergyStored() {
            return ForgeEnergyIntegration.toForge(tile.getMaxEnergy());
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return tile.canReceiveEnergy(side);
        }
    }
}
