package dev.localcapes;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;

/** Only registers the /scape command. No ticks, no render events, no network. */
public final class LocalCapesClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> ScapeCommand.register(dispatcher));
    }
}
