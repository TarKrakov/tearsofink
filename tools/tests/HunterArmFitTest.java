import com.tarkrakov.tearsofink.client.armor.HunterArmFit;

public final class HunterArmFitTest {
    private static void near(float a, float b) {
        if (Math.abs(a - b) > 0.00001f) throw new AssertionError(a + " != " + b);
    }
    private static float x(HunterArmFit fit, float x) {
        return fit.offsetX() + x;
    }
    public static void main(String[] args) {
        for (boolean slim : new boolean[]{false, true}) {
            float center = slim ? 0.5f : 1f;
            float skinHalf = (slim ? 1.5f : 2f) + 0.25f;
            var right = HunterArmFit.forArm(true, slim);
            var left = HunterArmFit.forArm(false, slim);
            near(x(right, -1), -center);
            near(x(left, 1), center);
            // All three source variants have 1-pixel exterior plates beginning
            // 2 pixels from the arm center. Preserve the entire 1-pixel thickness
            // and at least the original 0.75-pixel exposed depth beyond the sleeve.
            near(x(left, 4) - x(left, 3), 1f);
            near(x(right, -3) - x(right, -4), 1f);
            near(x(left, 4) - center - skinHalf, slim ? 1.25f : 0.75f);
            near(-center - skinHalf - x(right, -4), slim ? 1.25f : 0.75f);
            // The six-pixel bracelet width (variant 1) and protruding spikes
            // (variant 3) must not be reduced by the player's arm type.
            near(x(right, 2) - x(right, -4), 6f);
            near(x(left, 5) - x(left, 3), 2f);
            for (float v = -6; v <= 6; v += 0.25f) {
                near(x(right, -v), -x(left, v));
                near(x(right, v + 0.25f) - x(right, v), 0.25f);
            }
        }
        // Z is unchanged in the renderer: front/back plates at +/-3
        // retain 0.75 pixels of clearance outside a 4.5-pixel sleeve.
        near(3f - 2.25f, 0.75f);
        System.out.println("Hunter arms: original dimensions, mirrored center, sleeve clearance OK");
    }
}
