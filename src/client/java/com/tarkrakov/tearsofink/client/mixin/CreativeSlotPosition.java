package com.tarkrakov.tearsofink.client.mixin;

import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Creative's wrapped inventory slots have independent screen coordinates. */
@Mixin(Slot.class)
public interface CreativeSlotPosition {
    @Mutable @Accessor("x") void tearsofink$setX(int x);
    @Mutable @Accessor("y") void tearsofink$setY(int y);
}
