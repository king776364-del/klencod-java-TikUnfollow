package com.example.unfollow;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.view.accessibility.*;
import android.widget.*;
import java.util.*;

public class UnfollowService extends AccessibilityService {
    private static final List<String> LABELS = Arrays.asList(
            "following", "friends", "أتابعه", "تتابعه", "متابَع", "متابع", "أصدقاء", "الأصدقاء");
    private static final int LIMIT = 150;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Random r = new Random();
    private Button floating;
    private boolean running;
    private int count, empty;

    private final Runnable step = new Runnable() {
        @Override public void run() {
            if (!running) return;
            AccessibilityNodeInfo root = getRootInActiveWindow();
            String pkg = root == null ? "" : String.valueOf(root.getPackageName());
            if (!pkg.equals("com.zhiliaoapp.musically") && !pkg.equals("com.ss.android.ugc.trill")) {
                stop("توقف: تيك توك غير مفتوح");
                return;
            }
            AccessibilityNodeInfo node = find(root);
            if (node != null) {
                Rect b = new Rect();
                node.getBoundsInScreen(b);
                tap(b.centerX(), b.centerY(), b.centerX(), b.centerY(), 60);
                count++;
                empty = 0;
                floating.setText("إيقاف (" + count + ")");
            } else {
                int w = getResources().getDisplayMetrics().widthPixels;
                int ht = getResources().getDisplayMetrics().heightPixels;
                tap(w / 2, ht * 3 / 4, w / 2, ht / 3, 400);
                empty++;
            }
            if (count >= LIMIT || empty >= 5) stop("انتهى: " + count);
            else h.postDelayed(this, 2500 + r.nextInt(2000));
        }
    };

    private AccessibilityNodeInfo find(AccessibilityNodeInfo n) {
        if (n == null) return null;
        CharSequence s = n.getText();
        if (s != null && n.isVisibleToUser() && LABELS.contains(s.toString().trim().toLowerCase(Locale.ROOT))) {
            Rect b = new Rect();
            n.getBoundsInScreen(b);
            int ht = getResources().getDisplayMetrics().heightPixels;
            // تجاهل التبويبات العلوية وشريط التنقل السفلي
            if (b.centerY() > ht / 5 && b.centerY() < ht * 9 / 10) return n;
        }
        for (int i = 0; i < n.getChildCount(); i++) {
            AccessibilityNodeInfo f = find(n.getChild(i));
            if (f != null) return f;
        }
        return null;
    }

    private void tap(int x1, int y1, int x2, int y2, int ms) {
        Path p = new Path();
        p.moveTo(x1, y1);
        p.lineTo(x2, y2);
        dispatchGesture(new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(p, 0, ms)).build(), null, null);
    }

    private void stop(String msg) {
        running = false;
        h.removeCallbacks(step);
        floating.setText("ابدأ");
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }

    @Override protected void onServiceConnected() {
        floating = new Button(this);
        floating.setText("ابدأ");
        floating.setOnClickListener(v -> {
            if (running) { stop("تم الإيقاف"); return; }
            running = true;
            count = 0;
            empty = 0;
            floating.setText("إيقاف");
            h.postDelayed(step, 1000);
        });
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(-2, -2,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.BOTTOM | Gravity.START;
        p.y = 40;
        ((WindowManager) getSystemService(WINDOW_SERVICE)).addView(floating, p);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { }
    @Override public void onDestroy() { running = false; h.removeCallbacks(step); super.onDestroy(); }
}
