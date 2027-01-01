package mekanism.common.integration.appliedenergistics.qio;

import appeng.api.AEApi;
import appeng.api.storage.IStorageChannel;
import mekanism.api.Action;
import mekanism.api.qio.external.IQIOStorageView;
import mekanism.api.qio.external.QIOStorageEntry;
import mekanism.api.qio.resource.QIOResourceCodec;
import mekanism.api.qio.resource.QIOResourceCodecRegistry;
import mekanism.api.qio.resource.QIOResourceDescriptor;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import thaumcraft.api.aspects.Aspect;
import thaumicenergistics.api.storage.IAEEssentiaStack;
import thaumicenergistics.api.storage.IEssentiaStorageChannel;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * Essentia of Thaumic Energistics in the essentia drives of MekanismCeu-QIO-Storage.
 */
final class QIOEssentiaMonitor extends QIOMEMonitor<IAEEssentiaStack> {

    /** The resource type that MekanismCeu-QIO-Storage registers, its payload is the tag of the aspect. */
    private static final ResourceLocation CODEC = new ResourceLocation("mekceuqiostorage", "thaumcraft_essentia");
    private static final String ASPECT = "key";

    private final QIOResourceCodec<?> codec;
    private final Map<Aspect, QIOResourceDescriptor> descriptors = new HashMap<>();

    private QIOEssentiaMonitor(QIOStorageMonitorable owner, IStorageChannel<IAEEssentiaStack> channel, QIOResourceCodec<?> codec) {
        super(owner, channel, null);
        this.codec = codec;
    }

    /** Null if nothing in the QIO can hold essentia. */
    @Nullable
    static QIOEssentiaMonitor create(QIOStorageMonitorable owner) {
        QIOResourceCodec<?> codec = QIOResourceCodecRegistry.INSTANCE.get(CODEC);
        return codec == null ? null : new QIOEssentiaMonitor(owner, AEApi.instance().storage().getStorageChannel(IEssentiaStorageChannel.class), codec);
    }

    @Override
    protected boolean matches(QIOStorageEntry entry) {
        return CODEC.equals(entry.getDescriptor().getCodecId());
    }

    @Override
    protected boolean isValidInput(IAEEssentiaStack stack) {
        return stack != null && stack.getAspect() != null;
    }

    @Nullable
    @Override
    protected IAEEssentiaStack toAEStack(QIOStorageEntry entry, long amount) {
        //Null if the mod that added the aspect is gone
        Aspect aspect = Aspect.getAspect(entry.getDescriptor().getPayload().getString(ASPECT));
        IAEEssentiaStack stack = aspect == null ? null : getChannel().createStack(aspect);
        return stack == null ? null : stack.setStackSize(amount);
    }

    @Override
    protected long insert(IQIOStorageView view, IAEEssentiaStack stack, long amount, Action action) {
        QIOResourceDescriptor descriptor = getDescriptor(stack.getAspect());
        return descriptor.isResolved() ? view.insert(descriptor, amount, action) : 0;
    }

    @Override
    protected long extract(IQIOStorageView view, IAEEssentiaStack stack, long amount, Action action) {
        return view.extract(getDescriptor(stack.getAspect()), amount, action);
    }

    private QIOResourceDescriptor getDescriptor(Aspect aspect) {
        return descriptors.computeIfAbsent(aspect, key -> {
            NBTTagCompound payload = new NBTTagCompound();
            payload.setString(ASPECT, key.getTag());
            return QIOResourceDescriptor.persisted(CODEC, codec.getFamily(), codec.getCodecVersion(), codec.getStorageUnitsPerUnit(), payload);
        });
    }
}
