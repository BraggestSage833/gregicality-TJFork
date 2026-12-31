package gregicadditions.machines.energy;

import codechicken.lib.render.CCRenderState;
import codechicken.lib.render.pipeline.IVertexOperation;
import codechicken.lib.vec.Matrix4;
import com.google.common.collect.Lists;
import gregicadditions.capabilities.EnergyContainerListWithAmps;
import gregtech.api.capability.IEnergyContainer;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.MetaTileEntityHolder;
import gregtech.api.metatileentity.multiblock.IMultiblockPart;
import gregtech.api.metatileentity.multiblock.MultiblockAbility;
import gregtech.api.metatileentity.multiblock.MultiblockWithDisplayBase;
import gregtech.api.multiblock.BlockPattern;
import gregtech.api.multiblock.FactoryBlockPattern;
import gregtech.api.multiblock.PatternMatchContext;
import gregtech.api.render.ICubeRenderer;
import gregtech.api.render.Textures;
import gregtech.common.blocks.BlockMetalCasing;
import gregtech.common.blocks.MetaBlocks;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;

import java.text.DecimalFormat;
import java.util.List;
import java.util.Map;

public class TileEntityLargeTransformer extends MultiblockWithDisplayBase {

    private static final MultiblockAbility<?>[] ALLOWED_ABILITIES = {MultiblockAbility.OUTPUT_ENERGY, MultiblockAbility.INPUT_ENERGY};

    private IEnergyContainer input;
    private IEnergyContainer output;
    private boolean isActive = false;
    private long currentDrain = 0;
    private long drain = 0;
    DecimalFormat formatter = new DecimalFormat("#0.00");

    public TileEntityLargeTransformer(ResourceLocation metaTileEntityId) {
        super(metaTileEntityId);
    }


    @Override
    public void invalidateStructure() {
        super.invalidateStructure();
        resetTileAbilities();
        if (isActive)
            setActive(false);
    }

    @Override
    protected void formStructure(PatternMatchContext context) {
        super.formStructure(context);
        initializeAbilities();
    }

    private void initializeAbilities() {
        this.input = new EnergyContainerListWithAmps(getAbilities(MultiblockAbility.INPUT_ENERGY));
        this.output = new EnergyContainerListWithAmps(getAbilities(MultiblockAbility.OUTPUT_ENERGY));
    }

    private void resetTileAbilities() {
        this.input = new EnergyContainerListWithAmps(Lists.newArrayList());
        this.output = new EnergyContainerListWithAmps(Lists.newArrayList());
    }


    @Override
    protected void updateFormedValid() {
        if (getWorld().isRemote) {
            return;
        }
        long inputStored = input.getEnergyStored();
        long outputStored = output.getEnergyStored();
        long outputCapacity = output.getEnergyCapacity();

        long availableSpace = Math.max(0L, outputCapacity - outputStored);

        if (inputStored > 0 && availableSpace > 0) {
            long transfer = Math.min(inputStored, availableSpace);

            long accepted = output.addEnergy(transfer);

            if (accepted > 0) {
                long removed = input.removeEnergy(accepted);

                if (removed > 0) {
                    currentDrain = currentDrain > Long.MAX_VALUE - removed ? Long.MAX_VALUE : currentDrain + removed;
                }
            }
        }
        boolean shouldBeActive = inputStored > 0 && availableSpace > 0;

        if (isActive != shouldBeActive) {
            setActive(shouldBeActive);
        }
        if (getOffsetTimer() % 20 == 0) {
            drain = currentDrain / 20L;
            currentDrain = 0L;
        }
    }

    @Override
    protected BlockPattern createStructurePattern() {
        return FactoryBlockPattern.start()
                .aisle("ASA")
                .where('S', selfPredicate())
                .where('A', statePredicate(getCasingState()).or(abilityPartPredicate(ALLOWED_ABILITIES)))
                .build();
    }

    @Override
    protected boolean checkStructureComponents(List<IMultiblockPart> parts, Map<MultiblockAbility<Object>, List<Object>> abilities) {
        return abilities.containsKey(MultiblockAbility.INPUT_ENERGY) && abilities.containsKey(MultiblockAbility.OUTPUT_ENERGY);
    }

    public IBlockState getCasingState() {
        return MetaBlocks.METAL_CASING.getState(BlockMetalCasing.MetalCasingType.ALUMINIUM_FROSTPROOF);
    }

    @Override
    public ICubeRenderer getBaseTexture(IMultiblockPart sourcePart) {
        return Textures.FROST_PROOF_CASING;
    }

    @Override
    public MetaTileEntity createMetaTileEntity(MetaTileEntityHolder holder) {
        return new TileEntityLargeTransformer(metaTileEntityId);
    }

    @Override
    public void renderMetaTileEntity(CCRenderState renderState, Matrix4 translation, IVertexOperation[] pipeline) {
        super.renderMetaTileEntity(renderState, translation, pipeline);
        Textures.MULTIBLOCK_WORKABLE_OVERLAY.render(renderState, translation, pipeline, getFrontFacing(), isActive);
    }

    protected void setActive(boolean active) {
        if (this.isActive == active) {
            return;
        }
        this.isActive = active;
        markDirty();
        if (!getWorld().isRemote) {
            writeCustomData(1, buf -> buf.writeBoolean(active));
        }
    }

    @Override
    public void receiveCustomData(int dataId, PacketBuffer buf) {
        super.receiveCustomData(dataId, buf);
        if (dataId == 1) {
            this.isActive = buf.readBoolean();
            getHolder().scheduleChunkForRenderUpdate();
        }
    }

    @Override
    public void writeInitialSyncData(PacketBuffer buf) {
        super.writeInitialSyncData(buf);
        buf.writeBoolean(isActive);
    }

    @Override
    public void receiveInitialSyncData(PacketBuffer buf) {
        super.receiveInitialSyncData(buf);
        this.isActive = buf.readBoolean();
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound data) {
        data.setBoolean("isActive", this.isActive);
        return super.writeToNBT(data);
    }

    @Override
    public void readFromNBT(NBTTagCompound data) {
        super.readFromNBT(data);
        this.isActive = data.getBoolean("isActive");
    }

    @Override
    protected void addDisplayText(List<ITextComponent> textList) {
        if (!isStructureFormed()) {
            return;
        }
        long inputVoltage = input.getInputVoltage();
        long inputAmperage = input.getInputAmperage();
        long outputVoltage = output.getOutputVoltage();
        long outputAmperage = output.getOutputAmperage();

        textList.add(new TextComponentTranslation("gregtech.multiblock.large_transformer.input", inputAmperage > 0 ? inputVoltage / inputAmperage : 0L, inputAmperage));

        textList.add(new TextComponentTranslation("gregtech.multiblock.large_transformer.output", outputAmperage > 0 ? outputVoltage / outputAmperage : 0L, outputAmperage));

        double inputAverage = inputVoltage > 0 ? (double) drain / inputVoltage : 0.0;
        double outputAverage = outputVoltage > 0 ? (double) drain / outputVoltage : 0.0;

        textList.add(new TextComponentTranslation("gregtech.multiblock.large_transformer.input_average", formatter.format(inputAverage)));

        textList.add(new TextComponentTranslation("gregtech.multiblock.large_transformer.output_average", formatter.format(outputAverage)));
    }
}
