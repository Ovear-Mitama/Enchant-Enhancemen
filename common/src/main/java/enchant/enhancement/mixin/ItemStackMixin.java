package enchant.enhancement.mixin;

import enchant.enhancement.util.DurabilityCalculator;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.function.Consumer;

@Mixin(ItemStack.class)
public class ItemStackMixin {
    @ModifyVariable(
        method = "hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V",
        at = @At("HEAD"),
        argsOnly = true
    )
    private int enchantEnhancement$deterministicDurabilityLoss(int amount, int index, LivingEntity entity,
                                                               Consumer<LivingEntity> onBreak) {
        ItemStack stack = (ItemStack) (Object) this;
        if (amount <= 0 || !stack.isDamageableItem()) {
            return amount;
        }
        if (entity == null) {
            return DurabilityCalculator.computeLoss(amount, 0.0,
                EnchantmentHelper.getItemEnchantmentLevel(Enchantments.UNBREAKING, stack));
        }
        if (entity instanceof Player player) {
            Abilities abilities = player.getAbilities();
            if (abilities != null && abilities.instabuild) {
                return amount;
            }
        }
        double toughness = entity.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        return DurabilityCalculator.computeLoss(amount, toughness,
            EnchantmentHelper.getItemEnchantmentLevel(Enchantments.UNBREAKING, stack));
    }
}
