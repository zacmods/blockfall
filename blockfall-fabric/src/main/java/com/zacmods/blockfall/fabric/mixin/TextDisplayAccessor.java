package com.zacmods.blockfall.fabric.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Reaches TextDisplay's private setters (private in 26.3). */
@Mixin(Display.TextDisplay.class)
public interface TextDisplayAccessor {
	@Invoker("setText")
	void blockfall$setText(Component text);

	@Invoker("setLineWidth")
	void blockfall$setLineWidth(int width);

	@Invoker("setBackgroundColor")
	void blockfall$setBackgroundColor(int argb);
}
