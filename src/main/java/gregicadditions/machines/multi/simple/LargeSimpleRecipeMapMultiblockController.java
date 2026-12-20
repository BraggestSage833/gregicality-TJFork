package gregicadditions.machines.multi.simple;

import gregicadditions.GAMaterials;
import gregicadditions.GAUtility;
import gregicadditions.capabilities.impl.GAMultiblockRecipeLogic;
import gregicadditions.capabilities.impl.GARecipeMapMultiblockController;
import gregicadditions.item.components.*;
import gregicadditions.machines.multi.CasingLinks;
import gregicadditions.utils.GALog;
import gregtech.api.capability.IMultipleTankHandler;
import gregtech.api.metatileentity.multiblock.MultiblockAbility;
import gregtech.api.metatileentity.multiblock.RecipeMapMultiblockController;
import gregtech.api.multiblock.BlockWorldState;
import gregtech.api.recipes.CountableIngredient;
import gregtech.api.recipes.Recipe;
import gregtech.api.recipes.RecipeBuilder;
import gregtech.api.recipes.RecipeMap;
import gregtech.api.unification.material.type.Material;
import gregtech.api.util.GTUtility;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidTank;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.items.IItemHandlerModifiable;

import javax.annotation.Nullable;
import java.text.DecimalFormat;
import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

abstract public class LargeSimpleRecipeMapMultiblockController extends GARecipeMapMultiblockController {

    protected int EUtPercentage = 100;
    protected int durationPercentage = 100;
    protected int chancePercentage = 100;
    protected int stack = 1;
    public long maxVoltage = 0;

    DecimalFormat formatter = new DecimalFormat("#0.00");


    /**
     * @deprecated use {@link LargeSimpleRecipeMapMultiblockController#LargeSimpleRecipeMapMultiblockController(ResourceLocation, RecipeMap, int, int, int, int, boolean, boolean, boolean)
     */

    public LargeSimpleRecipeMapMultiblockController(ResourceLocation metaTileEntityId, RecipeMap<?> recipeMap, int EUtPercentage, int durationPercentage, int chancePercentage, int stack){
        this(metaTileEntityId,recipeMap,EUtPercentage,durationPercentage,chancePercentage,stack,1,1);
    }


    public LargeSimpleRecipeMapMultiblockController(ResourceLocation metaTileEntityId, RecipeMap<?> recipeMap, int EUtPercentage, int durationPercentage, int chancePercentage, int stack, int minExtent, int maxExtent) {
        super(metaTileEntityId, recipeMap, false, true, true, minExtent, maxExtent);
        this.recipeMapWorkable = new LargeSimpleMultiblockRecipeLogic(this, EUtPercentage, durationPercentage, chancePercentage, stack);

        this.EUtPercentage = EUtPercentage;
        this.durationPercentage = durationPercentage;
        this.chancePercentage = chancePercentage;
        this.stack = stack;
    }

    /**
     * Create large multiblock machine for simple machine.
     * <p>
     * Percentage : 80 => 0.8 mean lower
     * Percentage : 120 => 1.2 mean higher
     *
     * @param metaTileEntityId
     * @param recipeMap
     * @param EUtPercentage      should be between 0 ~ Integer.MAX_VALUE, Default should be 100
     * @param durationPercentage should be between 0 ~ Integer.MAX_VALUE, Default should be 100
     * @param chancePercentage   should be between 0 ~ Integer.MAX_VALUE, Default should be 100
     * @param stack              should be between 0 ~ Integer.MAX_VALUE, Default should be 1
     * @param canDistinct
     * @param hasMuffler
     * @param hasMaintenance
     */

    public LargeSimpleRecipeMapMultiblockController(ResourceLocation metaTileEntityId, RecipeMap<?> recipeMap, int EUtPercentage, int durationPercentage, int chancePercentage, int stack, boolean hasMuffler, boolean hasMaintenance, boolean canDistinct) {
        super(metaTileEntityId, recipeMap, hasMuffler, hasMaintenance, canDistinct,1,1);
        this.recipeMapWorkable = new LargeSimpleMultiblockRecipeLogic(this, EUtPercentage, durationPercentage, chancePercentage, stack);

        this.EUtPercentage = EUtPercentage;
        this.durationPercentage = durationPercentage;
        this.chancePercentage = chancePercentage;
        this.stack = stack;
    }


