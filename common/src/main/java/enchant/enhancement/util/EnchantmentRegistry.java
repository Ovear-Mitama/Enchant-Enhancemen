package enchant.enhancement.util;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 附魔 ID 查询工具。
 *
 * 直接通过注册表查找附魔 ID，不依赖语言文件/翻译键，
 * 因此在专用服务端（无客户端语言包）上同样可靠。
 */
public class EnchantmentRegistry {

    // 客户端渲染线程与服务端线程都会访问，需线程安全
    private static final Map<Enchantment, ResourceLocation> ID_CACHE = new ConcurrentHashMap<>();

    public static ResourceLocation getId(Enchantment enchantment) {
        if (enchantment == null) {
            return null;
        }
        ResourceLocation cached = ID_CACHE.get(enchantment);
        if (cached != null) {
            return cached;
        }
        ResourceLocation id = BuiltInRegistries.ENCHANTMENT.getKey(enchantment);
        if (id != null) {
            ID_CACHE.put(enchantment, id);
        }
        return id;
    }
}
