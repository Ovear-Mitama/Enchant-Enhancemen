package enchant.enhancement.network;

import enchant.enhancement.EnchantEnhancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class EnchantNetwork {
    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(EnchantEnhancement.MOD_ID, "config_sync"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    // 由 EnchantEnhancement 构造器调用
    public static void init() {
        CHANNEL.messageBuilder(ConfigSyncPacket.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ConfigSyncPacket::write)
                .decoder(ConfigSyncPacket::read)
                .consumerMainThread((packet, contextSupplier) -> packet.handle())
                .add();
    }

    public static void sendToPlayer(ServerPlayer player, ConfigSyncPacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }
}
