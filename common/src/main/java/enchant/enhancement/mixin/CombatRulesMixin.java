package enchant.enhancement.mixin;

import enchant.enhancement.config.EnchantmentConfig;
import net.minecraft.world.damagesource.CombatRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 自定义保护类附魔（保护/火焰保护/爆炸保护/弹射物保护/摔落缓冲）的减伤机制。
 *
 * 原版实现是 CombatRules#getDamageAfterMagicAbsorb：
 * 把所有保护点数 clamp 到 20，再按 每点 4%（1/25）换算成减伤，
 * 也就是最多 80% 减伤，超过 20 点的部分完全没有收益，
 * 因此单纯调高保护类附魔等级上限是无效的。
 *
 * 这里改为：依旧保持「每点保护值 = 4% 减伤」的手感，但不再固定卡在 20 点，
 * 改为使用 config.json 中 general.maxProtectionReduction（百分比，默认 90）作为上限。
 */
@Mixin(CombatRules.class)
public class CombatRulesMixin {

    @Inject(method = "getDamageAfterMagicAbsorb", at = @At("HEAD"), cancellable = true)
    private static void enchantEnhancement$customProtection(float damage, float enchantModifiers, CallbackInfoReturnable<Float> cir) {
        // 原版换算比例：25 点保护值 = 100% 减伤
        float reduction = enchantModifiers / 25.0F;
        float maxReduction = EnchantmentConfig.getMaxProtectionReductionRatio();

        if (reduction > maxReduction) {
            reduction = maxReduction;
        } else if (reduction < 0.0F) {
            reduction = 0.0F;
        }

        cir.setReturnValue(damage * (1.0F - reduction));
    }
}
