package mekanism.common.tile.machine;

import io.netty.buffer.ByteBuf;
import mekanism.api.Action;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.TileNetworkList;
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
import mekanism.common.inventory.slot.gas.GasInventorySlot;
import mekanism.common.recipe.RecipeHandler;
import mekanism.common.recipe.cache.CachedRecipe;
import mekanism.common.recipe.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.common.recipe.cache.OneInputCachedRecipe;
import mekanism.common.recipe.cache.inputs.InputHelper;
import mekanism.common.recipe.cache.outputs.OutputHelper;
import mekanism.common.recipe.inputs.ItemStackInput;
import mekanism.common.recipe.machines.PigmentExtractingRecipe;
import mekanism.common.recipe.outputs.GasOutput;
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

import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class TileEntityPigmentExtractor extends TileEntityBasicMachine<ItemStackInput, GasOutput, PigmentExtractingRecipe> implements ISustainedData, ITankManager {

    private static final List<RecipeError> TRACKED_ERROR_TYPES = Arrays.asList(
            RecipeError.NOT_ENOUGH_ENERGY,
            RecipeError.NOT_ENOUGH_INPUT,
            RecipeError.NOT_ENOUGH_OUTPUT_SPACE,
            RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT
    );
    public static final int MAX_PIGMENT = 10000;
    public BasicGasTank pigmentTank;

    public PigmentExtractingRecipe cachedRecipe;
    private InputInventorySlot inputSlot;
    private EnergyInventorySlot energySlot;
    private GasInventorySlot pigmentSlot;

    public TileEntityPigmentExtractor() {
        super("pigmentextractor", MachineType.PIGMENT_EXTRACTOR, 3, 100, TRACKED_ERROR_TYPES);

        configComponent = new TileComponentConfig(this, TransmissionType.ITEM, TransmissionType.GAS, TransmissionType.ENERGY);
        initializeInventorySlots();
        configComponent.setupItemIOConfig(inputSlot, pigmentSlot, energySlot);
        configComponent.setConfig(TransmissionType.ITEM, DataType.ENERGY, DataType.ENERGY, DataType.INPUT, DataType.ENERGY, DataType.INPUT, DataType.OUTPUT);
        configComponent.setCanEject(TransmissionType.ITEM, false);
        configComponent.setupOutputConfig(TransmissionType.GAS, pigmentTank, RelativeSide.RIGHT);
        configComponent.setConfig(TransmissionType.GAS, DataType.NONE, DataType.NONE, DataType.NONE, DataType.NONE, DataType.NONE, DataType.OUTPUT);

        configComponent.setInputConfig(TransmissionType.ENERGY);
        ejectorComponent = new TileComponentEjector(this);
        ejectorComponent.setOutputData(configComponent, TransmissionType.ITEM);
        ejectorComponent.setOutputData(configComponent, TransmissionType.GAS);
    }

    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = createInventorySlotHelper();
        inputSlot = builder.addSlot(InputInventorySlot.at(stack -> RecipeHandler.getPigmentExtractingRecipe(new ItemStackInput(stack)) != null, getRecipeCacheListener(), 26, 36)
                .setAutoPullValidator((stack, side) -> canAutoPullInput(stack)));
        inputSlot.tracksWarnings(slot -> slot.warning(mekanism.common.inventory.warning.WarningTracker.WarningType.NO_MATCHING_RECIPE, getWarningCheck(RecipeError.NOT_ENOUGH_INPUT)));
        pigmentSlot = builder.addSlot(GasInventorySlot.drain(pigmentTank, listener, 152, 55));
        energySlot = builder.addSlot(EnergyInventorySlot.fillOrConvert(getMainEnergyContainer(), this::getWorld, listener, 152, 14));
        pigmentSlot.setSlotOverlay(SlotOverlay.PLUS);
        return builder.build();
    }

    @Override
    protected IGasTankHolder getInitialGasTanks(IContentsListener listener) {
        GasTankHelper builder = createGasTankHelper();
        builder.addTank(getOrCreatePigmentTank(listener));
        return builder.build();
    }

    private BasicGasTank getOrCreatePigmentTank(IContentsListener listener) {
        if (pigmentTank == null) {
            pigmentTank = BasicGasTank.output(MAX_PIGMENT, getRecipeCacheChangeListener(listener));
        }
        return pigmentTank;
    }

    @Override
    public void onAsyncUpdateServer() {
        super.onAsyncUpdateServer();
        energySlot.fillContainerOrConvert();
        pigmentSlot.drainTank();
        processRecipe();
        prevEnergy = getEnergy();
    }

    @Override
    protected boolean supportsAsyncIdleSkipping() {
        return getClass() == TileEntityPigmentExtractor.class;
    }

    @Override
    protected boolean isAsyncUpdateIdle() {
        return inputSlot.isEmpty() && energySlot.isEmpty() && pigmentSlot.isEmpty() && isEmptyRecipeStateSettled();
    }

    @Override
    public void addTileSyncTask() {
    }

    @Override
    protected void setFinish() {
        markNoUpdateSync();
    }

    public PigmentExtractingRecipe getRecipe() {
        refreshRecipeLookupCache();
        ItemStackInput input = getInput();
        if (cachedRecipe == null || !input.testEquality(cachedRecipe.getInput())) {
            cachedRecipe = RecipeHandler.getPigmentExtractingRecipe(getInput());
        }
        return cachedRecipe;
    }

    @Override
    protected void clearRecipeLookupCache() {
        super.clearRecipeLookupCache();
        cachedRecipe = null;
    }

    @Override
    public PigmentExtractingRecipe getRecipe(int cacheIndex) {
        return getRecipe();
    }

    public Map<ItemStackInput, PigmentExtractingRecipe> getRecipes() {
        return RecipeHandler.Recipe.PIGMENT_EXTRACTOR.get();
    }

    public InputInventorySlot getRecipeInputSlot() {
        return inputSlot;
    }

    public ItemStackInput getInput() {
        return new ItemStackInput(inputSlot.getStack());
    }

    public MachineEnergyContainer getEnergyContainer() {
        return getMainEnergyContainer();
    }

    public boolean hasWarningNoSpaceInOutput() {
        if (hasWarning(RecipeError.NOT_ENOUGH_OUTPUT_SPACE)) {
            return true;
        }
        GasStack output = getCurrentOutput();
        return output != null && pigmentTank.canReceiveType(output.getGas()) && pigmentTank.getNeeded() < output.amount;
    }

    public boolean hasWarningInputDoesntProduceOutput() {
        if (hasWarning(RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT)) {
            return true;
        }
        GasStack output = getCurrentOutput();
        return output != null && !pigmentTank.canReceiveType(output.getGas());
    }

    public boolean canOperate(PigmentExtractingRecipe recipe) {
        return recipe != null && recipe.canOperate(inputSlot, pigmentTank);
    }

    private boolean canAutoPullInput(ItemStack stack) {
        PigmentExtractingRecipe recipe = RecipeHandler.getPigmentExtractingRecipe(new ItemStackInput(getSimulatedStackWithInsert(inputSlot, stack)));
        return recipe != null && recipe.getOutput().applyOutputs(pigmentTank, false, 1);
    }

    @Override
    public CachedRecipe<PigmentExtractingRecipe> createNewCachedRecipe(PigmentExtractingRecipe recipe, int cacheIndex) {
        return new OneInputCachedRecipe<>(recipe, this::shouldRecheckAllRecipeErrors,
                InputHelper.getInputHandler(inputSlot, RecipeError.NOT_ENOUGH_INPUT),
                OutputHelper.getGasOutputHandler(pigmentTank, RecipeError.NOT_ENOUGH_OUTPUT_SPACE),
                () -> recipe.getInput().ingredient, input -> mekanism.common.recipe.inputs.MachineInput.inputContains(input, recipe.getInput().ingredient),
                input -> recipe.getOutput().output.copy(), ItemStack::isEmpty, output -> output == null || output.amount <= 0)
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

    private GasStack getCurrentOutput() {
        PigmentExtractingRecipe recipe = getRecipe();
        if (recipe == null || recipe.getOutput().output == null) {
            return null;
        }
        return recipe.getOutput().output;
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
