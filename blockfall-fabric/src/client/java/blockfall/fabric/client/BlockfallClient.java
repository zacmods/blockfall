package blockfall.fabric.client;

import net.fabricmc.api.ClientModInitializer;

/** Runs on the client only. */
public class BlockfallClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		RemoteKeys.initialize();
	}
}
