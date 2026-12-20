package gregicadditions.capabilities.impl;

import gregicadditions.GAUtility;
import gregicadditions.GAValues;
import gregtech.api.capability.IMultipleTankHandler;
import gregtech.api.capability.impl.MultiblockRecipeLogic;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.multiblock.MultiblockAbility;
import gregtech.api.metatileentity.multiblock.MultiblockWithDisplayBase;
import gregtech.api.metatileentity.multiblock.RecipeMapMultiblockController;
import gregtech.api.recipes.Recipe;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;


public class GAMultiblockRecipeLogic extends MultiblockRecipeLogic {

    // Field used for maintenance
    protected int previousRecipeDuration;

    // Fields used for distinct mode
    protected int lastRecipeIndex = 0;
    protected ItemStack[][] lastItemInputsMatrix;

    public GAMultiblockRecipeLogic(RecipeMapMultiblockController tileEntity) {
        this(tileEntity, 16);
    }

    public GAMultiblockRecipeLogic(RecipeMapMultiblockController tileEntity, int recipeCacheSize) {
        super(tileEntity, recipeCacheSize);
    }

    /**
     * Used to reset cached values after multiblock structure deforms
     */
    protected void invalidate() {
        //update
        lastRecipeIndex = 0;

        lastItemInputsMatrix = null;
        lastItemInputs = null;
        lastFluidInputs = null;

        forceRecipeRecheck = true;
        lastRecipe = null;
    }

    protected List<IItemHandlerModifiable> getInputBuses() {
        RecipeMapMultiblockController controller = (RecipeMapMultiblockController) metaTileEntity;
        return controller.getAbilities(MultiblockAbility.IMPORT_ITEMS);
    }

    @Override
    protected int[] calculateOverclock(int EUt, long voltage, int duration) {
        int numMaintenanceProblems = (this.metaTileEntity instanceof GARecipeMapMultiblockController) ?
                ((GARecipeMapMultiblockController) metaTileEntity).getNumProblems() : 0;

        double maintenanceDurationMultiplier = 1.0 + (0.2 * numMaintenanceProblems);
        int durationModified = (int) (duration * maintenanceDurationMultiplier);

        if (!allowOverclocking) {
            return new int[]{EUt, durationModified};
        }
        boolean negativeEU = EUt < 0;
        int tier = getOverclockingTier(voltage);
        if (GAValues.V[tier] <= EUt || tier == 0)
            return new int[]{EUt, durationModified};
        if (negativeEU)
            EUt = -EUt;
        int resultEUt = EUt;
        double resultDuration = durationModified;
        //do not overclock further if duration is already too small
        while (resultDuration >= 1 && resultEUt <= GAValues.V[tier - 1]) {
            resultEUt *= 4;
            resultDuration /= 2.8;
        }
        if (resultDuration <= 0) {
            resultDuration = 1;

        }
        previousRecipeDuration = (int) resultDuration;
        return new int[]{negativeEU ? -resultEUt : resultEUt, (int) Math.ceil(resultDuration)};
    }

    @Override
    protected int getOverclockingTier(long voltage) {
        return GAUtility.getTierByVoltage(voltage);
    }

    @Override
    protected void completeRecipe() {
        super.completeRecipe();
        if (metaTileEntity instanceof GARecipeMapMultiblockController) {
            GARecipeMapMultiblockController gaController = (GARecipeMapMultiblockController) metaTileEntity;
            if (gaController.hasMufflerHatch()) {
                gaController.outputRecoveryItems();
            }
            if (gaController.hasMaintenanceHatch()) {
                gaController.calculateMaintenance(previousRecipeDuration);
                previousRecipeDuration = 0;
            }
        }
    }

    @Override
    protected boolean trySearchNewRecipe() {
        if (metaTileEntity instanceof GARecipeMapMultiblockController) {
            GARecipeMapMultiblockController controller = (GARecipeMapMultiblockController) metaTileEntity;
            if (controller.getNumProblems() > 5)
                return false;

            if (controller.canDistinct && controller.isDistinct) {
                return trySearchNewRecipeDistinct();
            }
        }
        return trySearchNewRecipeCombined();

    }

