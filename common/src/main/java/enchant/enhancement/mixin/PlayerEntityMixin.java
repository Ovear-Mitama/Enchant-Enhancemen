package enchant.enhancement.mixin;

import enchant.enhancement.config.EnchantmentConfig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public class PlayerEntityMixin {

    @Inject(method = "getProjectile", at = @At("HEAD"), cancellable = true)
    private void enchantEnhancement$getProjectile(ItemStack weapon, CallbackInfoReturnable<ItemStack> cir) {
        // 检查是否启用无限附魔不需要箭的功能
        if (EnchantmentConfig.isInfinityWithoutArrow()) {
            // 检查武器是否为弓
            if (weapon.getItem() instanceof BowItem) {
                // 1.20.1 中 Enchantments.INFINITY_ARROWS 直接就是附魔对象
                if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.INFINITY_ARROWS, weapon) > 0) {
                    // 返回虚拟箭，允许射击且不消耗
                    cir.setReturnValue(new ItemStack(Items.ARROW, 1));
                    cir.cancel();
                }
            }
        }
    }
}
