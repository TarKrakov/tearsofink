package com.tarkrakov.tearsofink.item.fixture;

import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerPlayer.class)
public interface TestPlayerAccessor {
    @Accessor("spawnInvulnerableTime")
    void tearsofink$setSpawnProtection(int ticks);
}