    public LargeSimpleRecipeMapMultiblockController(ResourceLocation metaTileEntityId, RecipeMap<?> recipeMap, int EUtPercentage, int durationPercentage, int chancePercentage, int stack, boolean hasMuffler, boolean hasMaintenance, boolean canDistinct, int minExtent, int maxExtent) {
        super(metaTileEntityId, recipeMap, hasMuffler, hasMaintenance, canDistinct, minExtent, maxExtent);
        this.recipeMapWorkable = new LargeSimpleMultiblockRecipeLogic(this, EUtPercentage, durationPercentage, chancePercentage, stack);

        this.EUtPercentage = EUtPercentage;
        this.durationPercentage = durationPercentage;
        this.chancePercentage = chancePercentage;
        this.stack = stack;
    }

    /**
     * @deprecated use {@link LargeSimpleRecipeMapMultiblockController#LargeSimpleRecipeMapMultiblockController(ResourceLocation, RecipeMap, int, int, int, int, boolean, boolean, boolean)
     */
    public LargeSimpleRecipeMapMultiblockController(ResourceLocation metaTileEntityId, RecipeMap<?> recipeMap, int EUtPercentage, int durationPercentage, int chancePercentage, int stack, boolean hasMuffler) {
        this(metaTileEntityId, recipeMap, EUtPercentage, durationPercentage, chancePercentage, stack, hasMuffler, true, false);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World player, List<String> tooltip, boolean advanced) {
        super.addInformation(stack, player, tooltip, advanced);
        tooltip.add(I18n.format("gtadditions.multiblock.universal.tooltip.1", this.recipeMap.getLocalizedName()));
        tooltip.add(I18n.format("gtadditions.multiblock.universal.tooltip.2", formatter.format(this.EUtPercentage / 100.0)));
        tooltip.add(I18n.format("gtadditions.multiblock.universal.tooltip.3", formatter.format(this.durationPercentage / 100.0)));
        tooltip.add(I18n.format("gtadditions.multiblock.universal.tooltip.4", this.stack));
        tooltip.add(I18n.format("gtadditions.multiblock.universal.tooltip.5", this.chancePercentage));
    }

    protected static Material getCasingMaterial(Material defaultMaterial, String materialString) {
        Material mat = Material.MATERIAL_REGISTRY.getObject(materialString);
        if (mat != null && mat.hasFlag(GAMaterials.GENERATE_METAL_CASING)) {
            return mat;
        }
        return defaultMaterial;
    }

    public static Predicate<BlockWorldState> motorPredicate() {
        return (blockWorldState) -> {
            IBlockState blockState = blockWorldState.getBlockState();
            if (!(blockState.getBlock() instanceof MotorCasing motorCasing)) {
                return false;
            } else {
                MotorCasing.CasingType tieredCasingType = motorCasing.getState(blockState);
                MotorCasing.CasingType currentCasing = blockWorldState.getMatchContext().getOrPut("Motor", tieredCasingType);
                boolean matches = currentCasing.getName().equals(tieredCasingType.getName());
                if (matches) {
                    CasingLinks.recordCasing(blockWorldState);
                }
                return matches;
            }
        };
    }

    public static Predicate<BlockWorldState> emitterPredicate() {
        return (blockWorldState) -> {
            IBlockState blockState = blockWorldState.getBlockState();
            if (!(blockState.getBlock() instanceof EmitterCasing motorCasing)) {
                return false;
            } else {
                EmitterCasing.CasingType tieredCasingType = motorCasing.getState(blockState);
                EmitterCasing.CasingType currentCasing = blockWorldState.getMatchContext().getOrPut("Emitter", tieredCasingType);
                boolean matches = currentCasing.getName().equals(tieredCasingType.getName());
                if (matches) {
                    CasingLinks.recordCasing(blockWorldState);
                }
                return matches;
            }
        };
    }

    public static Predicate<BlockWorldState> conveyorPredicate() {
        return (blockWorldState) -> {
            IBlockState blockState = blockWorldState.getBlockState();
            if (!(blockState.getBlock() instanceof ConveyorCasing motorCasing)) {
                return false;
            } else {
                ConveyorCasing.CasingType tieredCasingType = motorCasing.getState(blockState);
                ConveyorCasing.CasingType currentCasing = blockWorldState.getMatchContext().getOrPut("Conveyor", tieredCasingType);
                boolean matches = currentCasing.getName().equals(tieredCasingType.getName());
                if (matches) {
                    CasingLinks.recordCasing(blockWorldState);
                }
                return matches;
            }
        };
    }

