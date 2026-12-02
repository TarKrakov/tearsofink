package com.tarkrakov.tearsofink.client.armor;

/** Rigid local-space placement of the original hunter arm ornaments, in model pixels.
 * The source and Steve arm are both 4x4, with local X centers -1 (right) / +1 (left).
 * Alex's 3x4 arm centers are -0.5 / +0.5. Align these centers by translation only:
 * scaling the armor buries its thin plates in the player's 0.25-pixel sleeve layer.
 * The animated ModelPart already places the shoulder; no extra world-space offset.
 */
public record HunterArmFit(float offsetX) {
    public static HunterArmFit forArm(boolean right, boolean slim) {
        return new HunterArmFit(slim ? (right ? 0.5f : -0.5f) : 0f);
    }
}
