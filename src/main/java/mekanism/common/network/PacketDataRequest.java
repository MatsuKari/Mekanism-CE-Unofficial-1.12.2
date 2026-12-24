package mekanism.common.network;

import io.netty.buffer.ByteBuf;
import mekanism.api.Coord4D;
import mekanism.api.transmitters.IGridTransmitter;
import mekanism.common.Mekanism;
import mekanism.common.PacketHandler;
import mekanism.common.base.ITileNetwork;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.network.PacketDataRequest.DataRequestMessage;
import mekanism.common.network.PacketTileEntity.TileEntityMessage;
import mekanism.common.tile.multiblock.TileEntityMultiblock;
import mekanism.common.util.CapabilityUtils;
import mekanism.common.util.SecurityUtils;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.WeakHashMap;

import javax.annotation.Nullable;

public class PacketDataRequest implements IMessageHandler<DataRequestMessage, IMessage> {

    //Server thread only
    private static final Map<EntityPlayer, RequestLimiter> requestLimiters = new WeakHashMap<>();

    @Override
    public IMessage onMessage(DataRequestMessage message, MessageContext context) {
        EntityPlayer player = PacketHandler.getPlayer(context);
        if (player == null) {
            return null;
        }
        PacketHandler.handlePacket(() -> {
            World worldServer = DimensionManager.getWorld(message.coord4D.dimensionId);
            if (worldServer == null || player.world != worldServer) {
                return;
            }
            if (requestLimiters.computeIfAbsent(player, ignored -> new RequestLimiter())
                    .allow(message.coord4D, worldServer.getTotalWorldTime())) {
                answer(player, worldServer, message.coord4D);
            }
        }, player);
        return null;
    }

    private static void answer(EntityPlayer player, World world, Coord4D coord) {
        TileEntity tileEntity = coord.getTileEntity(world);
        if (tileEntity == null || !SecurityUtils.canAccess(player, tileEntity)) {
            return;
        }
        if (tileEntity instanceof TileEntityMultiblock<?> multiblock) {
            multiblock.sendStructure = true;
        }
        if (CapabilityUtils.hasCapability(tileEntity, Capabilities.GRID_TRANSMITTER_CAPABILITY, null)) {
            IGridTransmitter<?, ?, ?> transmitter = CapabilityUtils.getCapability(tileEntity, Capabilities.GRID_TRANSMITTER_CAPABILITY, null);
            if (transmitter != null) {
                transmitter.setRequestsUpdate();
                if (transmitter.hasTransmitterNetwork()) {
                    transmitter.getTransmitterNetwork().addUpdate(player);
                }
            }
        }
        if (CapabilityUtils.hasCapability(tileEntity, Capabilities.TILE_NETWORK_CAPABILITY, null)) {
            ITileNetwork network = CapabilityUtils.getCapability(tileEntity, Capabilities.TILE_NETWORK_CAPABILITY, null);
            if (network != null) {
                Mekanism.packetHandler.sendTo(new TileEntityMessage(tileEntity, network.getNetworkedData()), (EntityPlayerMP) player);
            }
        }
    }

    /**
     * Answers the requests that did not fit into an earlier tick. A client asks only once per tile entity, so dropping them would
     * leave parts of the area without their data: a single large multiblock has more casings than one tick may answer.
     */
    public static void tickDeferredRequests() {
        for (Map.Entry<EntityPlayer, RequestLimiter> entry : requestLimiters.entrySet()) {
            RequestLimiter limiter = entry.getValue();
            if (limiter.hasDeferred()) {
                EntityPlayer player = entry.getKey();
                World world = player.world;
                if (player.isDead || world == null || !world.playerEntities.contains(player)) {
                    limiter.clearDeferred();
                    continue;
                }
                Coord4D coord;
                while ((coord = limiter.pollDeferred(world.getTotalWorldTime())) != null) {
                    if (coord.dimensionId == world.provider.getDimension()) {
                        answer(player, world, coord);
                    }
                }
            }
        }
    }

    public static void clearDeferredRequests() {
        requestLimiters.clear();
    }

    static final class RequestLimiter {

        private static final int MAX_REQUESTS_PER_TICK = 512;
        private static final int SAME_COORD_COOLDOWN_TICKS = 5;
        private static final int MAX_TRACKED_COORDS = 2_048;
        private static final int MAX_DEFERRED = 32_768;

        private final Map<Coord4D, Long> recentCoordinates = new LinkedHashMap<Coord4D, Long>(64, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Coord4D, Long> eldest) {
                return size() > MAX_TRACKED_COORDS;
            }
        };
        private long requestTick = Long.MIN_VALUE;
        private int requestsThisTick;
        private final LinkedHashSet<Coord4D> deferred = new LinkedHashSet<>();

        boolean hasDeferred() {
            return !deferred.isEmpty();
        }

        void clearDeferred() {
            deferred.clear();
        }

        /**
         * @return the next deferred request that may be answered in this tick, or null
         */
        @Nullable
        Coord4D pollDeferred(long tick) {
            Iterator<Coord4D> iterator = deferred.iterator();
            while (iterator.hasNext()) {
                if (requestTick == tick && requestsThisTick >= MAX_REQUESTS_PER_TICK) {
                    return null;
                }
                Coord4D coord = iterator.next();
                iterator.remove();
                if (allow(coord, tick)) {
                    return coord;
                }
            }
            return null;
        }

        boolean allow(Coord4D coord, long tick) {
            if (requestTick != tick) {
                requestTick = tick;
                requestsThisTick = 0;
            }
            Long lastRequest = recentCoordinates.get(coord);
            if (lastRequest != null && tick >= lastRequest && tick - lastRequest < SAME_COORD_COOLDOWN_TICKS) {
                return false;
            }
            if (requestsThisTick >= MAX_REQUESTS_PER_TICK) {
                if (deferred.size() < MAX_DEFERRED) {
                    deferred.add(new Coord4D(coord.x, coord.y, coord.z, coord.dimensionId));
                }
                return false;
            }
            requestsThisTick++;
            recentCoordinates.put(new Coord4D(coord.x, coord.y, coord.z, coord.dimensionId), tick);
            return true;
        }
    }

    public static class DataRequestMessage implements IMessage {

        public Coord4D coord4D;

        public DataRequestMessage() {
        }

        public DataRequestMessage(Coord4D coord) {
            coord4D = coord;
        }

        @Override
        public void toBytes(ByteBuf dataStream) {
            coord4D.write(dataStream);
        }

        @Override
        public void fromBytes(ByteBuf dataStream) {
            coord4D = Coord4D.read(dataStream);
        }
    }
}
