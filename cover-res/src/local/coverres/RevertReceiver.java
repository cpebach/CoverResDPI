package local.coverres;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/** 画面が閉じられたりアプリが終了したりしても復元するための予備タイマー。 */
public class RevertReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        try {
            Switcher.revertIfExpired(c);
        } catch (Exception e) {
            Log.e("CoverRes", "revert failed", e);
        }
    }
}
