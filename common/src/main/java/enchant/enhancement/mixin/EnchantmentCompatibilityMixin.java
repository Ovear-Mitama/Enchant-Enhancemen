package enchant.enhancement.mixin;

import enchant.enhancement.config.EnchantmentConfig;
import enchant.enhancement.util.EnchantmentRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Enchantment.class)
public class EnchantmentCompatibilityMixin {

    @Inject(method = "isCompatibleWith", at = @At("RETURN"), cancellable = true)
    private void enchantEnhancement$isCompatibleWith(Enchantment other, CallbackInfoReturnable<Boolean> cir) {
        Boolean override = getCompatibilityOverride((Enchantment) (Object) this, other);
        if (override != null) {
            cir.setReturnValue(override);
        }
    }

    @Inject(method = "canEnchant", at = @At("RETURN"), cancellable = true)
    private void enchantEnhancement$canEnchant(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        Boolean override = getCanEnchantOverride((Enchantment) (Object) this, stack);
        if (override != null) {
            cir.setReturnValue(override);
        }
    }

    /**
     * 返回 true 表示强制兼容；返回 null 表示保留原版判断结果。
     */
    private static Boolean getCompatibilityOverride(Enchantment selfEnchantment, Enchantment otherEnchantment) {
        // 获取两个附魔的ID
        ResourceLocation selfId = EnchantmentRegistry.getId(selfEnchantment);
        ResourceLocation otherId = EnchantmentRegistry.getId(otherEnchantment);

        if (selfId != null && otherId != null) {

            // 盔甲保护兼容
            if (EnchantmentConfig.isArmorProtectionCompatibility()) {
                // 检查是否都是保护类附魔
                boolean selfIsProtection = isProtectionEnchantment(selfId);
                boolean otherIsProtection = isProtectionEnchantment(otherId);
                if (selfIsProtection && otherIsProtection) {
                    // 允许保护类附魔共存
                    return true;
                }
            }

            // 武器附魔兼容
            if (EnchantmentConfig.isWeaponEnchantmentCompatibility()) {
                // 检查是否都是武器伤害类附魔（锋利、亡灵杀手、节肢杀手）
                boolean selfIsWeaponDamage = isWeaponDamageEnchantment(selfId);
                boolean otherIsWeaponDamage = isWeaponDamageEnchantment(otherId);
                if (selfIsWeaponDamage && otherIsWeaponDamage) {
                    // 允许武器伤害类附魔共存
                    return true;
                }
            }

            // 斧头附魔拓展
            if (EnchantmentConfig.isAxeEnchantmentExpansion()) {
                boolean selfIsAxeExpansion = isAxeExpansionEnchantment(selfId);
                boolean otherIsAxeExpansion = isAxeExpansionEnchantment(otherId);
                if ((selfIsAxeExpansion && otherIsAxeExpansion) ||
                    (selfIsAxeExpansion && isAllowedAxeEnchantment(otherId)) ||
                    (otherIsAxeExpansion && isAllowedAxeEnchantment(selfId))) {
                    return true;
                }
            }

            // 弓附魔抢夺
            if (EnchantmentConfig.isBowLootingEnchantment()) {
                boolean selfIsLooting = "minecraft:looting".equals(selfId.toString());
                boolean otherIsLooting = "minecraft:looting".equals(otherId.toString());

                if ((selfIsLooting && isBowEnchantment(otherId)) ||
                    (otherIsLooting && isBowEnchantment(selfId))) {
                    return true;
                }
            }

            // 允许经验修补和无限共存
            String selfIdStr = selfId.toString();
            String otherIdStr = otherId.toString();
            boolean selfIsMending = "minecraft:mending".equals(selfIdStr);
            boolean otherIsMending = "minecraft:mending".equals(otherIdStr);
            boolean selfIsInfinity = "minecraft:infinity".equals(selfIdStr);
            boolean otherIsInfinity = "minecraft:infinity".equals(otherIdStr);

            if ((selfIsMending && otherIsInfinity) || (otherIsMending && selfIsInfinity)) {
                return true;
            }

            // 三叉戟附魔拓展
            if (EnchantmentConfig.isTridentEnchantmentExpansion()) {
                // 允许三叉戟附魔锋利、亡灵杀手、节肢杀手、击退、火焰附加、抢夺、穿刺
                boolean selfIsTridentExpansion = isTridentExpansionEnchantment(selfId);
                boolean otherIsTridentExpansion = isTridentExpansionEnchantment(otherId);
                if (selfIsTridentExpansion && otherIsTridentExpansion) {
                    // 允许三叉戟拓展附魔共存
                    return true;
                }
            }

            // 特殊兼容组合（原版不允许但合理的组合）
            // 三叉戟相关附魔组合
            boolean isRiptide = "minecraft:riptide".equals(selfIdStr) || "minecraft:riptide".equals(otherIdStr);
            boolean isLoyalty = "minecraft:loyalty".equals(selfIdStr) || "minecraft:loyalty".equals(otherIdStr);
            boolean isChanneling = "minecraft:channeling".equals(selfIdStr) || "minecraft:channeling".equals(otherIdStr);

            // 允许激流与忠诚共存
            if (isRiptide && isLoyalty) {
                return true;
            }

            // 允许激流与唤雷共存
            if (isRiptide && isChanneling) {
                return true;
            }

            // 允许忠诚与唤雷共存
            if (isLoyalty && isChanneling) {
                return true;
            }

            // 允许穿透与多重射击共存（弩的附魔）
            boolean isPiercing = "minecraft:piercing".equals(selfIdStr) || "minecraft:piercing".equals(otherIdStr);
            boolean isMultishot = "minecraft:multishot".equals(selfIdStr) || "minecraft:multishot".equals(otherIdStr);

            if (isPiercing && isMultishot) {
                return true;
            }
        }

        // 如果没有特殊兼容规则，保留原版结果
        return null;
    }