    public static Predicate<BlockWorldState> fieldGenPredicate() {
        return (blockWorldState) -> {
            IBlockState blockState = blockWorldState.getBlockState();
            if (!(blockState.getBlock() instanceof FieldGenCasing motorCasing)) {
                return false;
            } else {
                FieldGenCasing.CasingType tieredCasingType = motorCasing.getState(blockState);
                FieldGenCasing.CasingType currentCasing = blockWorldState.getMatchContext().getOrPut("FieldGen", tieredCasingType);
                boolean matches = currentCasing.getName().equals(tieredCasingType.getName());
                if (matches) {
                    CasingLinks.recordCasing(blockWorldState);
                }
                return matches;
            }
        };
    }

    public static Predicate<BlockWorldState> pistonPredicate() {
        return (blockWorldState) -> {
            IBlockState blockState = blockWorldState.getBlockState();
            if (!(blockState.getBlock() instanceof PistonCasing motorCasing)) {
                return false;
            } else {
                PistonCasing.CasingType tieredCasingType = motorCasing.getState(blockState);
                PistonCasing.CasingType currentCasing = blockWorldState.getMatchContext().getOrPut("Piston", tieredCasingType);
                boolean matches = currentCasing.getName().equals(tieredCasingType.getName());
                if (matches) {
                    CasingLinks.recordCasing(blockWorldState);
                }
                return matches;
            }
        };
    }

    public static Predicate<BlockWorldState> pumpPredicate() {
        return (blockWorldState) -> {
            IBlockState blockState = blockWorldState.getBlockState();
            if (!(blockState.getBlock() instanceof PumpCasing motorCasing)) {
                return false;
            } else {
                PumpCasing.CasingType tieredCasingType = motorCasing.getState(blockState);
                PumpCasing.CasingType currentCasing = blockWorldState.getMatchContext().getOrPut("Pump", tieredCasingType);
                boolean matches = currentCasing.getName().equals(tieredCasingType.getName());
                if (matches) {
                    CasingLinks.recordCasing(blockWorldState);
                }
                return matches;
            }
        };
    }

    public static Predicate<BlockWorldState> robotArmPredicate() {
        return (blockWorldState) -> {
            IBlockState blockState = blockWorldState.getBlockState();
            if (!(blockState.getBlock() instanceof RobotArmCasing motorCasing)) {
                return false;
            } else {
                RobotArmCasing.CasingType tieredCasingType = motorCasing.getState(blockState);
                RobotArmCasing.CasingType currentCasing = blockWorldState.getMatchContext().getOrPut("RobotArm", tieredCasingType);
                boolean matches = currentCasing.getName().equals(tieredCasingType.getName());
                if (matches) {
                    CasingLinks.recordCasing(blockWorldState);
                }
                return matches;
            }
        };
    }

    public static Predicate<BlockWorldState> sensorPredicate() {
        return (blockWorldState) -> {
            IBlockState blockState = blockWorldState.getBlockState();
            if (!(blockState.getBlock() instanceof SensorCasing motorCasing)) {
                return false;
            } else {
                SensorCasing.CasingType tieredCasingType = motorCasing.getState(blockState);
                SensorCasing.CasingType currentCasing = blockWorldState.getMatchContext().getOrPut("Sensor", tieredCasingType);
                boolean matches = currentCasing.getName().equals(tieredCasingType.getName());
                if (matches) {
                    CasingLinks.recordCasing(blockWorldState);
                }
                return matches;
            }
        };
    }

    @Override
    public void invalidateStructure() {
        super.invalidateStructure();
        this.maxVoltage = 0;
        ((LargeSimpleMultiblockRecipeLogic) this.recipeMapWorkable).invalidate();
    }

    @Override
    public boolean checkRecipe(Recipe recipe, boolean consumeIfSuccess) {
        return recipe.getEUt() <= maxVoltage;
    }

    @Override
    protected void addDisplayText(List<ITextComponent> textList) {
        super.addDisplayText(textList);
        if (isStructureFormed() && !hasProblems())
            textList.add(new TextComponentTranslation("gregtech.multiblock.universal.framework", this.maxVoltage));
    }

    public static class LargeSimpleMultiblockRecipeLogic extends GAMultiblockRecipeLogic {

        private final int EUtPercentage;
        private final int durationPercentage;
        private final int chancePercentage;
        private final int stack;
        public RecipeMap<?> recipeMap;

