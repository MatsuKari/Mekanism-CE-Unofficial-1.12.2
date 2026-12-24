package mekanism.common.tile.machine;

import io.netty.buffer.ByteBuf;
import mekanism.api.Action;
import mekanism.api.IContentsListener;
import mekanism.api.AutomationType;
import mekanism.api.TileNetworkList;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;
import mekanism.api.transmitters.TransmissionType;
import mekanism.common.base.ISustainedData;
import mekanism.common.base.ITankManager;
import mekanism.common.block.states.BlockStateMachine.MachineType;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.capabilities.gas.BasicGasTank;
import mekanism.common.capabilities.holder.gas.GasTankHelper;
import mekanism.common.capabilities.holder.gas.IGasTankHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.container.slot.SlotOverlay;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.inventory.slot.gas.GasInventorySlot;
import mekanism.common.inventory.warning.WarningTracker.WarningType;
import mekanism.common.recipe.RecipeHandler;
import mekanism.common.recipe.cache.CachedRecipe;
import mekanism.common.recipe.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.common.recipe.cache.TwoInputCachedRecipe;
import mekanism.common.recipe.cache.inputs.InputHelper;
import mekanism.common.recipe.cache.outputs.OutputHelper;
import mekanism.common.recipe.inputs.MachineInput;
import mekanism.common.recipe.inputs.NucleosynthesizerInput;
import mekanism.common.recipe.machines.PaintingRecipe;
import mekanism.common.recipe.outputs.ItemStackOutput;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.prefab.TileEntityBasicMachine;
import mekanism.common.util.ItemDataUtils;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.TileUtils;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class TileEntityPaintingMachine extends TileEntityBasicMachine<NucleosynthesizerInput, ItemStackOutput, PaintingRecipe> implements ISustainedData, ITankManager {

    private static final List<RecipeError> TRACKED_ERROR_TYPES = Arrays.asList(
            RecipeError.NOT_ENOUGH_ENERGY,
            RecipeError.NOT_ENOUGH_INPUT,
            RecipeError.NOT_ENOUGH_SECONDARY_INPUT,
            RecipeError.NOT_ENOUGH_OUTPUT_SPACE,
            RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT
    );
    public static final int MAX_PIGMENT = 15000;
    public BasicGasTank pigmentTank;

    public PaintingRecipe cachedRecipe;
    private GasInventorySlot pigmentSlot;
    private InputInventorySlot inputSlot;
    private OutputInventorySlot outputSlot;
    private EnergyInventorySlot energySlot;

    public TileEntityPaintingMachine() {
        super("paintingmachine", MachineType.PAINTING_MACHINE, 4, 200, TRACKED_ERROR_TYPES);

        configComponent = new TileComponentConfig(this, TransmissionType.ITEM, TransmissionType.GAS, TransmissionType.ENERGY);
        initializeInventorySlots();
        configComponent.setupItemIOExtraConfig(inputSlot, outputSlot, pigmentSlot, energySlot);
        configComponent.setConfig(TransmissionType.ITEM, DataType.EXTRA, DataType.INPUT, DataType.INPUT, DataType.ENERGY, DataType.INPUT, DataType.OUTPUT);
        configComponent.setupInputConfig(TransmissionType.GAS, pigmentTank);
        configComponent.setInputConfig(TransmissionType.ENERGY);
        ejectorComponent = new TileComponentEjector(this);
        ejectorComponent.setOutputData(configComponent, TransmissionType.ITEM);
    }

    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = createInventorySlotHelper();
        pigmentSlot = builder.addSlot(GasInventorySlot.fill(pigmentTank, listener, 6, 56));
        pigmentSlot.setSlotOverlay(SlotOverlay.MINUS);
        inputSlot = builder.addSlot(InputInventorySlot.at(this::isValidInput, getRecipeCacheListener(), 45, 35));
        inputSlot.tracksWarnings(slot -> slot.warning(WarningType.NO_MATCHING_RECIPE, getWarningCheck(RecipeError.NOT_ENOUGH_INPUT)));
        outputSlot = builder.addSlot(OutputInventorySlot.at(getRecipeCacheChangeListener(listener), 116, 35));
        outputSlot.tracksWarnings(slot -> slot.warning(WarningType.NO_SPACE_IN_OUTPUT, getWarningCheck(RecipeError.NOT_ENOUGH_OUTPUT_SPACE)));
        energySlot = builder.addSlot(EnergyInventorySlot.fillOrConvert(getMainEnergyContainer(), this::getWorld, listener, 144, 35));
        return builder.build();
    }

    @Override
    protected IGasTankHolder getInitialGasTanks(IContentsListener listener) {
        GasTankHelper builder = createGasTankHelper();
        builder.addTank(getOrCreatePigmentTank());
        return builder.build();
    }

    private BasicGasTank getOrCreatePigmentTank() {
        if (pigmentTank == null) {
            pigmentTank = BasicGasTank.input(MAX_PIGMENT, this::isValidPigment, getRecipeCacheListener());
        }
        return pigmentTank;
    }

    @Override
    public void onAsyncUpdateServer() {
        super.onAsyncUpdateServer();
        energySlot.fillContainerOrConvert();
        pigmentSlot.fillTank();
        processRecipe();
        prevEnergy = getEnergy();
    }

    @Override
    protected boolean supportsAsyncIdleSkipping() {
        return getClass() == TileEntityPaintingMachine.class;
    }

    @Override
    protected boolean isAsyncUpdateIdle() {
        return inputSlot.isEmpty() && energySlot.isEmpty() && pigmentSlot.isEmpty() && isEmptyRecipeStateSettled();
    }

    @Override
    protected void setFinish() {
        markNoUpdateSync();
    }

    /**
     * Before the pigment is known every paintable item is accepted, afterwards only what that pigment can paint.
     */
    private boolean isValidInput(ItemStack stack) {
        Gas pigment = pigmentTank.getGasType();
        if (pigment == null) {
            return RecipeHandler.isInPaintingRecipe(stack);
        }
        PaintingRecipe recipe = RecipeHandler.getPaintingRecipe(new NucleosynthesizerInput(stack, new GasStack(pigment, Integer.MAX_VALUE)));
        return recipe != null && !recipe.isAlreadyPainted(stack);
    }

    private boolean isValidPigment(Gas gas) {
        return RecipeHandler.Recipe.PAINTING_MACHINE.containsRecipe(gas);
    }

    @Override
    @Nullable
    public PaintingRecipe getRecipe() {
        refreshRecipeLookupCache();
        NucleosynthesizerInput input = getInput();
        if (cachedRecipe == null || !input.testEquality(cachedRecipe.getInput()) || cachedRecipe.isAlreadyPainted(input.getSolid())) {
            PaintingRecipe recipe = RecipeHandler.getPaintingRecipe(input);
            cachedRecipe = recipe == null || recipe.isAlreadyPainted(input.getSolid()) ? null : recipe;
        }
        return cachedRecipe;
    }

    @Override
    protected void clearRecipeLookupCache() {
        super.clearRecipeLookupCache();
        cachedRecipe = null;
    }

    @Override
    public PaintingRecipe getRecipe(int cacheIndex) {
        return getRecipe();
    }

    @Override
    public Map<NucleosynthesizerInput, PaintingRecipe> getRecipes() {
        return RecipeHandler.Recipe.PAINTING_MACHINE.get();
    }

    @Override
    public NucleosynthesizerInput getInput() {
        return new NucleosynthesizerInput(inputSlot.getStack(), pigmentTank.getGas());
    }

    public InputInventorySlot getRecipeInputSlot() {
        return inputSlot;
    }

    public OutputInventorySlot getRecipeOutputSlot() {
        return outputSlot;
    }

    public MachineEnergyContainer getEnergyContainer() {
        return getMainEnergyContainer();
    }

    public boolean hasWarningNoMatchingSecondaryInput() {
        if (hasWarning(RecipeError.NOT_ENOUGH_SECONDARY_INPUT)) {
            return true;
        }
        PaintingRecipe recipe = inputSlot.isEmpty() ? null : getRecipe();
        return recipe != null && pigmentTank.getStored() < recipe.getInput().getGas().amount;
    }

    public boolean hasWarningInputDoesntProduceOutput() {
        if (hasWarning(RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT)) {
            return true;
        }
        PaintingRecipe recipe = getRecipe();
        ItemStack current = outputSlot.getStack();
        return recipe != null && !current.isEmpty() && !ItemHandlerHelper.canItemStacksStack(current, recipe.getOutput().output);
    }

    public boolean hasWarningNoSpaceInOutput() {
        if (hasWarning(RecipeError.NOT_ENOUGH_OUTPUT_SPACE)) {
            return true;
        }
        PaintingRecipe recipe = getRecipe();
        return recipe != null && !outputSlot.insertItem(recipe.getOutput().output.copy(), Action.SIMULATE, AutomationType.INTERNAL).isEmpty();
    }

    @Override
    public boolean canOperate(PaintingRecipe recipe) {
        return recipe != null && recipe.canOperate(inputSlot, pigmentTank, outputSlot);
    }

    @Override
    public CachedRecipe<PaintingRecipe> createNewCachedRecipe(PaintingRecipe recipe, int cacheIndex) {
        return new TwoInputCachedRecipe<>(recipe, this::shouldRecheckAllRecipeErrors,
                InputHelper.getInputHandler(inputSlot, RecipeError.NOT_ENOUGH_INPUT),
                InputHelper.getGasInputHandler(pigmentTank, RecipeError.NOT_ENOUGH_SECONDARY_INPUT),
                OutputHelper.getOutputHandler(outputSlot, RecipeError.NOT_ENOUGH_OUTPUT_SPACE),
                () -> recipe.getInput().getSolid(), () -> recipe.getInput().getGas(),
                (item, gas) -> MachineInput.inputContains(item, recipe.getInput().getSolid()) && !recipe.isAlreadyPainted(item)
                        && gas != null && gas.isGasEqual(recipe.getInput().getGas()),
                (item, gas) -> recipe.getOutput().output.copy(), ItemStack::isEmpty, gas -> gas == null || gas.amount <= 0, ItemStack::isEmpty)
                .setCanHolderFunction(() -> MekanismUtils.canFunction(this))
                .setActive(active -> {
                    if (active || prevEnergy >= getEnergy()) {
                        setActive(active);
                    }
                })
                .setEnergyRequirements(() -> energyPerTick, getMainEnergyContainer())
                .setRequiredTicks(() -> ticksRequired)
                .setBaselineMaxOperations(() -> getBaselineMaxOperations(energyPerTick, true))
                .setOperatingTicksChanged(ticks -> operatingTicks = ticks)
                .setErrorsChanged(this::onRecipeErrorsChanged)
                .setOnFinish(this::onCachedRecipeFinish);
    }

    @Override
    public void handlePacketData(ByteBuf dataStream) {
        super.handlePacketData(dataStream);
        if (FMLCommonHandler.instance().getEffectiveSide().isClient()) {
            TileUtils.readTankData(dataStream, pigmentTank);
        }
    }

    @Override
    public TileNetworkList getNetworkedData(TileNetworkList data) {
        super.getNetworkedData(data);
        TileUtils.addTankData(data, pigmentTank);
        return data;
    }

    @Override
    public void readCustomNBT(NBTTagCompound nbtTags) {
        super.readCustomNBT(nbtTags);
        if (!hasStoredGasTanks(nbtTags) && nbtTags.hasKey("pigmentTank")) {
            pigmentTank.read(nbtTags.getCompoundTag("pigmentTank"));
        }
        sanitizeAndClampTank();
    }

    @Override
    public void writeCustomNBT(NBTTagCompound nbtTags) {
        super.writeCustomNBT(nbtTags);
    }


    @Override
    public void writeSustainedData(ItemStack itemStack) {
        writeSustainedGasTanks(itemStack);
        ItemDataUtils.setLegacyGas(itemStack, "pigmentTank", pigmentTank.getGas());
    }

    @Override
    public void readSustainedData(ItemStack itemStack) {
        if (!readSustainedGasTanks(itemStack)) {
            pigmentTank.setStackUnchecked(ItemDataUtils.getLegacyGas(itemStack, "pigmentTank"));
        }
        sanitizeAndClampTank();
    }

    private void sanitizeAndClampTank() {
        GasStack stored = pigmentTank.getGas();
        if (stored != null && (stored.amount <= 0 || stored.getGas() == null)) {
            pigmentTank.setEmpty();
        } else if (stored != null) {
            pigmentTank.setStackSize(stored.amount, Action.EXECUTE);
        }
    }

    @Override
    public Object[] getManagedTanks() {
        return new Object[]{pigmentTank};
    }

    @Override
    public String[] getMethods() {
        return new String[0];
    }

    @Override
    public Object[] invoke(int method, Object[] args) throws NoSuchMethodException {
        return new Object[0];
    }
}
