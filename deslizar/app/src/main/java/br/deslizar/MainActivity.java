package br.deslizar;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(48, 200, 48, 48);
        add(l, "1. Permitir câmera", () -> requestPermissions(new String[]{
                Manifest.permission.CAMERA, Manifest.permission.POST_NOTIFICATIONS}, 1));
        add(l, "2. Ativar acessibilidade", () ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        add(l, "3. Ligar", () -> {
            if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED
                    || SwipeService.instance == null) {
                Toast.makeText(this, "Faça os passos 1 e 2", Toast.LENGTH_SHORT).show();
            } else startForegroundService(new Intent(this, CamService.class));
        });
        add(l, "Desligar", () -> stopService(new Intent(this, CamService.class)));
        setContentView(l);
    }
    private void add(LinearLayout l, String text, Runnable r) {
        Button bt = new Button(this);
        bt.setText(text);
        bt.setOnClickListener(v -> r.run());
        l.addView(bt);
    }
}
