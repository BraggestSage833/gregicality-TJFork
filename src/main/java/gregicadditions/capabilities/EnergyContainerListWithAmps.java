package gregicadditions.capabilities;

import gregtech.api.capability.IEnergyContainer;
import net.minecraft.util.EnumFacing;

import java.util.List;

public class EnergyContainerListWithAmps implements IEnergyContainer {

    private final List<IEnergyContainer> energyContainerList;

    public EnergyContainerListWithAmps(List<IEnergyContainer> energyContainerList) {
        this.energyContainerList = energyContainerList;
    }

    private static long saturatedAdd(long a, long b) {
        if (b > 0 && a > Long.MAX_VALUE - b) return Long.MAX_VALUE;
        if (b < 0 && a < Long.MIN_VALUE - b) return Long.MIN_VALUE;
        return a + b;
    }

    private static long saturatedMultiply(long a, long b) {
        if (a <= 0 || b <= 0) return 0L;
        if (a > Long.MAX_VALUE / b) return Long.MAX_VALUE;
        return a * b;
    }

    @Override
    public long acceptEnergyFromNetwork(EnumFacing side, long voltage, long amperage) {
        if (amperage <= 0) return 0L;

        long amperesUsed = 0L;

        for (IEnergyContainer container : energyContainerList) {
            long remaining = amperage - amperesUsed;
            if (remaining <= 0) break;

            long accepted = container.acceptEnergyFromNetwork(null, voltage, remaining);

            if (accepted > 0) {
                amperesUsed += Math.min(accepted, remaining);
            }
        }

        return amperesUsed;
    }

    @Override
    public long changeEnergy(long energyToAdd) {
        if (energyToAdd == 0L) return 0L;

        long energyChanged = 0L;

        for (IEnergyContainer container : energyContainerList) {
            long remaining = energyToAdd - energyChanged;
            if (remaining == 0L) break;

            long changed = container.changeEnergy(remaining);

            if (energyToAdd > 0) {
                if (changed <= 0) continue;
                changed = Math.min(changed, remaining);
            } else {
                if (changed >= 0) continue;
                changed = Math.max(changed, remaining);
            }

            energyChanged += changed;
        }

        return energyChanged;
    }

    @Override
    public long getEnergyStored() {
        long total = 0L;

        for (IEnergyContainer container : energyContainerList) {
            total = saturatedAdd(total, Math.max(0L, container.getEnergyStored()));
            if (total == Long.MAX_VALUE) break;
        }

        return total;
    }

    @Override
    public long getEnergyCapacity() {
        long total = 0L;

        for (IEnergyContainer container : energyContainerList) {
            total = saturatedAdd(total, Math.max(0L, container.getEnergyCapacity()));
            if (total == Long.MAX_VALUE) break;
        }

        return total;
    }

    @Override
    public long getInputAmperage() {
        long total = 0L;

        for (IEnergyContainer container : energyContainerList) {
            total = saturatedAdd(total, Math.max(0L, container.getInputAmperage()));
            if (total == Long.MAX_VALUE) break;
        }

        return total;
    }

    @Override
    public long getOutputAmperage() {
        long total = 0L;

        for (IEnergyContainer container : energyContainerList) {
            total = saturatedAdd(total, Math.max(0L, container.getOutputAmperage()));
            if (total == Long.MAX_VALUE) break;
        }

        return total;
    }

    @Override
    public long getInputVoltage() {
        long total = 0L;

        for (IEnergyContainer container : energyContainerList) {
            long voltage = Math.max(0L, container.getInputVoltage());
            long amperage = Math.max(0L, container.getInputAmperage());

            total = saturatedAdd(total, saturatedMultiply(voltage, amperage));

            if (total == Long.MAX_VALUE) break;
        }

        return total;
    }

    @Override
    public long getOutputVoltage() {
        long total = 0L;

        for (IEnergyContainer container : energyContainerList) {
            long voltage = Math.max(0L, container.getOutputVoltage());
            long amperage = Math.max(0L, container.getOutputAmperage());

            total = saturatedAdd(total, saturatedMultiply(voltage, amperage));

            if (total == Long.MAX_VALUE) break;
        }

        return total;
    }

    @Override
    public boolean inputsEnergy(EnumFacing side) {
        return true;
    }

    @Override
    public boolean outputsEnergy(EnumFacing side) {
        return true;
    }
}