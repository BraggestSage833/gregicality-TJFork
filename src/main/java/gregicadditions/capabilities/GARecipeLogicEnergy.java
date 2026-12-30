package gregicadditions.capabilities;

import gregicadditions.GAValues;
import gregtech.api.capability.IEnergyContainer;
import gregtech.api.capability.impl.RecipeLogicEnergy;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.recipes.RecipeMap;

import java.util.function.Supplier;


public class GARecipeLogicEnergy extends RecipeLogicEnergy {
    public GARecipeLogicEnergy(MetaTileEntity tileEntity, RecipeMap<?> recipeMap, Supplier<IEnergyContainer> energyContainer) {
        super(tileEntity, recipeMap, energyContainer);
    }

    private static byte getTierByVoltage(long voltage) {
        byte tier = 0;
        while (++tier < GAValues.V.length) {
            if (voltage == GAValues.V[tier]) {
                return tier;
            } else if (voltage < GAValues.V[tier]) {
                return (byte) Math.max(0, tier - 1);
            }
        }
        return (byte) Math.min(GAValues.V.length -1, tier);
    }
    @Override
    protected long[] calculateOverclock(long EUt, long voltage, int duration) {
        if (!allowOverclocking || voltage <= 0 || duration <= 0 || EUt == Long.MIN_VALUE) {
            return new long[]{EUt, Math.max(1, duration)};
        }
        boolean negativeEU = EUt < 0;
        long resultEUt = Math.abs(EUt);
        double resultDuration = duration;

        if (resultEUt > voltage) {
            return new long[]{EUt, duration};
        }

        if (resultEUt <= 16) {
            while (resultDuration > 1.0 && resultEUt <= voltage / 4L) {
                resultEUt *= 4L;
                resultDuration /= 2.0;
            }
        } else {
            while (resultDuration >= 3.0 && resultEUt <= voltage / 4L) {
                resultEUt *= 4L;
                resultDuration /= 2.8;
            }
        }

        return new long[]{negativeEU ? -resultEUt : resultEUt, Math.max(1, (int) Math.ceil(resultDuration))};
    }
    protected int getOverclockingTier(long voltage) {
        return getTierByVoltage(voltage);
    }

}
