package enchant.enhancement.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantmentHelper.class)
public class EnchantmentHelperMixin {
    @Inject(method = "processDurabilityChange", at = @At("HEAD"), cancellable = true)
    private static void enchantEnhancement$disableRandomDurability(ServerLevel level, ItemStack stack, int amount,
                                                                   CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(amount);
    }
}
