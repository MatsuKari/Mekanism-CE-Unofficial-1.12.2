package mekanism.common.content;

import mekanism.api.gas.Gas;
import mekanism.api.heat.HeatAPI;
import mekanism.common.MekanismFluids;
import mekanism.common.config.MekanismConfig;
import mekanism.common.content.boiler.SynchronizedBoilerData;

import javax.annotation.Nullable;

/**
 * Gases that a fission reactor heats up and that a boiler cools down again.
 */
public enum GasCoolant {
    SODIUM(MekanismFluids.Sodium, MekanismFluids.SuperheatedSodium, "fission.cooling.sodium"),
    UNSTABLE_DIMENSIONAL(MekanismFluids.UnstableDimensional, MekanismFluids.SuperheatedUnstableDimensional, "fission.cooling.unstabledimensional");

    private static final GasCoolant[] VALUES = values();
    private static final double DEFAULT_UNSTABLE_DIMENSIONAL_THERMAL_ENTHALPY = 50;

    private final Gas cooled;
    private final Gas heated;
    private final String coolingKey;

    GasCoolant(Gas cooled, Gas heated, String coolingKey) {
        this.cooled = cooled;
        this.heated = heated;
        this.coolingKey = coolingKey;
    }

    @Nullable
    public static GasCoolant byCooled(@Nullable Gas gas) {
        for (GasCoolant coolant : VALUES) {
            if (coolant.cooled == gas) {
                return coolant;
            }
        }
        return null;
    }

    @Nullable
    public static GasCoolant byHeated(@Nullable Gas gas) {
        for (GasCoolant coolant : VALUES) {
            if (coolant.heated == gas) {
                return coolant;
            }
        }
        return null;
    }

    public Gas getCooled() {
        return cooled;
    }

    public Gas getHeated() {
        return heated;
    }

    /**
     * Translation key of the cooling mode of a fission reactor that uses this coolant.
     */
    public String getCoolingKey() {
        return coolingKey;
    }

    /**
     * @return heat that one mB carries out of the reactor and into the boiler
     */
    public double getThermalEnthalpy() {
        if (this == SODIUM) {
            return SynchronizedBoilerData.SODIUM_THERMAL_ENTHALPY;
        }
        double enthalpy = MekanismConfig.current().general == null ? DEFAULT_UNSTABLE_DIMENSIONAL_THERMAL_ENTHALPY :
                MekanismConfig.current().general.unstableDimensionalThermalEnthalpy.val();
        return HeatAPI.isFinite(enthalpy) && enthalpy >= 0.000_001D && enthalpy <= HeatAPI.MAX_HEAT ? enthalpy : DEFAULT_UNSTABLE_DIMENSIONAL_THERMAL_ENTHALPY;
    }
}
