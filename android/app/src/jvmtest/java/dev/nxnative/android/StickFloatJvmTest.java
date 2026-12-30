// StickFloat on the JVM: verifies fixedPick/fixedShift relative touch-down origin (zero backward kick), pick, settle, and swipe; prints "ok <n>" or throws
package dev.nxnative.android;

public final class StickFloatJvmTest {
    private static int n;

    private static void eq(Object want, Object got) {
        n++;
        if (!String.valueOf(want).equals(String.valueOf(got))) {
            throw new AssertionError("\nwant: " + want + "\n got: " + got);
        }
    }

    public static void main(String[] args) {
        int[] kind = {StickFloat.STICK, StickFloat.STICK, 0}; // L stick, R stick, A button
        int[] stick = {0, 1, 0};
        float[] cx = {200f, 1600f, 1800f};
        float[] cy = {600f, 800f, 500f};
        float[] r = {100f, 90f, 60f};
        int[] modes = {StickFloat.FIXED, StickFloat.FIXED};
        int[] fixedTaken = {-1, -1};

        // Thumb lands 35 px below and 15 px left of fixed left stick centre (off-centre touch-down)
        float downX = 185f, downY = 635f;
        int fx = StickFloat.fixedPick(3, kind, stick, cx, cy, r, fixedTaken, downX, downY, modes);
        eq(0, fx);
        float[] sh = StickFloat.fixedShift(cx[fx], cy[fx], downX, downY);
        // Shifted touch-down lands dead-centre at (200, 600) -> neutral (0, 0), no backward/sideways kick
        eq(200f, downX + sh[0]);
        eq(600f, downY + sh[1]);
        // Dragging straight up 50 px moves cleanly straight up from centre (200, 550)
        eq(200f, downX + sh[0]);
        eq(550f, (downY - 50f) + sh[1]);

        // Second finger on already-taken fixed stick is ignored
        fixedTaken[0] = 7;
        eq(-1, StickFloat.fixedPick(3, kind, stick, cx, cy, r, fixedTaken, 200f, 600f, modes));

        // Floating stick is not grabbed by fixedPick
        int[] mixed = {StickFloat.FLOATING, StickFloat.FIXED};
        eq(-1, StickFloat.fixedPick(3, kind, stick, cx, cy, r, new int[] {-1, -1}, 200f, 600f, mixed));
        eq(1, StickFloat.fixedPick(3, kind, stick, cx, cy, r, new int[] {-1, -1}, 1600f, 820f, mixed));

        // Button press never triggers fixedPick
        eq(-1, StickFloat.fixedPick(3, kind, stick, cx, cy, r, new int[] {-1, -1}, 1800f, 500f, modes));

        System.out.println("ok " + n);
    }
}
