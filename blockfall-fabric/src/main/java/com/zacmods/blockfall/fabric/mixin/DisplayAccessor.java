package com.zacmods.blockfall.fabric.mixin;

import com.mojang.math.Transformation;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Reaches Display's private setters (private in 26.3). */
@Mixin(Display.class)
public interface DisplayAccessor {
	@Invoker("setPosRotInterpolationDuration")
	void blockfall$setPosRotInterpolationDuration(int ticks);

	@Invoker("setTransformation")
	void blockfall$setTransformation(Transformation transformation);

	@Invoker("setBillboardConstraints")
	void blockfall$setBillboardConstraints(Display.BillboardConstraints constraints);

	@Invoker("setViewRange")
	void blockfall$setViewRange(float range);

	@Invoker("setBrightnessOverride")
	void blockfall$setBrightnessOverride(Brightness brightness);
}
