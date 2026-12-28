package br.deslizar;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.hardware.display.DisplayManager;
import android.view.Display;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;
import android.util.Size;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.LifecycleRegistry;
import com.google.common.util.concurrent.ListenableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CamService extends Service implements LifecycleOwner {
    private final LifecycleRegistry life = new LifecycleRegistry(this);
    private final ExecutorService exec = Executors.newSingleThreadExecutor();
    private boolean started;
    private ImageAnalysis analysis;

    // Acompanha a rotação da tela (retrato, paisagem e invertidos)
    private final DisplayManager.DisplayListener rotation = new DisplayManager.DisplayListener() {
        @Override public void onDisplayAdded(int id) {}
        @Override public void onDisplayRemoved(int id) {}
        @Override public void onDisplayChanged(int id) {
            if (id == Display.DEFAULT_DISPLAY && analysis != null) analysis.setTargetRotation(screenRotation());
        }
    };

    private int screenRotation() {
        return getSystemService(DisplayManager.class).getDisplay(Display.DEFAULT_DISPLAY).getRotation();
    }

    @Override public Lifecycle getLifecycle() { return life; }
    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int id) {
        if (started) return START_NOT_STICKY;
        started = true;
        getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel("cam", "Câmera", NotificationManager.IMPORTANCE_LOW));
        Notification n = new Notification.Builder(this, "cam")
                .setContentTitle("Deslizar ligado")
                .setSmallIcon(android.R.drawable.ic_menu_camera).build();
        if (Build.VERSION.SDK_INT >= 30) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA);
        else startForeground(1, n);

        life.setCurrentState(Lifecycle.State.RESUMED);
        getSystemService(DisplayManager.class).registerDisplayListener(rotation, null);
        ListenableFuture<ProcessCameraProvider> f = ProcessCameraProvider.getInstance(this);
        f.addListener(() -> {
            if (life.getCurrentState() == Lifecycle.State.DESTROYED) return;
            try {
                ImageAnalysis a = new ImageAnalysis.Builder()
                        .setTargetResolution(new Size(320, 240))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setTargetRotation(screenRotation())
                        .build();
                analysis = a;
                a.setAnalyzer(exec, new MotionDetector((dx, dy) -> getMainExecutor().execute(() -> {
                    SwipeService s = SwipeService.instance;
                    if (s != null) s.swipe(dx, dy);
                })));
                ProcessCameraProvider p = f.get();
                p.unbindAll();
                p.bindToLifecycle(this, CameraSelector.DEFAULT_FRONT_CAMERA, a);
            } catch (Exception e) {
                Log.e("Deslizar", "camera", e);
                stopSelf();
            }
        }, getMainExecutor());
        return START_NOT_STICKY;
    }

    @Override public void onDestroy() {
        if (started) life.setCurrentState(Lifecycle.State.DESTROYED);
        getSystemService(DisplayManager.class).unregisterDisplayListener(rotation);
        exec.shutdown();
        super.onDestroy();
    }
}
