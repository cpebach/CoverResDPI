package local.coverdpi;

import android.graphics.Point;
import android.os.Process;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/** カバー画面(ディスプレイ1)のDPIだけを扱う。`wm density -d 1` と同じ内部APIを呼ぶ。 */
final class CoverDisplay {
    private static final int DISPLAY_ID = 1;
    private static final int USER_ID = Process.myUid() / 100000;

    private CoverDisplay() {}

    static int standardDpi() throws Exception {
        return (int) call("getInitialDisplayDensity", new Class<?>[] {int.class}, DISPLAY_ID);
    }

    static int currentDpi() throws Exception {
        return (int) call("getBaseDisplayDensity", new Class<?>[] {int.class}, DISPLAY_ID);
    }

    /** 標準値を渡すと上書きを解除する。 */
    static void setDpi(int dpi) throws Exception {
        requireCover();
        if (dpi == standardDpi()) {
            call("clearForcedDisplayDensityForUser",
                    new Class<?>[] {int.class, int.class}, DISPLAY_ID, USER_ID);
        } else {
            call("setForcedDisplayDensityForUser",
                    new Class<?>[] {int.class, int.class, int.class}, DISPLAY_ID, dpi, USER_ID);
        }
    }

    /** ID 1 が Flip5 のカバー画面でなければ何も変更しない。 */
    private static void requireCover() throws Exception {
        Point p = new Point();
        call("getInitialDisplaySize", new Class<?>[] {int.class, Point.class}, DISPLAY_ID, p);
        if (Math.max(p.x, p.y) != 748 || Math.min(p.x, p.y) != 720) {
            throw new IllegalStateException("カバー画面が見つかりません (" + p.x + "x" + p.y + ")");
        }
    }

    private static Object call(String name, Class<?>[] types, Object... args) throws Exception {
        Object wm = Class.forName("android.view.WindowManagerGlobal")
                .getMethod("getWindowManagerService").invoke(null);
        Method m = Class.forName("android.view.IWindowManager").getMethod(name, types);
        try {
            return m.invoke(wm, args);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof Exception) throw (Exception) e.getCause();
            throw e;
        }
    }
}