    // TODO May need to do more here
    protected boolean trySearchNewRecipeCombined() {
        return super.trySearchNewRecipe();
    }
    protected boolean trySearchNewRecipeDistinct() {
        long maxVoltage = getMaxVoltage();

        List<IItemHandlerModifiable> importInventory = getInputBuses();
        IMultipleTankHandler importFluids = getInputTank();

        if (importInventory.isEmpty()) {
            return false;
        }

        boolean fluidsDirty = checkFluidsDirty(importFluids);

        boolean force = this.forceRecipeRecheck;
        this.forceRecipeRecheck = false;

        boolean[] itemsDirty = new boolean[importInventory.size()];

        for (int i = 0; i < importInventory.size(); i++) {
            itemsDirty[i] = checkItemsDirty(importInventory.get(i), i);
        }

        boolean[] failedCachedRecipe = new boolean[importInventory.size()];

        if (lastRecipeIndex < 0 || lastRecipeIndex >= importInventory.size()) {
            lastRecipeIndex = 0;
        }

        for (int offset = 0; offset < importInventory.size(); offset++) {

            int i = (lastRecipeIndex + offset) % importInventory.size();

            IItemHandlerModifiable bus = importInventory.get(i);

            Recipe cachedRecipe = this.previousRecipe.get(bus, importFluids);

            if (cachedRecipe == null) {
                continue;
            }

            if (setupAndConsumeRecipeInputs(cachedRecipe, i)) {

                this.previousRecipe.cacheUtilized();

                lastRecipeIndex = i;
                setupRecipe(cachedRecipe);

                return true;
            }

            failedCachedRecipe[i] = true;
        }

        for (int i = 0; i < importInventory.size(); i++) {

            boolean dirty = itemsDirty[i] || fluidsDirty;

            if (!dirty && !force && !failedCachedRecipe[i]) {
                continue;
            }

            IItemHandlerModifiable bus = importInventory.get(i);

            Recipe currentRecipe = findRecipe(maxVoltage, bus, importFluids, this.useOptimizedRecipeLookUp);

            if (currentRecipe == null) {
                continue;
            }
            this.previousRecipe.put(currentRecipe);
            this.previousRecipe.cacheUnutilized();

            if (!setupAndConsumeRecipeInputs(currentRecipe, i)) {
                continue;
            }

            lastRecipeIndex = i;
            setupRecipe(currentRecipe);

            return true;
        }

        return false;
    }

    // Replacing this for optimization reasons
    //leaving in case we need it again
    protected boolean checkRecipeInputsDirty(IItemHandler inputs, IMultipleTankHandler fluidInputs, int index) {
        boolean shouldRecheckRecipe = false;

        if (lastItemInputsMatrix == null || lastItemInputsMatrix.length != getInputBuses().size()) {
            lastItemInputsMatrix = new ItemStack[getInputBuses().size()][];
        }
        if (lastItemInputsMatrix[index] == null || lastItemInputsMatrix[index].length != inputs.getSlots()) {
            this.lastItemInputsMatrix[index] = new ItemStack[inputs.getSlots()];
            Arrays.fill(lastItemInputsMatrix[index], ItemStack.EMPTY);
        }
        if (lastFluidInputs == null || lastFluidInputs.length != fluidInputs.getTanks()) {
            this.lastFluidInputs = new FluidStack[fluidInputs.getTanks()];
        }
        for (int i = 0; i < lastItemInputsMatrix[index].length; i++) {
            ItemStack currentStack = inputs.getStackInSlot(i);
            ItemStack lastStack = lastItemInputsMatrix[index][i];
            if (!areItemStacksEqual(currentStack, lastStack)) {
                this.lastItemInputsMatrix[index][i] = currentStack.isEmpty() ? ItemStack.EMPTY : currentStack.copy();
                shouldRecheckRecipe = true;
            } else if (currentStack.getCount() != lastStack.getCount()) {
                lastStack.setCount(currentStack.getCount());
                shouldRecheckRecipe = true;
            }
        }
        for (int i = 0; i < lastFluidInputs.length; i++) {
            FluidStack currentStack = fluidInputs.getTankAt(i).getFluid();
            FluidStack lastStack = lastFluidInputs[i];
            if ((currentStack == null && lastStack != null) ||
                    (currentStack != null && !currentStack.isFluidEqual(lastStack))) {
                this.lastFluidInputs[i] = currentStack == null ? null : currentStack.copy();
                shouldRecheckRecipe = true;
            } else if (currentStack != null && lastStack != null &&
                    currentStack.amount != lastStack.amount) {
                lastStack.amount = currentStack.amount;
                shouldRecheckRecipe = true;
            }
        }
        return shouldRecheckRecipe;
    }

