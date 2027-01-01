package mekanism.common.integration.appliedenergistics.qio;

import mekanism.api.qio.external.QIOCapabilities;
import mekanism.common.Mekanism;
import mekanism.common.tile.qio.TileEntityQIODashboard;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Lets the item, fluid and gas storage buses of AE2 and Mekanism Energistics use the QIO frequency of a dashboard, like Applied Mekanistics does
 * for Mekanism 10. The bus goes on the back of the dashboard.
 * <p>
 * The classes of this package come from MekanismCeu-AE-Upgrade by sddsd2332 (MIT License). When that mod is installed this bridge answers first,
 * so a dashboard never shows up twice in a network. Requires AE2, this package must not be loaded without it.
 */
public final class QIOStorageBridge {

    private static final ResourceLocation CAPABILITY_ID = new ResourceLocation(Mekanism.MODID, "qio_ae_storage");
    private static final Set<QIOStorageProvider> PROVIDERS =
          Collections.newSetFromMap(new WeakHashMap<>());

    private QIOStorageBridge() {
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.register(QIOStorageBridge.class);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void attachTileCapabilities(AttachCapabilitiesEvent<TileEntity> event) {
        if (event.getObject() instanceof TileEntityQIODashboard dashboard && QIOCapabilities.STORAGE_ACCESSOR != null) {
            event.addCapability(CAPABILITY_ID, new QIOStorageProvider(dashboard));
        }
    }

    static void activate(QIOStorageProvider provider) {
        synchronized (PROVIDERS) {
            PROVIDERS.add(provider);
        }
    }

    static void deactivate(QIOStorageProvider provider) {
        synchronized (PROVIDERS) {
            PROVIDERS.remove(provider);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        for (QIOStorageProvider provider : snapshotProviders()) {
            provider.tick();
        }
        QIOMountRegistry.flushPendingChanges();
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        if (event.getWorld().isRemote) {
            return;
        }
        for (QIOStorageProvider provider : snapshotProviders()) {
            if (provider.isForWorld(event.getWorld())) {
                provider.close();
            }
        }
        QIOMountRegistry.flushPendingChanges();
    }

    private static ArrayList<QIOStorageProvider> snapshotProviders() {
        synchronized (PROVIDERS) {
            return new ArrayList<>(PROVIDERS);
        }
    }
}
