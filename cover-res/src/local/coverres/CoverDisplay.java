package local.coverres;

import android.graphics.Point;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/** カバー画面(ディスプレイ1)の解像度だけを扱う。`wm size -d 1` と同じ内部APIを呼ぶ。 */
final class CoverDisplay {
    private static final int DISPLAY_ID = 1;

    private CoverDisplay() {}

    static Point standardSize() throws Exception {
        return size("getInitialDisplaySize");
    }

    static Point currentSize() throws Exception {
        return size("getBaseDisplaySize");
    }

    /** 標準値を渡すと上書きを解除する。 */
    static void setSize(Point s) throws Exception {
        Point standard = standardSize();
        // ID 1 が Flip5 のカバー画面でなければ何も変更しない。
        if (!standard.equals(748, 720)) {
            throw new IllegalStateException("カバー画面が見つかりません (" + standard + ")");
        }
        if (s.equals(standard)) {
            call("clearForcedDisplaySize", new Class<?>[] {int.class}, DISPLAY_ID);
        } else {
            call("setForcedDisplaySize",
                    new Class<?>[] {int.class, int.class, int.class}, DISPLAY_ID, s.x, s.y);
        }
    }

    private static Point size(String method) throws Exception {
        Point p = new Point();
        call(method, new Class<?>[] {int.class, Point.class}, DISPLAY_ID, p);
        return p;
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
