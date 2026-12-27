package local.coverres;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Point;
import android.os.SystemClock;
import android.util.Log;

/** 解像度の適用と、確認されなかったときの復元。状態は保存するので画面の再生成や強制終了に耐える。 */
final class Switcher {
    static final long TIMEOUT_MS = 10_000;
    private static final String TAG = "CoverRes";
    private static final String PREVIOUS_W = "previousW";
    private static final String PREVIOUS_H = "previousH";
    private static final String DEADLINE = "deadline";

    private Switcher() {}

    static synchronized void apply(Context c, Point size) throws Exception {
        // 確認待ちの間に別の値を選んでも、戻り先は最後に確定した値のまま。
        Point previous = isPending(c) ? previous(c) : CoverDisplay.currentSize();
        if (size.equals(previous) || size.equals(CoverDisplay.standardSize())) {
            CoverDisplay.setSize(size);
            confirm(c);
            return;
        }
        long deadline = SystemClock.elapsedRealtime() + TIMEOUT_MS;
        // 適用直後に落ちても戻せるよう、先に保存とタイマー設定を済ませる。
        prefs(c).edit().putInt(PREVIOUS_W, previous.x).putInt(PREVIOUS_H, previous.y)
                .putLong(DEADLINE, deadline).commit();
        alarms(c).setExactAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP, deadline, alarmIntent(c));
        CoverDisplay.setSize(size);
        Log.i(TAG, "applied " + size + ", previous " + previous);
    }

    static synchronized void confirm(Context c) {
        alarms(c).cancel(alarmIntent(c));
        prefs(c).edit().clear().commit();
        Log.i(TAG, "confirmed");
    }

    static synchronized void revert(Context c) throws Exception {
        if (!isPending(c)) return;
        Point previous = previous(c);
        CoverDisplay.setSize(previous);
        alarms(c).cancel(alarmIntent(c));
        prefs(c).edit().clear().commit();
        Log.i(TAG, "reverted to " + previous);
    }

    static synchronized void revertIfExpired(Context c) throws Exception {
        if (isPending(c) && remainingMs(c) <= 0) revert(c);
    }

    static boolean isPending(Context c) {
        return prefs(c).contains(DEADLINE);
    }

    static long remainingMs(Context c) {
        long left = prefs(c).getLong(DEADLINE, 0) - SystemClock.elapsedRealtime();
        return left > TIMEOUT_MS ? 0 : left; // 再起動で時計が巻き戻ったら期限切れ扱い
    }

    private static Point previous(Context c) {
        return new Point(prefs(c).getInt(PREVIOUS_W, 0), prefs(c).getInt(PREVIOUS_H, 0));
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("pending", Context.MODE_PRIVATE);
    }

    private static AlarmManager alarms(Context c) {
        return c.getSystemService(AlarmManager.class);
    }

    private static PendingIntent alarmIntent(Context c) {
        return PendingIntent.getBroadcast(c.getApplicationContext(), 0,
                new Intent(c.getApplicationContext(), RevertReceiver.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }
}
