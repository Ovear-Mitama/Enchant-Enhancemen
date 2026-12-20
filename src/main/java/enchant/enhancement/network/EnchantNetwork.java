package enchant.enhancement.network;

import enchant.enhancement.EnchantEnhancement;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public class EnchantNetwork {
    public static final ResourceLocation CONFIG_SYNC_ID = ResourceLocation.fromNamespaceAndPath(EnchantEnhancement.MOD_ID, "config_sync");
    public static final CustomPacketPayload.Type<ConfigSyncPayload> CONFIG_SYNC_PACKET = new CustomPacketPayload.Type<>(CONFIG_SYNC_ID);
    public static final StreamCodec<FriendlyByteBuf, ConfigSyncPayload> CONFIG_SYNC_CODEC = StreamCodec.composite(
        ConfigSyncPacket.CODEC,
        ConfigSyncPayload::packet,
        ConfigSyncPayload::new
    );

    public static void registerPayloads() {
        PayloadTypeRegistry.playS2C().register(CONFIG_SYNC_PACKET, CONFIG_SYNC_CODEC);
    }

    public record ConfigSyncPayload(ConfigSyncPacket packet) implements CustomPacketPayload {
        @Override
        public Type<? extends CustomPacketPayload> type() {
            return CONFIG_SYNC_PACKET;
        }
    }
}
