package pl.farmbuilder.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import pl.farmbuilder.net.Payloads;

public class FarmBuilderClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath("farmbuilder", "main"));
        KeyMapping open = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.farmbuilder.open", InputConstants.Type.KEYBOARD, InputConstants.KEY_K, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (open.consumeClick()) {
                if (client.player == null) continue;
                FarmScreen.nearby.clear();
                if (ClientPlayNetworking.canSend(Payloads.AskNearby.TYPE)) {
                    ClientPlayNetworking.send(new Payloads.AskNearby(0));
                }
                client.gui.setScreen(new FarmScreen());
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(Payloads.SiteInfo.TYPE,
            (payload, context) -> context.client().execute(() -> FarmScreen.receiveSite(payload)));

        ClientPlayNetworking.registerGlobalReceiver(Payloads.Nearby.TYPE,
            (payload, context) -> context.client().execute(() -> FarmScreen.receiveNearby(payload.data())));
    }
}
