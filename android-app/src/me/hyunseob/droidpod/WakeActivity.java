package me.hyunseob.droidpod;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.view.WindowManager;

/**
 * Short-lived translucent activity used as a fallback to wake the display on
 * Android 13+ / Samsung One UI devices where a background PowerManager WakeLock
 * is ignored without the TURN_SCREEN_ON app-op.
 */
public class WakeActivity extends Activity {
    private static volatile boolean active;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable finishTask = this::finishQuietly;

    static boolean isActive() {
        return active;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        active = true;
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }
        if (getWindow() != null) {
            @SuppressWarnings("deprecation")
            int flags = WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                    | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                    | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
            getWindow().addFlags(flags);
            if (Prefs.blackScreenOverlay(this)) {
                WindowManager.LayoutParams lp = getWindow().getAttributes();
                lp.screenBrightness = 0.01f;
                getWindow().setAttributes(lp);
            }
        }
        // Finish promptly once the display wakes, or after a short ceiling.
        handler.postDelayed(finishTask, 120L);
    }

    @Override
    protected void onResume() {
        super.onResume();
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (pm != null && pm.isInteractive()) {
            handler.removeCallbacks(finishTask);
            handler.postDelayed(finishTask, 50L);
        }
    }

    private void finishQuietly() {
        if (!isFinishing()) {
            finish();
            @SuppressWarnings("deprecation")
            int zero = 0;
            overridePendingTransition(zero, zero);
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(finishTask);
        active = false;
        super.onDestroy();
    }
}
