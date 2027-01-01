package mekanism.common.integration.appliedenergistics.qio;

import appeng.api.networking.IGridNode;
import appeng.api.networking.security.IActionHost;
import appeng.api.networking.security.IActionSource;
import appeng.core.worlddata.IWorldData;
import appeng.core.worlddata.IWorldPlayerData;
import appeng.core.worlddata.IWorldPlayerMapping;
import appeng.core.worlddata.WorldData;
import mekanism.common.Mekanism;
import net.minecraft.entity.player.EntityPlayer;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.UUID;

/**
 * Finds the player that owns a part of an ME network, for the security check of the dashboard.
 */
final class AEPlayerUUIDResolver {

    @Nullable
    private static Field mapping;
    private static boolean failed;

    private AEPlayerUUIDResolver() {
    }

    @Nullable
    static UUID resolve(IActionSource source) {
        EntityPlayer player = source.player().orElse(null);
        if (player != null) {
            return player.getUniqueID();
        }
        IActionHost machine = source.machine().orElse(null);
        IGridNode node = machine == null ? null : machine.getActionableNode();
        IWorldData data = WorldData.instance();
        if (node == null || node.getPlayerID() < 0 || data == null) {
            return null;
        }
        IWorldPlayerData players = data.playerData();
        EntityPlayer owner = players.getPlayerFromID(node.getPlayerID());
        return owner == null ? resolveOffline(players, node.getPlayerID()) : owner.getUniqueID();
    }

    /** AE2 knows the UUID of players that are offline, but its API has no way to ask for it. */
    @Nullable
    private static UUID resolveOffline(IWorldPlayerData players, int id) {
        if (failed) {
            return null;
        }
        try {
            if (mapping == null) {
                mapping = players.getClass().getDeclaredField("playerMapping");
                mapping.setAccessible(true);
            }
            return ((IWorldPlayerMapping) mapping.get(players)).get(id).orElse(null);
        } catch (ReflectiveOperationException | RuntimeException e) {
            failed = true;
            Mekanism.logger.warn("This AE2 version does not tell who owns an offline network. Private QIO dashboards only work with storage buses while the owner is online: {}", e.toString());
            return null;
        }
    }
}
