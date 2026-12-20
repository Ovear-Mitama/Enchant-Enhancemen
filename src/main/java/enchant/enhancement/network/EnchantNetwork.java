package enchant.enhancement.network;

import enchant.enhancement.EnchantEnhancement;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public class EnchantNetwork {
    public static final ResourceLocation CONFIG_SYNC_ID = new ResourceLocation(EnchantEnhancement.MOD_ID, "config_sync");

    public static void registerServerPackets() {
        // 服务器不需要注册客户端发送的包
    }

    public static void registerClientPackets() {
        ClientPlayNetworking.registerGlobalReceiver(CONFIG_SYNC_ID, (client, handler, buf, responseSender) -> {
            ConfigSyncPacket packet = ConfigSyncPacket.read(buf);
            // 在客户端线程中应用配置
            client.execute(packet::handle);
        });
    }

    public static void sendToPlayer(ServerPlayer player, ConfigSyncPacket packet) {
        if (!ServerPlayNetworking.canSend(player, CONFIG_SYNC_ID)) {
            return;
        }
        FriendlyByteBuf buf = PacketByteBufs.create();
        packet.write(buf);
        ServerPlayNetworking.send(player, CONFIG_SYNC_ID, buf);
    }
}