    /**
     * 返回 true 表示允许附魔；返回 null 表示保留原版判断结果。
     */
    private static Boolean getCanEnchantOverride(Enchantment self, ItemStack stack) {
        ResourceLocation selfId = EnchantmentRegistry.getId(self);

        if (selfId != null) {
            // 斧头附魔拓展：允许斧头附魔火焰附加和抢夺
            if (EnchantmentConfig.isAxeEnchantmentExpansion()) {
                if (stack.getItem() instanceof AxeItem) {
                    if (selfId.toString().equals("minecraft:fire_aspect") ||
                        selfId.toString().equals("minecraft:looting")) {
                        return true;
                    }
                }
            }

            // 弓附魔抢夺：允许弓附魔抢夺
            if (EnchantmentConfig.isBowLootingEnchantment()) {
                if (stack.getItem() instanceof BowItem ||
                    stack.getItem() instanceof CrossbowItem) {
                    if (selfId.toString().equals("minecraft:looting")) {
                        return true;
                    }
                }
            }

            // 三叉戟附魔拓展：允许三叉戟附魔锋利、亡灵杀手、节肢杀手、击退、火焰附加、抢夺、快速装填
            if (EnchantmentConfig.isTridentEnchantmentExpansion()) {
                if (stack.getItem() instanceof TridentItem) {
                    if (isTridentExpansionEnchantment(selfId)) {
                        return true;
                    }
                }
            }
        }

        return null;
    }

    // 辅助方法
    private static boolean isProtectionEnchantment(ResourceLocation id) {
        String idStr = id.toString();
        return idStr.equals("minecraft:protection") ||
               idStr.equals("minecraft:fire_protection") ||
               idStr.equals("minecraft:blast_protection") ||
               idStr.equals("minecraft:projectile_protection");
    }

    private static boolean isWeaponDamageEnchantment(ResourceLocation id) {
        String idStr = id.toString();
        return idStr.equals("minecraft:sharpness") ||
               idStr.equals("minecraft:smite") ||
               idStr.equals("minecraft:bane_of_arthropods");
    }

    private static boolean isAxeExpansionEnchantment(ResourceLocation id) {
        String idStr = id.toString();
        return idStr.equals("minecraft:fire_aspect") ||
               idStr.equals("minecraft:looting");
    }

    private static boolean isAllowedAxeEnchantment(ResourceLocation id) {
        // 允许斧头附魔的列表
        String idStr = id.toString();
        return idStr.equals("minecraft:efficiency") ||
               idStr.equals("minecraft:unbreaking") ||
               idStr.equals("minecraft:sharpness") ||
               idStr.equals("minecraft:smite") ||
               idStr.equals("minecraft:bane_of_arthropods") ||
               idStr.equals("minecraft:sweeping");
    }

    private static boolean isBowEnchantment(ResourceLocation id) {
        String idStr = id.toString();
        return idStr.equals("minecraft:power") ||
               idStr.equals("minecraft:punch") ||
               idStr.equals("minecraft:flame") ||
               idStr.equals("minecraft:infinity") ||
               idStr.equals("minecraft:multishot") ||
               idStr.equals("minecraft:quick_charge") ||
               idStr.equals("minecraft:piercing");
    }

    private static boolean isTridentExpansionEnchantment(ResourceLocation id) {
        String idStr = id.toString();
        return idStr.equals("minecraft:sharpness") ||
               idStr.equals("minecraft:smite") ||
               idStr.equals("minecraft:bane_of_arthropods") ||
               idStr.equals("minecraft:knockback") ||
               idStr.equals("minecraft:fire_aspect") ||
               idStr.equals("minecraft:looting") ||
               idStr.equals("minecraft:impaling");
    }
}
