package com.df.internal;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

public class FloatMenuService extends Service {

    static {
        System.loadLibrary("dfinternal");
    }

    private native void nativeSetEsp(boolean on);
    private native void nativeSetAimbot(boolean on);
    private native void nativeTick();
    private native boolean nativeAttach(String packageName);

    private WindowManager wm;
    private View menu;
    private TextView status;

    @Override
    public void onCreate() {
        super.onCreate();
        startForeground(1, buildNotification());
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        addMenu();
        new Thread(this::loop, "tick").start();
    }

    private Notification buildNotification() {
        String ch = "dfinternal";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel c = new NotificationChannel(
                    ch, "overlay", NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE))
                    .createNotificationChannel(c);
        }
        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, ch)
                : new Notification.Builder(this);
        return b.setContentTitle("DF Internal")
                .setSmallIcon(android.R.drawable.ic_menu_compass)
                .build();
    }

    private void addMenu() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(24, 24, 24, 24);
        box.setBackgroundColor(0xCC000000);

        status = new TextView(this);
        status.setText("未附加");
        status.setTextColor(0xFFFFFFFF);

        Switch esp = new Switch(this);
        esp.setText("ESP");
        esp.setTextColor(0xFFFFFFFF);
        esp.setOnCheckedChangeListener((v, on) -> nativeSetEsp(on));

        Switch aim = new Switch(this);
        aim.setText("Aimbot");
        aim.setTextColor(0xFFFFFFFF);
        aim.setOnCheckedChangeListener((v, on) -> nativeSetAimbot(on));

        box.addView(status);
        box.addView(esp);
        box.addView(aim);

        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = 100;
        lp.y = 200;

        box.setOnTouchListener(new View.OnTouchListener() {
            int dx, dy;
            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        dx = (int) e.getRawX() - lp.x;
                        dy = (int) e.getRawY() - lp.y;
                        return false;
                    case MotionEvent.ACTION_MOVE:
                        lp.x = (int) e.getRawX() - dx;
                        lp.y = (int) e.getRawY() - dy;
                        wm.updateViewLayout(menu, lp);
                        return true;
                }
                return false;
            }
        });

        menu = box;
        wm.addView(menu, lp);

        new Thread(() -> {
            boolean ok = nativeAttach("com.tencent.tmgp.dfm");
            runOnUiThread(() -> status.setText(ok ? "已附加" : "附加失败（需权限）"));
        }).start();
    }

    private void loop() {
        while (true) {
            nativeTick();
            try { Thread.sleep(16); } catch (InterruptedException e) { return; }
        }
    }

    @Override
    public void onDestroy() {
        if (menu != null) wm.removeView(menu);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
                    }
