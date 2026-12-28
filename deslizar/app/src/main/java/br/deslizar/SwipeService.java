package br.deslizar;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.graphics.Path;
import android.util.DisplayMetrics;
import android.view.accessibility.AccessibilityEvent;

public class SwipeService extends AccessibilityService {
    static volatile SwipeService instance;

    @Override protected void onServiceConnected() { instance = this; }
    @Override public boolean onUnbind(Intent i) { instance = null; return false; }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}

    /** dx, dy: -1, 0 ou 1 */
    void swipe(int dx, int dy) {
        DisplayMetrics m = getResources().getDisplayMetrics();
        float cx = m.widthPixels / 2f, cy = m.heightPixels / 2f;
        float ax = m.widthPixels * 0.3f * dx, ay = m.heightPixels * 0.25f * dy;
        Path p = new Path();
        p.moveTo(cx - ax, cy - ay);
        p.lineTo(cx + ax, cy + ay);
        dispatchGesture(new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(p, 0, 120))
                .build(), null, null);
    }
}
