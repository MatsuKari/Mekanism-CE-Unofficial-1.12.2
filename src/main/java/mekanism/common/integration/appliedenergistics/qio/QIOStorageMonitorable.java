package mekanism.common.integration.appliedenergistics.qio;

import appeng.api.AEApi;
import appeng.api.networking.IGrid;
import appeng.api.networking.security.IActionSource;
import appeng.api.storage.IMEMonitor;
import appeng.api.storage.IStorageChannel;
import appeng.api.storage.IStorageMonitorable;
import appeng.api.storage.channels.IFluidStorageChannel;
import appeng.api.storage.channels.IItemStorageChannel;
import appeng.api.storage.data.IAEStack;
import mekanism.api.qio.external.IQIOStorageListener;
import mekanism.api.qio.external.IQIOStorageView;
import mekanism.api.qio.external.QIOStorageChangeBatch;
import mekanism.api.qio.external.QIOStorageSnapshot;
import mekanism.common.integration.MekanismHooks;
import mekanism.common.tile.qio.TileEntityQIODashboard;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.common.Loader;

import javax.annotation.Nullable;
import java.util.UUID;

final class QIOStorageMonitorable implements IStorageMonitorable, IQIOStorageListener {

    private final TileEntityQIODashboard dashboard;
    private final EnumFacing side;
    private final QIOItemMonitor itemMonitor;
    private final QIOFluidMonitor fluidMonitor;
    /** Needs the gas channel of Mekanism Energistics. */
    @Nullable
    private final QIOMEMonitor<?> gasMonitor;
    /** Needs the essentia channel of Thaumic Energistics and the essentia drives of MekanismCeu-QIO-Storage. */
    @Nullable
    private final QIOMEMonitor<?> essentiaMonitor;
    private IActionSource actionSource;
    @Nullable
    private UUID requester;
    private IGrid grid;
    @Nullable
    private IQIOStorageView view;
    private boolean closed;

    QIOStorageMonitorable(TileEntityQIODashboard dashboard, EnumFacing side, IActionSource actionSource,
          @Nullable UUID requester, @Nullable IGrid grid, @Nullable IQIOStorageView view) {
        this.dashboard = dashboard;
        this.side = side;
        this.actionSource = actionSource;
        this.requester = requester;
        this.grid = grid;
        this.itemMonitor = new QIOItemMonitor(this,
              AEApi.instance().storage().getStorageChannel(IItemStorageChannel.class));
        this.fluidMonitor = new QIOFluidMonitor(this,
              AEApi.instance().storage().getStorageChannel(IFluidStorageChannel.class));
        this.gasMonitor = Loader.isModLoaded(MekanismHooks.MEKANISM_ENERGISTICS_MOD_ID) ? QIOGasMonitor.create(this) : null;
        this.essentiaMonitor = Loader.isModLoaded(MekanismHooks.THAUMIC_ENERGISTICS_MOD_ID) ? QIOEssentiaMonitor.create(this) : null;
        if (view != null) {
            bindView(view);
        }
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T extends IAEStack<T>> IMEMonitor<T> getInventory(IStorageChannel<T> channel) {
        if (channel == itemMonitor.getChannel()) {
            return (IMEMonitor<T>) itemMonitor;
        }
        if (channel == fluidMonitor.getChannel()) {
            return (IMEMonitor<T>) fluidMonitor;
        }
        if (gasMonitor != null && channel == gasMonitor.getChannel()) {
            return (IMEMonitor<T>) gasMonitor;
        }
        if (essentiaMonitor != null && channel == essentiaMonitor.getChannel()) {
            return (IMEMonitor<T>) essentiaMonitor;
        }
        return null;
    }

    boolean matchesBinding(@Nullable UUID requester, @Nullable IGrid grid) {
        return !closed && this.grid == grid && java.util.Objects.equals(this.requester, requester);
    }

    void setActionSource(IActionSource actionSource) {
        this.actionSource = actionSource;
    }

    void rebind(IActionSource actionSource, @Nullable UUID requester, IGrid grid, IQIOStorageView newView) {
        if (closed) {
            newView.close();
            return;
        }
        prepareBindingChange();
        this.actionSource = actionSource;
        this.requester = requester;
        this.grid = grid;
        bindView(newView);
        finishBindingChange();
    }

    void unbind() {
        if (closed || view == null) {
            return;
        }
        prepareBindingChange();
        releaseView();
        finishBindingChange();
    }

    void close() {
        if (closed) {
            return;
        }
        prepareBindingChange();
        closed = true;
        releaseView();
        itemMonitor.close();
        fluidMonitor.close();
        if (gasMonitor != null) {
            gasMonitor.close();
        }
        if (essentiaMonitor != null) {
            essentiaMonitor.close();
        }
    }

    boolean hasUsableView() {
        return !closed && view != null && view.isValid();
    }

    @Nullable
    QIOStorageSnapshot getSnapshot() {
        if (!hasUsableView()) {
            return null;
        }
        try {
            return view.getSnapshot();
        } catch (IllegalStateException ignored) {
            return null;
        }
    }

    @Nullable
    IQIOStorageView getView() {
        return hasUsableView() ? view : null;
    }

    IActionSource getActionSource() {
        return actionSource;
    }

    IGrid getGrid() {
        return grid;
    }

    @Nullable
    UUID getFrequencyUUID() {
        return hasUsableView() ? view.getFrequencyUUID() : null;
    }

    int getDimension() {
        return dashboard.getWorld() == null ? 0 : dashboard.getWorld().provider.getDimension();
    }

    int getX() {
        return dashboard.getPos().getX();
    }

    int getY() {
        return dashboard.getPos().getY();
    }

    int getZ() {
        return dashboard.getPos().getZ();
    }

    int getSideOrdinal() {
        return side.ordinal();
    }

    @Override
    public void onQIOStorageChanged(QIOStorageChangeBatch changes) {
        itemMonitor.onStorageChanged(changes);
        fluidMonitor.onStorageChanged(changes);
        if (gasMonitor != null) {
            gasMonitor.onStorageChanged(changes);
        }
        if (essentiaMonitor != null) {
            essentiaMonitor.onStorageChanged(changes);
        }
    }

    private void prepareBindingChange() {
        itemMonitor.onBindingChanging();
        fluidMonitor.onBindingChanging();
        if (gasMonitor != null) {
            gasMonitor.onBindingChanging();
        }
        if (essentiaMonitor != null) {
            essentiaMonitor.onBindingChanging();
        }
        releaseView();
    }

    private void bindView(IQIOStorageView newView) {
        this.view = newView;
        if (!newView.addListener(this)) {
            newView.close();
            this.view = null;
        }
    }

    private void finishBindingChange() {
        itemMonitor.onBindingChanged();
        fluidMonitor.onBindingChanged();
        if (gasMonitor != null) {
            gasMonitor.onBindingChanged();
        }
        if (essentiaMonitor != null) {
            essentiaMonitor.onBindingChanged();
        }
    }

    private void releaseView() {
        IQIOStorageView oldView = view;
        view = null;
        if (oldView != null) {
            oldView.removeListener(this);
            oldView.close();
        }
    }
}
