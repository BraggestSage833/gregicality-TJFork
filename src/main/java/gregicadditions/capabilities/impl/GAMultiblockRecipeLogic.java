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
    protected long[] calculateOverclock(long EUt, long voltage, int duration) {
        int numMaintenanceProblems = (this.metaTileEntity instanceof GARecipeMapMultiblockController) ? ((GARecipeMapMultiblockController) metaTileEntity).getNumProblems() : 0;

        double maintenanceDurationMultiplier = 1.0 + (0.2 * numMaintenanceProblems);

        int durationModified = Math.max(1, (int) Math.min(Integer.MAX_VALUE, duration * maintenanceDurationMultiplier));

        if (!allowOverclocking || voltage <= 0 || EUt == Long.MIN_VALUE) {
            previousRecipeDuration = durationModified;
            return new long[]{EUt, durationModified};
        }

        boolean negativeEU = EUt < 0;
        long resultEUt = Math.abs(EUt);
        double resultDuration = durationModified;

        // Do not overclock recipes already exceeding available voltage.
        if (resultEUt > voltage) {
            previousRecipeDuration = durationModified;
            return new long[]{EUt, durationModified};
        }


        while (resultDuration >= 1.0 && resultEUt <= voltage / 4L) {
            resultEUt *= 4L;
            resultDuration /= 2.8;
        }
        int finalDuration = Math.max(1, (int) Math.ceil(resultDuration));

        previousRecipeDuration = finalDuration;

        return new long[]{negativeEU ? -resultEUt : resultEUt, finalDuration};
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
        RecipeMapMultiblockController controller = (RecipeMapMultiblockController) metaTileEntity;
        if (controller.checkRecipe(recipe, false)) {
            long[] resultOverclock = calculateOverclock(recipe.getEUt(), this.getMaxVoltage(), recipe.getDuration());
            long totalEUt = (long) resultOverclock[0] * resultOverclock[1];
            IItemHandlerModifiable importInventory = getInputBuses().get(index);
            IMultipleTankHandler importFluids = getInputTank();
            boolean setup = (totalEUt >= 0 ? getEnergyStored() >= (totalEUt > getEnergyCapacity() / 2 ? resultOverclock[0] : totalEUt) :
                    (getEnergyStored() - resultOverclock[0] <= getEnergyCapacity())) &&
                    recipe.matchesFound(true, importInventory, importFluids);

            if (setup) {
                controller.checkRecipe(recipe, true);
                return true;
            }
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

            } else if (currentStack != null && currentStack.amount != lastStack.amount) {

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

            } else if (currentStack.getCount() != lastStack.getCount()) {

                lastStack.setCount(currentStack.getCount());
                dirty = true;
            }
        }

        return dirty;
    }


}
