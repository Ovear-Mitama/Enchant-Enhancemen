package enchant.enhancement;

import enchant.enhancement.client.KeyBindings;
import enchant.enhancement.config.EnchantmentConfig;
import enchant.enhancement.event.ServerPlayerJoinListener;
import enchant.enhancement.network.EnchantNetwork;
import enchant.enhancement.platform.EnchantEnhancementPlatform;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(EnchantEnhancement.MOD_ID)
public class EnchantEnhancement {
    public static final String MOD_ID = "enchant_enhancement";

    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public EnchantEnhancement() {
        // 注入平台实现（配置目录等）
        EnchantEnhancementPlatform.setInstance(new EnchantEnhancementPlatformImpl());

        // 配置界面工厂必须在 Mod 构造阶段注册，Mod 列表的“配置”按钮才会启用
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> EnchantEnhancementClient::registerConfigScreen);

        // 注册网络通道
        EnchantNetwork.init();

        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        // 注册按键映射（MOD 总线）
        modEventBus.addListener(KeyBindings::registerKeyMappings);

        // 服务端事件（FORGE 总线）
        MinecraftForge.EVENT_BUS.register(ServerPlayerJoinListener.class);
        MinecraftForge.EVENT_BUS.addListener(EnchantEnhancement::onServerStarting);
        MinecraftForge.EVENT_BUS.addListener(EnchantEnhancement::onServerTick);
    }

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        // 服务端启动时初始化（专用服务器和LAN集成服务器统一处理）
        EnchantmentConfig.setIsServer(true);
        EnchantmentConfig.load();
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            // 每tick处理玩家的延迟配置同步队列
            ServerPlayerJoinListener.tickPendingSync();
        }
    }
}
