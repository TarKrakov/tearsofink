package com.tarkrakov.tearsofink.client.armor;

/** Local-space fit for NPC-derived hunter arm ornaments only, in model pixels.
 * Hunter and wide player arms have a 4x4 cross section, centered at local X +/-1;
 * slim player arms are 3x4, centered at +/-0.5. The part's own animated pivot
 * already accounts for the different shoulder positions. Do not shift it again.
 */
public record HunterArmFit(float offsetX, float scaleX, float scaleZ) {
    private static final float SNUG = 0.90f;

    public static HunterArmFit forArm(boolean right, boolean slim) {
        float center = right ? -1f : 1f;
        float widthRatio = slim ? 0.75f : 1f;
        float scale = SNUG * widthRatio;
        return new HunterArmFit(center * (widthRatio == 1f ? 1f : 0.5f) - center * scale,
                scale, SNUG);
    }
}
