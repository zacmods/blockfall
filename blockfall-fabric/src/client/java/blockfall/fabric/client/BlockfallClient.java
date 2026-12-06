package blockfall.fabric.client;

import net.fabricmc.api.ClientModInitializer;

/**
 * Runs on the client only. Empty in stage 1; the Remote's keybinds and packets arrive here in
 * stage 4.
 */
public class BlockfallClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
	}
}
