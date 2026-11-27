package enchant.enhancement.util;

import enchant.enhancement.config.EnchantmentConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.enchantment.Enchantment;

public class EnchantmentMaxLevelHelper {
    public static int getCustomMaxLevel(Enchantment self, int original) {
        try {
            if (!EnchantmentConfig.isMergeHighEnchantments()) {
                return original;
            }
            ResourceLocation id = EnchantmentRegistry.getId(self);
            if (id != null) {
                Integer customMaxLevel = EnchantmentConfig.getMaxLevel(id);
                if (customMaxLevel != null) {
                    return customMaxLevel;
                }
            }
        } catch (Throwable t) {
            // 配置尚未加载等异常情况下保持原版行为
        }
        return original;
    }
}