        public LargeSimpleMultiblockRecipeLogic(RecipeMapMultiblockController tileEntity, int EUtPercentage, int durationPercentage, int chancePercentage, int stack) {
            this(tileEntity, EUtPercentage, durationPercentage, chancePercentage, stack, 16);
        }

        public LargeSimpleMultiblockRecipeLogic(RecipeMapMultiblockController tileEntity, int EUtPercentage, int durationPercentage, int chancePercentage, int stack, int recipeCacheSize) {
            super(tileEntity, recipeCacheSize);
            this.EUtPercentage = EUtPercentage;
            this.durationPercentage = durationPercentage;
            this.chancePercentage = chancePercentage;
            this.stack = stack;
            this.recipeMap = tileEntity.recipeMap;
        }

        public int getEUtPercentage() {
            return EUtPercentage;
        }

        public int getDurationPercentage() {
            return durationPercentage;
        }

        public int getChancePercentage() {
            return chancePercentage;
        }

        public int getStack() {
            return stack;
        }

        protected List<IItemHandlerModifiable> getInputBuses() {
            RecipeMapMultiblockController controller = (RecipeMapMultiblockController) metaTileEntity;
            return controller.getAbilities(MultiblockAbility.IMPORT_ITEMS);
        }

        /**
         * Used to reset cached values after multiblock structure deforms
         */
        @Override
        protected void invalidate() {
            super.invalidate();
        }

//        @Override
//        protected boolean trySearchNewRecipeCombined() {
//            long maxVoltage = getMaxVoltage();
//            if (metaTileEntity instanceof LargeSimpleRecipeMapMultiblockController)
//                maxVoltage = ((LargeSimpleRecipeMapMultiblockController) metaTileEntity).maxVoltage;
//            Recipe currentRecipe = null;
//            IItemHandlerModifiable importInventory = getInputInventory();
//            IMultipleTankHandler importFluids = getInputTank();
//            boolean dirty = checkRecipeInputsDirty(importInventory, importFluids);
//            //inverse of logic in normal AbstractRecipeLogic
//            //for MultiSmelter, we can reuse previous recipe if inputs didn't change
//            //otherwise, we need to recompute it for new ingredients
//            //but technically, it means we can cache multi smelter recipe, but changing inputs have more priority
//            if (dirty || forceRecipeRecheck) {
//                this.forceRecipeRecheck = false;
//                //else, try searching new recipe for given inputs
//                currentRecipe = findRecipe(maxVoltage, importInventory, importFluids);
//                if (currentRecipe != null) {
//                    this.previousRecipe.put(currentRecipe);
//                }
//            } else {
//                Recipe foundRecipe = this.previousRecipe.get(importInventory, importFluids);
//                //if previous recipe still matches inputs, try to use it
//                if (foundRecipe != null) {
//                    currentRecipe = foundRecipe;
//                }
//            }
//            if (currentRecipe != null && setupAndConsumeRecipeInputs(currentRecipe)) {
//                setupRecipe(currentRecipe);
//                return true;
//            }
//            return false;
//        }

        @Override
        protected boolean trySearchNewRecipeCombined() {
            long maxVoltage = getMaxVoltage();
            if (metaTileEntity instanceof LargeSimpleRecipeMapMultiblockController)
                maxVoltage = ((LargeSimpleRecipeMapMultiblockController) metaTileEntity).maxVoltage;
            Recipe currentRecipe = null;
            IItemHandlerModifiable importInventory = getInputInventory();
            IMultipleTankHandler importFluids = getInputTank();
            Recipe foundRecipe = this.previousRecipe.get(importInventory, importFluids);
            if (foundRecipe != null) {
                currentRecipe = foundRecipe;
            } else {
                boolean dirty = checkRecipeInputsDirty(importInventory, importFluids);
                if (dirty || this.forceRecipeRecheck) {
                    this.forceRecipeRecheck = false;
                    currentRecipe = findRecipe(maxVoltage, importInventory, importFluids, this.useOptimizedRecipeLookUp);
                    if (currentRecipe != null) {
                        this.previousRecipe.put(currentRecipe);
                        this.previousRecipe.cacheUnutilized();
                    }
                }
            }

            if (currentRecipe == null) {
                return false;
            }
            currentRecipe = createRecipe(maxVoltage, importInventory, importFluids, currentRecipe);
            if (currentRecipe == null) {
                return false;
            }

            if (!setupAndConsumeRecipeInputs(currentRecipe)) {
                return false;
            }
            if (foundRecipe != null) {
                this.previousRecipe.cacheUtilized();
            }
            setupRecipe(currentRecipe);
            return true;
        }

