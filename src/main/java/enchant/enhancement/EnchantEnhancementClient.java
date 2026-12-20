package enchant.enhancement;

import enchant.enhancement.config.EnchantmentConfig;
import enchant.enhancement.network.EnchantNetwork;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class EnchantEnhancementClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(EnchantNetwork.CONFIG_SYNC_PACKET, (payload, context) -> {
            context.client().execute(() -> payload.packet().handle());
        });
        EnchantmentConfig.load();
    }
}
