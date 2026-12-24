package mekanism.common.advancements;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import mekanism.common.Mekanism;
import net.minecraft.advancements.ICriterionTrigger;
import net.minecraft.advancements.PlayerAdvancements;
import net.minecraft.advancements.critereon.AbstractCriterionInstance;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.ResourceLocation;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Fires for players close to an SPS that changed a creature between its coils.
 */
public class SPSExperimentTrigger implements ICriterionTrigger<SPSExperimentTrigger.Instance> {

    private static final ResourceLocation ID = new ResourceLocation(Mekanism.MODID, "sps_experiment");
    private final Map<PlayerAdvancements, Listeners> listeners = Maps.newHashMap();

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public void addListener(PlayerAdvancements playerAdvancements, Listener<Instance> listener) {
        Listeners listenerSet = listeners.get(playerAdvancements);
        if (listenerSet == null) {
            listenerSet = new Listeners(playerAdvancements);
            listeners.put(playerAdvancements, listenerSet);
        }
        listenerSet.add(listener);
    }

    @Override
    public void removeListener(PlayerAdvancements playerAdvancements, Listener<Instance> listener) {
        Listeners listenerSet = listeners.get(playerAdvancements);
        if (listenerSet != null) {
            listenerSet.remove(listener);
            if (listenerSet.isEmpty()) {
                listeners.remove(playerAdvancements);
            }
        }
    }

    @Override
    public void removeAllListeners(PlayerAdvancements playerAdvancements) {
        listeners.remove(playerAdvancements);
    }

    @Override
    public Instance deserializeInstance(JsonObject json, JsonDeserializationContext context) {
        return new Instance(new ResourceLocation(JsonUtils.getString(json, "type")));
    }

    public void trigger(EntityPlayerMP player, ResourceLocation entityType) {
        Listeners listenerSet = listeners.get(player.getAdvancements());
        if (listenerSet != null) {
            listenerSet.trigger(entityType);
        }
    }

    public static class Instance extends AbstractCriterionInstance {

        private final ResourceLocation entityType;

        public Instance(ResourceLocation entityType) {
            super(ID);
            this.entityType = entityType;
        }

        public boolean test(ResourceLocation entityType) {
            return this.entityType.equals(entityType);
        }
    }

    private static class Listeners {

        private final PlayerAdvancements playerAdvancements;
        private final Set<Listener<Instance>> listeners = Sets.newHashSet();

        private Listeners(PlayerAdvancements playerAdvancements) {
            this.playerAdvancements = playerAdvancements;
        }

        private boolean isEmpty() {
            return listeners.isEmpty();
        }

        private void add(Listener<Instance> listener) {
            listeners.add(listener);
        }

        private void remove(Listener<Instance> listener) {
            listeners.remove(listener);
        }

        private void trigger(ResourceLocation entityType) {
            List<Listener<Instance>> toGrant = null;
            for (Listener<Instance> listener : listeners) {
                if (listener.getCriterionInstance().test(entityType)) {
                    if (toGrant == null) {
                        toGrant = Lists.newArrayList();
                    }
                    toGrant.add(listener);
                }
            }
            if (toGrant != null) {
                for (Listener<Instance> listener : toGrant) {
                    listener.grantCriterion(playerAdvancements);
                }
            }
        }
    }
}