        @Override
        protected boolean trySearchNewRecipeDistinct() {
            long maxVoltage = getMaxVoltage();

            if (metaTileEntity instanceof LargeSimpleRecipeMapMultiblockController) {
                maxVoltage =
                        ((LargeSimpleRecipeMapMultiblockController) metaTileEntity).maxVoltage;
            }

            List<IItemHandlerModifiable> importInventory = getInputBuses();
            IMultipleTankHandler importFluids = getInputTank();

            if (importInventory.isEmpty()) {
                return false;
            }

            // Check shared fluid inputs only once.
            boolean fluidsDirty = checkFluidsDirty(importFluids);

            // Preserve forced checking across every input bus.
            boolean force = this.forceRecipeRecheck;
            this.forceRecipeRecheck = false;

            boolean[] itemsDirty = new boolean[importInventory.size()];
            boolean[] failedCachedRecipe = new boolean[importInventory.size()];

            // Check all buses before attempting recipe execution.
            for (int i = 0; i < importInventory.size(); i++) {
                itemsDirty[i] = checkItemsDirty(importInventory.get(i), i);
            }

            if (lastRecipeIndex < 0 ||
                    lastRecipeIndex >= importInventory.size()) {
                lastRecipeIndex = 0;
            }

            // Try cached recipes first.
            for (int offset = 0; offset < importInventory.size(); offset++) {

                int i = (lastRecipeIndex + offset) % importInventory.size();

                IItemHandlerModifiable bus = importInventory.get(i);

                Recipe cachedRecipe = this.previousRecipe.get(bus, importFluids);

                if (cachedRecipe == null) {
                    continue;
                }

                Recipe currentRecipe = createRecipe(
                        maxVoltage,
                        bus,
                        importFluids,
                        cachedRecipe
                );

                if (currentRecipe != null &&
                        setupAndConsumeRecipeInputs(currentRecipe, i)) {

                    this.previousRecipe.cacheUtilized();

                    lastRecipeIndex = i;
                    setupRecipe(currentRecipe);

                    return true;
                }

                failedCachedRecipe[i] = true;
            }

            // Search new recipes when necessary.
            for (int i = 0; i < importInventory.size(); i++) {

                boolean dirty = itemsDirty[i] || fluidsDirty;

                if (!dirty && !force && !failedCachedRecipe[i]) {
                    continue;
                }

                IItemHandlerModifiable bus = importInventory.get(i);

                Recipe matchingRecipe = findRecipe(
                        maxVoltage,
                        bus,
                        importFluids,
                        this.useOptimizedRecipeLookUp
                );

                if (matchingRecipe == null) {
                    continue;
                }

                this.previousRecipe.put(matchingRecipe);
                this.previousRecipe.cacheUnutilized();

                Recipe currentRecipe = createRecipe(
                        maxVoltage,
                        bus,
                        importFluids,
                        matchingRecipe
                );

                if (currentRecipe == null) {
                    continue;
                }

                if (!setupAndConsumeRecipeInputs(currentRecipe, i)) {
                    continue;
                }

                lastRecipeIndex = i;
                setupRecipe(currentRecipe);

                return true;
            }

            return false;
        }

        @Override
        protected Recipe findRecipe(long maxVoltage, IItemHandlerModifiable inputs, IMultipleTankHandler fluidInputs, boolean useOptimizedRecipeLookUp) {
            return super.findRecipe(maxVoltage, inputs, fluidInputs, useOptimizedRecipeLookUp);
//            if (recipe != null)
//                return createRecipe(maxVoltage, inputs, fluidInputs, recipe);
//            return null;
        }

