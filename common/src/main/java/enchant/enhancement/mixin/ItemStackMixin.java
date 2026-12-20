package enchant.enhancement.mixin;

import enchant.enhancement.util.DurabilityCalculator;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.function.Consumer;

@Mixin(ItemStack.class)
public class ItemStackMixin {
    @ModifyVariable(
        method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V",
        at = @At("HEAD"),
        argsOnly = true
    )
    private int enchantEnhancement$deterministicDurabilityLoss(int amount, int index, ServerLevel level,
                                                               ServerPlayer player, Consumer<Item> onBreak) {
        ItemStack stack = (ItemStack) (Object) this;
        if (amount <= 0 || level == null || level.isClientSide || !stack.isDamageableItem()) {
            return amount;
        }
        if (player != null && player.hasInfiniteMaterials()) {
            return amount;
        }
        double toughness = player == null ? 0.0 : player.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        int unbreaking = 0;
        for (var entry : stack.getEnchantments().entrySet()) {
            if (entry.getKey().is(Enchantments.UNBREAKING)) {
                unbreaking = entry.getValue();
                break;
            }
        }
        return DurabilityCalculator.computeLoss(amount, toughness, unbreaking);
    }
}
