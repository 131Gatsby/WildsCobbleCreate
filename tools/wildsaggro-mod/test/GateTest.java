import dev.wilds.aggro.Gate;

/** Run with the same classpath as build.sh: compile src and this file, then run GateTest. */
public class GateTest {
    static int failures;

    static void check(String what, boolean actual, boolean expected) {
        if (actual != expected) {
            failures++;
            System.out.println("FAIL " + what + ": got " + actual);
        }
    }

    public static void main(String[] args) {
        // average 10, margin 5: needs level 16 or more (strictly more than 15)
        check("exactly margin", Gate.allows(15, new int[]{10}, 5, 0), false);
        check("one over margin", Gate.allows(16, new int[]{10}, 5, 0), true);
        check("below", Gate.allows(5, new int[]{10}, 5, 0), false);
        // average of 10, 20, 30 is 20: threshold 25
        check("avg not max (26)", Gate.allows(26, new int[]{10, 20, 30}, 5, 0), true);
        check("avg not max (25)", Gate.allows(25, new int[]{10, 20, 30}, 5, 0), false);
        // fractional average 15.5 -> must exceed 20.5
        check("fraction 20", Gate.allows(20, new int[]{10, 21}, 5, 0), false);
        check("fraction 21", Gate.allows(21, new int[]{10, 21}, 5, 0), true);
        check("empty party strong", Gate.allows(100, new int[0], 5, 0), true);
        check("empty party at margin", Gate.allows(5, new int[0], 5, 0), false);
        check("empty party floor", Gate.allows(14, new int[0], 5, 15), false);
        check("empty party floor ok", Gate.allows(15, new int[0], 5, 15), true);
        check("floor beats margin", Gate.allows(14, new int[]{1}, 5, 15), false);
        check("floor ok", Gate.allows(15, new int[]{1}, 5, 15), true);
        check("avg 20 wild 30", Gate.allows(30, new int[]{20}, 5, 15), true);
        check("avg 20 wild 25", Gate.allows(25, new int[]{20}, 5, 15), false);
        check("margin 0", Gate.allows(11, new int[]{10}, 0, 0), true);
        check("margin 0 equal", Gate.allows(10, new int[]{10}, 0, 0), false);
        check("big margin", Gate.allows(100, new int[]{1}, 99, 0), false);
        if (failures > 0) {
            System.exit(1);
        }
        System.out.println("GateTest ok");
    }
}