        protected Recipe createRecipe(long maxVoltage, IItemHandlerModifiable inputs, IMultipleTankHandler fluidInputs, Recipe matchingRecipe) {
            int maxItemsLimit = this.stack;
            int EUt;
            int duration;
            int currentTier = getOverclockingTier(maxVoltage);
            int tierNeeded;
            int minMultiplier = maxItemsLimit;

            tierNeeded = Math.max(1, GAUtility.getTierByVoltage(matchingRecipe.getEUt()));

            long calculatedLimit =
                    (long) this.stack * (currentTier - tierNeeded);

            maxItemsLimit = (int) Math.min(Integer.MAX_VALUE, Math.max(1L, calculatedLimit));

            if (maxItemsLimit == 1) {
                return matchingRecipe;
            }

            Set<ItemStack> countIngredients = new HashSet<>();
            if (!matchingRecipe.getInputs().isEmpty()) {
                this.findIngredients(countIngredients, inputs);
                minMultiplier = Math.min(maxItemsLimit, this.getMinRatioItem(countIngredients, matchingRecipe, maxItemsLimit));
            }

            if (!matchingRecipe.getFluidInputs().isEmpty()) {

                int fluidMultiplier = getMinRatioFluid(fluidInputs, matchingRecipe, maxItemsLimit);

                minMultiplier = Math.min(minMultiplier, fluidMultiplier);}

            if (minMultiplier == Integer.MAX_VALUE) {
                GALog.logger.error(
                        "Cannot calculate ratio of items for large multiblocks"
                );
                return null;
            }

// No valid parallels can be created.
            if (minMultiplier <= 0) {
                return null;
            }

            EUt = matchingRecipe.getEUt();
            duration = matchingRecipe.getDuration();

            int tierDiff = currentTier - tierNeeded;
            for (int i = 0; i < tierDiff; i++) {
                int attemptItemsLimit = this.stack;
                attemptItemsLimit *= tierDiff - i;
                attemptItemsLimit = Math.max(1, attemptItemsLimit);
                attemptItemsLimit = Math.min(minMultiplier, attemptItemsLimit);
                List<CountableIngredient> newRecipeInputs = new ArrayList<>();
                List<FluidStack> newFluidInputs = new ArrayList<>();
                List<ItemStack> outputI = new ArrayList<>();
                List<FluidStack> outputF = new ArrayList<>();
                this.multiplyInputsAndOutputs(newRecipeInputs, newFluidInputs, outputI, outputF, matchingRecipe, attemptItemsLimit);


                RecipeBuilder<?> newRecipe = recipeMap.recipeBuilder();
                copyChancedItemOutputs(newRecipe, matchingRecipe, attemptItemsLimit);

                // determine if there is enough room in the output to fit all of this
                // if there isn't, we can't process this recipe.
                List<ItemStack> totalOutputs = newRecipe.getChancedOutputs().stream().map(Recipe.ChanceEntry::getItemStack).collect(Collectors.toList());
                totalOutputs.addAll(outputI);

                newRecipe.inputsIngredients(newRecipeInputs)
                        .fluidInputs(newFluidInputs)
                        .outputs(outputI)
                        .fluidOutputs(outputF)
                        .EUt((int) Math.min(Integer.MAX_VALUE, Math.max(1, (long) EUt * this.EUtPercentage / 100)))
                        .duration((int) Math.max(3, duration * (this.durationPercentage / 100.0)));

                return newRecipe.build().getResult();
            }
            return matchingRecipe;
        }

        protected void copyChancedItemOutputs(RecipeBuilder<?> newRecipe, Recipe oldRecipe, int multiplier) {
            for (Recipe.ChanceEntry s : oldRecipe.getChancedOutputs()) {
                int chance = Math.min(10000, s.getChance() * this.chancePercentage / 100);
                int boost = s.getBoostPerTier() * this.chancePercentage / 100;
                ItemStack stack = s.getItemStack().copy();
                int count = stack.getCount();
                stack.setCount(count * multiplier);
                newRecipe.chancedOutput(stack, chance, boost);
            }
        }


        protected void findIngredients(
                Set<ItemStack> countIngredients,
                IItemHandlerModifiable inputs) {

            for (int slot = 0; slot < inputs.getSlots(); slot++) {
                ItemStack stack = inputs.getStackInSlot(slot);

                if (stack.isEmpty()) {
                    continue;
                }

                boolean found = false;

                for (ItemStack existing : countIngredients) {
                    if (ItemStack.areItemsEqual(existing, stack) &&
                            ItemStack.areItemStackTagsEqual(existing, stack)) {

                        existing.setCount(
                                existing.getCount() + stack.getCount()
                        );

                        found = true;
                        break;
                    }
                }

                if (!found) {
                    countIngredients.add(stack.copy());
                }
            }
        }


