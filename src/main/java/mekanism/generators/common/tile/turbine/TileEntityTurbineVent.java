package mekanism.generators.common.tile.turbine;

import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.common.capabilities.holder.fluid.IFluidTankHolder;
import mekanism.common.capabilities.holder.fluid.ProxiedFluidTankHolder;
import mekanism.common.util.CapabilityUtils;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.PipeUtils;
import mekanism.generators.common.content.turbine.TurbineVentFluidTank;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;

import java.util.Collections;

public class TileEntityTurbineVent extends TileEntityTurbineCasing {

    public TurbineVentFluidTank ventTank;

    public TileEntityTurbineVent() {
        super("TurbineVent");
        ventTank = new TurbineVentFluidTank(this);
        initializeInventorySlots();
    }

    @Override
    protected IFluidTankHolder getInitialFluidTanks(IContentsListener listener) {
        return ProxiedFluidTankHolder.create(
                side -> false,
                side -> isFormed(),
                side -> isFormed() ? Collections.singletonList(ventTank) : Collections.emptyList()
        );
    }

    private boolean isFormed() {
        return (!isRemote() && structure != null && structure.isFormed()) || (isRemote() && clientHasStructure);
    }


    @Override
    protected boolean isPassiveCasing() {
        return getClass() == TileEntityTurbineVent.class && (world.isRemote || getExternalTileSides() == 0);
    }

    @Override
    public void onUpdateServer() {
        super.onUpdateServer();
        ejectWater();
    }

    protected void ejectWater() {
        if (structure == null || !structure.isFormed() || structure.getVentWaterAmount() <= 0) {
            return;
        }
        int externalSides = getExternalTileSides();
        if (externalSides == 0) {
            return;
        }
        for (EnumFacing side : EnumFacing.VALUES) {
            if ((externalSides & 1 << side.ordinal()) == 0) {
                continue;
            }
            FluidStack fluidStack = ventTank.getFluid();
            if (fluidStack == null) {
                return;
            }
            TileEntity tile = MekanismUtils.getTileEntity(getWorld(), getPos().offset(side));
            IFluidHandler handler = tile == null ? null : CapabilityUtils.getCapability(tile, CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side.getOpposite());
            if (handler != null && PipeUtils.canFill(handler, fluidStack)) {
                int filled = handler.fill(fluidStack, true);
                if (filled > 0) {
                    ventTank.extract(filled, Action.EXECUTE, AutomationType.INTERNAL);
                }
            }
        }
    }
}
