package com.tarkrakov.tearsofink.entity.berengar;

import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public interface BerengarEncounter {
    List<ServerPlayer> opponents();
    boolean allows(Vec3 destination);
    Vec3 entranceLanding();
    default boolean elevatedEntrance() { return false; }
}
