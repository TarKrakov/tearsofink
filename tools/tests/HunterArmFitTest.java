import com.tarkrakov.tearsofink.client.armor.HunterArmFit;

public final class HunterArmFitTest {
    private static void near(float a, float b) {
        if (Math.abs(a - b) > 0.00001f) throw new AssertionError(a + " != " + b);
    }
    private static float x(HunterArmFit fit, float x) {
        return fit.offsetX() + fit.scaleX() * x;
    }
    public static void main(String[] args) {
        for (boolean slim : new boolean[]{false, true}) {
            float center = slim ? 0.5f : 1f;
            float half = slim ? 1.5f : 2f;
            var right = HunterArmFit.forArm(true, slim);
            var left = HunterArmFit.forArm(false, slim);
            near(x(right, -1), -center);
            near(x(left, 1), center);
            // Original armor outer faces at +/-3 from the arm center retain
            // clearance beyond the skin, but protrude less on both arm types.
            near(x(left, 4), center + half * 1.35f);
            near(x(right, -4), -center - half * 1.35f);
            if (x(left, 4) <= center + half + 0.25f) throw new AssertionError("outer plate buried");
            for (float v = -5; v <= 5; v += 0.25f) near(x(right, -v), -x(left, v));
            near(right.scaleZ() * 3, 2.7f);
            near(left.scaleZ(), right.scaleZ());
        }
        System.out.println("Hunter arms: wide/slim center, mirrored fit, skin clearance OK");
    }
}