        protected int getMinRatioItem(
                Set<ItemStack> countIngredients,
                Recipe recipe,
                int maxItemsLimit) {

            if (maxItemsLimit <= 0) {
                return 0;
            }

            List<CountableIngredient> required = new ArrayList<>();

            for (CountableIngredient ingredient : recipe.getInputs()) {
                if (ingredient.getCount() > 0) {
                    required.add(ingredient);
                }
            }

            if (required.isEmpty()) {
                return maxItemsLimit;
            }

            List<ItemStack> available = new ArrayList<>();

            for (ItemStack stack : countIngredients) {
                if (stack != null && !stack.isEmpty()
                        && stack.getCount() > 0) {
                    available.add(stack);
                }
            }

            if (available.isEmpty()) {
                return 0;
            }

            int itemCount = available.size();
            int ingredientCount = required.size();

            // Precompute ingredient matching once.
            boolean[][] matches = new boolean[itemCount][ingredientCount];

            long[] quantities = new long[itemCount];
            long[] requirements = new long[ingredientCount];

            long totalAvailable = 0;
            long totalPerParallel = 0;

            for (int i = 0; i < itemCount; i++) {
                ItemStack stack = available.get(i);

                quantities[i] = stack.getCount();
                totalAvailable += quantities[i];

                for (int j = 0; j < ingredientCount; j++) {
                    matches[i][j] =
                            required.get(j).getIngredient().apply(stack);
                }
            }

            for (int j = 0; j < ingredientCount; j++) {
                requirements[j] = required.get(j).getCount();
                totalPerParallel += requirements[j];

                boolean found = false;

                for (int i = 0; i < itemCount; i++) {
                    if (matches[i][j]) {
                        found = true;
                        break;
                    }
                }

                if (!found) {
                    return 0;
                }
            }

            // Simple upper bound before expensive allocation checks.
            int high = (int) Math.min(
                    (long) maxItemsLimit,
                    totalAvailable / totalPerParallel
            );

            int low = 0;

            while (low < high) {
                int mid = low + (high - low + 1) / 2;

                if (canAllocateIngredients(
                        quantities,
                        requirements,
                        matches,
                        mid)) {

                    low = mid;
                } else {
                    high = mid - 1;
                }
            }

            return low;
        }

        private boolean canAllocateIngredients(
                long[] quantities,
                long[] requirements,
                boolean[][] matches,
                int multiplier) {

            if (multiplier <= 0) {
                return true;
            }

            int itemCount = quantities.length;
            int ingredientCount = requirements.length;

            int source = 0;
            int itemStart = 1;
            int ingredientStart = itemStart + itemCount;
            int sink = ingredientStart + ingredientCount;

            long[][] capacity = new long[sink + 1][sink + 1];

            long totalRequired = 0;

            for (int i = 0; i < itemCount; i++) {
                capacity[source][itemStart + i] = quantities[i];
            }

            for (int j = 0; j < ingredientCount; j++) {
                long amount = requirements[j] * multiplier;

                capacity[ingredientStart + j][sink] = amount;
                totalRequired += amount;
            }

            // Construct only allowed item-to-ingredient connections.
            for (int i = 0; i < itemCount; i++) {
                for (int j = 0; j < ingredientCount; j++) {
                    if (matches[i][j]) {
                        capacity[itemStart + i][ingredientStart + j] =
                                quantities[i];
                    }
                }
            }

            return calculateMaxFlow(capacity, source, sink, totalRequired)
                    >= totalRequired;
        }

        private long calculateMaxFlow(
                long[][] capacity,
                int source,
                int sink,
                long requiredFlow) {

            int nodeCount = capacity.length;
            long totalFlow = 0;

            while (totalFlow < requiredFlow) {
                int[] parent = new int[nodeCount];
                Arrays.fill(parent, -1);

                parent[source] = source;

                ArrayDeque<Integer> queue = new ArrayDeque<>();
                queue.add(source);

                // Breadth-first search for an augmenting path.
                while (!queue.isEmpty() && parent[sink] == -1) {
                    int current = queue.poll();

                    for (int next = 0; next < nodeCount; next++) {
                        if (parent[next] == -1 &&
                                capacity[current][next] > 0) {

                            parent[next] = current;
                            queue.add(next);

                            if (next == sink) {
                                break;
                            }
                        }
                    }
                }

                if (parent[sink] == -1) {
                    break;
                }

                long pathFlow = requiredFlow - totalFlow;

                for (int node = sink; node != source;
                     node = parent[node]) {

                    int previous = parent[node];

                    pathFlow = Math.min(
                            pathFlow,
                            capacity[previous][node]
                    );
                }

                for (int node = sink; node != source;
                     node = parent[node]) {

                    int previous = parent[node];

                    capacity[previous][node] -= pathFlow;
                    capacity[node][previous] += pathFlow;
                }

                totalFlow += pathFlow;
            }

            return totalFlow;
        }

