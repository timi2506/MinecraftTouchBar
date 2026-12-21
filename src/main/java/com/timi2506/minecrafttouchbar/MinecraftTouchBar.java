package com.timi2506.minecrafttouchbar;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MinecraftTouchBar implements ModInitializer {
	public static final String MOD_ID = "minecrafttouchbar";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Initializing MinecraftTouchBar common");
	}
}