    protected boolean setupAndConsumeRecipeInputs(Recipe recipe, int index) {
        this.lastRecipe = recipe;
        RecipeMapMultiblockController controller = (RecipeMapMultiblockController) metaTileEntity;
        if (controller.checkRecipe(recipe, false)) {
            int[] resultOverclock = calculateOverclock(recipe.getEUt(), recipe.getDuration());
            long totalEUt = (long) resultOverclock[0] * resultOverclock[1];
            IItemHandlerModifiable importInventory = getInputBuses().get(index);
            IItemHandlerModifiable exportInventory = getOutputInventory();
            IMultipleTankHandler importFluids = getInputTank();
            IMultipleTankHandler exportFluids = getOutputTank();
            if (!(totalEUt >= 0 ? getEnergyStored() >= (totalEUt > getEnergyCapacity() / 2 ? resultOverclock[0] : totalEUt) :
                    (getEnergyStored() - resultOverclock[0] <= getEnergyCapacity())) &&
                    recipe.matchesFound(true, importInventory, importFluids))
                return false;
            boolean canFit = (!this.checkOutputsFitBeforeStarting || (MetaTileEntity.addItemsToItemHandler(exportInventory, true, recipe.getAllItemOutputs(exportInventory.getSlots())) &&
                    MetaTileEntity.addFluidsToFluidHandler(exportFluids, true, recipe.getFluidOutputs()))) &&
                    recipe.matchesFound(true, importInventory, importFluids);
            if (!canFit) {
                this.lastRecipe = null; // prevent back stuffing lag
            } else controller.checkRecipe(recipe, true);
            return canFit;
        }
        return false;
    }
 // new helper methods

    protected boolean checkFluidsDirty(IMultipleTankHandler fluidInputs) {
        boolean dirty = false;

        if (lastFluidInputs == null || lastFluidInputs.length != fluidInputs.getTanks()) {

            lastFluidInputs = new FluidStack[fluidInputs.getTanks()];
            dirty = true;
        }

        for (int i = 0; i < lastFluidInputs.length; i++) {
            FluidStack currentStack = fluidInputs.getTankAt(i).getFluid();
            FluidStack lastStack = lastFluidInputs[i];

            if ((currentStack == null && lastStack != null) || (currentStack != null && (lastStack == null || !currentStack.isFluidEqual(lastStack)))) {

                lastFluidInputs[i] = currentStack == null ? null : currentStack.copy();

                dirty = true;

            }
            else if (currentStack != null && currentStack.amount != lastStack.amount) {

                lastStack.amount = currentStack.amount;

                dirty = true;
            }
        }

        return dirty;
    }

    protected boolean checkItemsDirty(IItemHandler inputs, int index) {
        boolean dirty = false;

        int busCount = getInputBuses().size();

        if (lastItemInputsMatrix == null || lastItemInputsMatrix.length != busCount) {

            lastItemInputsMatrix = new ItemStack[busCount][];

            dirty = true;
        }

        if (lastItemInputsMatrix[index] == null || lastItemInputsMatrix[index].length != inputs.getSlots()) {

            lastItemInputsMatrix[index] = new ItemStack[inputs.getSlots()];

            Arrays.fill(lastItemInputsMatrix[index], ItemStack.EMPTY);

            dirty = true;
        }

        for (int i = 0; i < inputs.getSlots(); i++) {

            ItemStack currentStack = inputs.getStackInSlot(i);
            ItemStack lastStack = lastItemInputsMatrix[index][i];

            if (!areItemStacksEqual(currentStack, lastStack)) {

                lastItemInputsMatrix[index][i] = currentStack.isEmpty() ? ItemStack.EMPTY : currentStack.copy();

                dirty = true;

            }
            else if (currentStack.getCount() != lastStack.getCount()) {

                lastStack.setCount(currentStack.getCount());
                dirty = true;
            }
        }

        return dirty;
    }





}