        protected int getMinRatioFluid(
                IMultipleTankHandler fluidInputs,
                Recipe recipe,
                int maxItemsLimit) {

            if (maxItemsLimit <= 0) {
                return 0;
            }

            List<FluidStack> requiredFluids = recipe.getFluidInputs();

            if (requiredFluids.isEmpty()) {
                return maxItemsLimit;
            }

            int minMultiplier = maxItemsLimit;

            boolean[] processed = new boolean[requiredFluids.size()];
            boolean hasConsumable = false;

            for (int i = 0; i < requiredFluids.size(); i++) {

                if (processed[i]) {
                    continue;
                }

                FluidStack required = requiredFluids.get(i);

                if (required == null || required.amount <= 0) {
                    processed[i] = true;
                    continue;
                }

                processed[i] = true;
                hasConsumable = true;

                // Combine all recipe requirements for this fluid.
                long totalRequired = required.amount;

                for (int j = i + 1; j < requiredFluids.size(); j++) {

                    FluidStack other = requiredFluids.get(j);

                    if (other == null || other.amount <= 0) {
                        continue;
                    }

                    if (required.isFluidEqual(other)) {
                        totalRequired += other.amount;
                        processed[j] = true;
                    }
                }

                // Count matching fluid across every input tank.
                long totalAvailable = 0;

                for (IFluidTank tank : fluidInputs) {

                    FluidStack available = tank.getFluid();

                    if (available == null || available.amount <= 0) {
                        continue;
                    }

                    if (required.isFluidEqual(available)) {
                        totalAvailable += available.amount;
                    }
                }

                // Calculate maximum parallels for this fluid type.
                long possibleParallels = totalAvailable / totalRequired;

                minMultiplier = (int) Math.min(
                        (long) minMultiplier,
                        possibleParallels
                );

                if (minMultiplier == 0) {
                    return 0;
                }
            }

            // No consumable fluids restrict parallel processing.
            if (!hasConsumable) {
                return maxItemsLimit;
            }

            return minMultiplier;
        }

        protected void multiplyInputsAndOutputs(List<CountableIngredient> newRecipeInputs, List<FluidStack> newFluidInputs, List<ItemStack> outputI, List<FluidStack> outputF, Recipe r, int multiplier) {
            for (CountableIngredient ci : r.getInputs()) {
                CountableIngredient newIngredient = new CountableIngredient(ci.getIngredient(), ci.getCount() * multiplier);
                newRecipeInputs.add(newIngredient);
            }
            for (FluidStack fs : r.getFluidInputs()) {

                FluidStack newFluid = fs.copy();

                if (fs.amount > 0) {
                    long newAmount = (long) fs.amount * multiplier;

                    if (newAmount > Integer.MAX_VALUE) {
                        throw new IllegalArgumentException(
                                "Scaled fluid input exceeds integer capacity"
                        );
                    }

                    newFluid.amount = (int) newAmount;
                }

                newFluidInputs.add(newFluid);

            }
            for (ItemStack s : r.getOutputs()) {
                int num = s.getCount() * multiplier;
                ItemStack itemCopy = s.copy();
                itemCopy.setCount(num);
                outputI.add(itemCopy);
            }
            for (FluidStack f : r.getFluidOutputs()) {
                int fluidNum = f.amount * multiplier;
                FluidStack fluidCopy = f.copy();
                fluidCopy.amount = fluidNum;
                outputF.add(fluidCopy);
            }
        }

        protected void setupRecipe(Recipe recipe) {
            long maxVoltage = getMaxVoltage();
            if (metaTileEntity instanceof LargeSimpleRecipeMapMultiblockController)
                maxVoltage = ((LargeSimpleRecipeMapMultiblockController) metaTileEntity).maxVoltage;
            int[] resultOverclock = calculateOverclock(recipe.getEUt(), maxVoltage, recipe.getDuration());
            this.progressTime = 1;
            setMaxProgress(resultOverclock[1]);
            this.recipeEUt = resultOverclock[0];
            this.fluidOutputs = GTUtility.copyFluidList(recipe.getFluidOutputs());
            int tier = getMachineTierForRecipe(recipe);
            this.itemOutputs = GTUtility.copyStackList(recipe.getResultItemOutputs(Integer.MAX_VALUE, random, tier));
            if (this.wasActiveAndNeedsUpdate) {
                this.wasActiveAndNeedsUpdate = false;
            } else {
                this.setActive(true);
            }
        }

    }


}
