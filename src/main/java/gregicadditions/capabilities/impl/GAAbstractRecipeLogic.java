package gregicadditions.capabilities.impl;

import gregicadditions.GAValues;
import gregtech.api.GTValues;
import gregtech.api.capability.impl.AbstractRecipeLogic;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.recipes.RecipeMap;
import gregtech.api.util.GTUtility;

public abstract class GAAbstractRecipeLogic extends AbstractRecipeLogic {
    public GAAbstractRecipeLogic(MetaTileEntity tileEntity, RecipeMap<?> recipeMap) {
        super(tileEntity, recipeMap);
    }

    @Override
    protected long[] calculateOverclock(long EUt, long voltage, int duration) {
        if (!allowOverclocking || voltage <= 0 || duration <= 0 || EUt == Long.MIN_VALUE) {
            return new long[]{EUt, duration};
        }

        boolean negativeEU = EUt < 0;
        long resultEUt = Math.abs(EUt);
        double resultDuration = duration;

        // Do not overclock if the recipe already exceeds available voltage.
        if (resultEUt > voltage) {
            return new long[]{EUt, duration};
        }
        while (resultDuration >= 1.0 && resultEUt <= voltage / 4L) {
            resultEUt *= 4L;
            resultDuration /= 2.8;
        }

        return new long[]{negativeEU ? -resultEUt : resultEUt, Math.max(1, (int) Math.ceil(resultDuration))};
    }
}
