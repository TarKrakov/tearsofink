package com.tarkrakov.tearsofink.pantheon;

import com.tarkrakov.tearsofink.TearsOfInk;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Stable reward IDs are shared by player saves, the Diary and the client. */
public record PrestigeReward(String id, ResourceLocation trial) {
    public static final PrestigeReward ORION = boss("orion");
    public static final PrestigeReward BERENGAR = boss("berengar");
    public static final PrestigeReward AZATOTH = boss("azatoth");
    public static final List<PrestigeReward> ALL = List.of(ORION, BERENGAR, AZATOTH);

    private static PrestigeReward boss(String id) {
        return new PrestigeReward(id, TearsOfInk.id(id + "_trial"));
    }

    public String trophyId() { return id + "_ascension_trophy"; }
    public String page() { return "collection_" + trophyId(); }
    public String titleKey() { return "prestige.tears-of-ink." + id + ".title"; }
    public String effectKey() { return "prestige.tears-of-ink." + id + ".effect"; }

    public static PrestigeReward find(String id) {
        for (var reward : ALL) {
            if (reward.id.equals(id)) return reward;
        }
        return null;
    }
}
