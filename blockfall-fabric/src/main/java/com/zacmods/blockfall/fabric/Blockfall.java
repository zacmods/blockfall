package com.zacmods.blockfall.fabric;

import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Shared by both loaders: the mod id, its logger and {@link #id}. The entrypoints are
 * {@code BlockfallFabric} (Fabric) and {@code BlockfallNeoForge} (NeoForge).
 */
public final class Blockfall {
	public static final String MOD_ID = "blockfall";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private Blockfall() {
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
