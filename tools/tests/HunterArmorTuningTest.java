import com.tarkrakov.tearsofink.item.HunterArmorTuning;
public final class HunterArmorTuningTest {
    private static void near(float a, float b) {
        if (Math.abs(a-b) > 0.0001f) throw new AssertionError(a+" != "+b);
    }
    public static void main(String[] args) {
        near(HunterArmorTuning.inkCost(10, true), 8);
        near(HunterArmorTuning.inkCost(18, true), 14.4f);
        near(HunterArmorTuning.inkCost(10, false), 10);
        near(HunterArmorTuning.inkCost(0, true), 0);
        near(HunterArmorTuning.inkCost(10 * 0.8f, true), 6.4f);
        near(HunterArmorTuning.BLOOD_HEAL * 1200 / HunterArmorTuning.BLOOD_INTERVAL, 12);
        near(HunterArmorTuning.INK_PER_HIT, 1);
        System.out.println("Hunter set tuning: discount, healing and Ink gain OK");
    }
}
