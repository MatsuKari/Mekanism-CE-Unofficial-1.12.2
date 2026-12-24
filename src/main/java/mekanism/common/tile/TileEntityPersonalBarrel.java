package mekanism.common.tile;

import io.netty.buffer.ByteBuf;
import mekanism.api.TileNetworkList;
import mekanism.common.Mekanism;
import mekanism.common.base.IActiveState;
import mekanism.common.util.MekanismUtils;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.Vec3i;
import net.minecraftforge.fml.common.FMLCommonHandler;

import javax.annotation.Nonnull;

/**
 * A personal chest that can face any direction, has a full block as its shape and can be opened with a block above it.
 */
public class TileEntityPersonalBarrel extends TileEntityPersonalChest implements IActiveState {

    private boolean isActive;

    public TileEntityPersonalBarrel() {
        super("PersonalBarrel");
    }

    @Override
    protected void updateLid() {
        if (!world.isRemote) {
            setActive(!playersUsing.isEmpty());
        }
    }

    @Override
    public boolean getActive() {
        return isActive;
    }

    @Override
    public void setActive(boolean active) {
        if (isActive != active) {
            isActive = active;
            if (world != null && !world.isRemote) {
                playSound(active ? SoundEvents.BLOCK_CHEST_OPEN : SoundEvents.BLOCK_CHEST_CLOSE);
                Mekanism.packetHandler.sendUpdatePacket(this);
            }
        }
    }

    private void playSound(SoundEvent sound) {
        Vec3i direction = facing == null ? EnumFacing.UP.getDirectionVec() : facing.getDirectionVec();
        world.playSound(null, pos.getX() + 0.5 + direction.getX() / 2.0, pos.getY() + 0.5 + direction.getY() / 2.0, pos.getZ() + 0.5 + direction.getZ() / 2.0,
                sound, SoundCategory.BLOCKS, 0.5F, world.rand.nextFloat() * 0.1F + 0.9F);
    }

    @Override
    public void handlePacketData(ByteBuf dataStream) {
        super.handlePacketData(dataStream);
        if (FMLCommonHandler.instance().getEffectiveSide().isClient()) {
            boolean newActive = dataStream.readBoolean();
            if (newActive != isActive) {
                isActive = newActive;
                MekanismUtils.updateBlock(world, getPos());
            }
        }
    }

    @Override
    public TileNetworkList getNetworkedData(TileNetworkList data) {
        super.getNetworkedData(data);
        data.add(isActive);
        return data;
    }

    @Override
    public boolean canSetFacing(@Nonnull EnumFacing facing) {
        return true;
    }

    @Override
    public boolean renderUpdate() {
        return false;
    }

    @Override
    public boolean lightUpdate() {
        return false;
    }

    @Override
    public boolean shouldRenderInPass(int pass) {
        //The barrel is a plain block model, it must not use the renderer of the chest
        return false;
    }
}
