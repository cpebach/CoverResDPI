package local.coverres;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Point;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    /** 標準 748x720 と同じ縦横比。比率が違うと黒帯が出る。上限は標準の2倍。 */
    private static final Point[] PRESETS = {
        new Point(935, 900), new Point(1122, 1080), new Point(1309, 1260), new Point(1496, 1440),
    };

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::refresh;
    private TextView status;
    private LinearLayout presets;
    private LinearLayout confirm;
    private Button keep;
    private String error;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = column();
        int pad = dp(12);
        root.setPadding(pad, pad, pad, pad);

        status = new TextView(this);
        status.setTextSize(18);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, 0, 0, dp(8));
        root.addView(status);

        confirm = column();
        keep = button("", v -> run(() -> Switcher.confirm(this)));
        confirm.addView(keep);
        confirm.addView(button("元に戻す", v -> run(() -> Switcher.revert(this))));
        root.addView(confirm);

        presets = column();
        root.addView(presets);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setFitsSystemWindows(true);
        scroll.addView(root);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(tick); // 以降は RevertReceiver が復元する
        super.onPause();
    }

    private void refresh() {
        handler.removeCallbacks(tick);
        if (checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS)
                != PackageManager.PERMISSION_GRANTED) {
            status.setText("権限がありません。PCで次を一度だけ実行してください:\n\n"
                    + "adb shell pm grant " + getPackageName()
                    + " android.permission.WRITE_SECURE_SETTINGS");
            confirm.setVisibility(View.GONE);
            presets.setVisibility(View.GONE);
            return;
        }
        try {
            Switcher.revertIfExpired(this);
            Point now = CoverDisplay.currentSize();
            Point standard = CoverDisplay.standardSize();
            boolean pending = Switcher.isPending(this);
            status.setText(error != null ? error : "カバー画面: " + label(now));
            confirm.setVisibility(pending ? View.VISIBLE : View.GONE);
            presets.setVisibility(View.VISIBLE);
            if (presets.getChildCount() == 0) {
                addPreset(standard, "標準 (" + label(standard) + ")");
                for (Point p : PRESETS) addPreset(p, label(p));
            }
            for (int i = 0; i < presets.getChildCount(); i++) {
                View b = presets.getChildAt(i);
                b.setEnabled(!now.equals(b.getTag()));
            }
            if (pending) {
                long left = Switcher.remainingMs(this);
                keep.setText("この表示にする (" + (left + 999) / 1000 + ")");
                handler.postDelayed(tick, Math.min(250, Math.max(1, left)));
            }
        } catch (Exception e) {
            show(e);
        }
    }

    private void addPreset(Point size, String label) {
        Button b = button(label, v -> run(() -> Switcher.apply(this, size)));
        b.setTag(size);
        presets.addView(b);
    }

    private static String label(Point p) {
        return p.x + "x" + p.y;
    }

    private interface Action {
        void run() throws Exception;
    }

    private void run(Action a) {
        error = null;
        try {
            a.run();
        } catch (Exception e) {
            show(e);
        }
        refresh();
    }

    private void show(Exception e) {
        Log.e("CoverRes", "failed", e);
        error = "失敗しました: " + e;
        status.setText(error);
    }

    private Button button(String text, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(18);
        b.setMinHeight(dp(56));
        b.setOnClickListener(l);
        return b;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
