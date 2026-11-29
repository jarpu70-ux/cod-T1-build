package mx.jorge.codt1;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Path;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

/** Abre únicamente la plantilla blanca de NIMBOT solicitada desde COD. */
public final class NiimbotAutomationService extends AccessibilityService {
    public static final String NIIMBOT_PACKAGE = "com.gengcon.android.jccloudprinter";
    private static final String PREFS = "niimbot_automation";
    private static final String KEY_PENDING = "pending";
    private static final String KEY_STARTED = "started";
    private static final long TIMEOUT_MS = 60_000L;
    private static final long NIIMBOT_STARTUP_MS = 15_000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean running;

    public static void arm(Context context) {
        context.getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putBoolean(KEY_PENDING, true)
                .putLong(KEY_STARTED, System.currentTimeMillis())
                .apply();
    }

    public static void cancel(Context context) {
        context.getSharedPreferences(PREFS, MODE_PRIVATE).edit().clear().apply();
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        resumeIfPending();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        resumeIfPending();
    }

    @Override
    public void onInterrupt() {
        handler.removeCallbacksAndMessages(null);
        running = false;
    }

    private void resumeIfPending() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        if (!prefs.getBoolean(KEY_PENDING, false) || running) return;
        long age = System.currentTimeMillis() - prefs.getLong(KEY_STARTED, 0L);
        if (age < 0L || age > TIMEOUT_MS) {
            cancel(this);
            return;
        }
        running = true;
        handler.postDelayed(this::openBlankTemplateAndStop, NIIMBOT_STARTUP_MS);
    }

    private void openBlankTemplateAndStop() {
        if (!pending()) {
            running = false;
            return;
        }
        int width = getResources().getDisplayMetrics().widthPixels;
        int height = getResources().getDisplayMetrics().heightPixels;
        Path path = new Path();
        path.moveTo(width * .255f, height * .600f);
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0, 80))
                .build();
        dispatchGesture(gesture, new GestureResultCallback() {
            @Override
            public void onCompleted(GestureDescription gestureDescription) {
                stopAutomation();
            }

            @Override
            public void onCancelled(GestureDescription gestureDescription) {
                stopAutomation();
            }
        }, null);
    }

    private boolean pending() {
        return getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(KEY_PENDING, false);
    }

    private void stopAutomation() {
        cancel(this);
        handler.removeCallbacksAndMessages(null);
        running = false;
        Toast.makeText(this, "PLANTILLA ABIERTA. COD NO REALIZARÁ MÁS ACCIONES.", Toast.LENGTH_SHORT).show();
    }
}
