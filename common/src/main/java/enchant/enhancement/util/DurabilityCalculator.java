package enchant.enhancement.util;

import enchant.enhancement.config.EnchantmentConfig;

public final class DurabilityCalculator {
    private DurabilityCalculator() {
    }

    public static int computeLoss(int rawAmount, double armorToughness, int unbreakingLevel) {
        if (rawAmount <= 0) {
            return 0;
        }
        double divisor = EnchantmentConfig.getDurabilityBaseDivisor()
            + EnchantmentConfig.getDurabilityToughnessFactor() * Math.max(0.0, armorToughness);
        if (divisor < 0.01) {
            divisor = 0.01;
        }
        int base = (int) Math.max(1.0, Math.floor(rawAmount / divisor));
        int level = Math.max(0, unbreakingLevel);
        return base / (1 + level);
    }
}
