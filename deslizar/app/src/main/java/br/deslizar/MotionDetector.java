package br.deslizar;

import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import java.nio.ByteBuffer;

/** Compara quadros numa grade 40x30 e segue o centro do que se mexeu. */
class MotionDetector implements ImageAnalysis.Analyzer {
    interface Listener { void onSwipe(int dx, int dy); }

    // Ajustes de sensibilidade
    private static final int DIFF = 25;          // mudança de brilho que conta
    private static final float MIN_AREA = 0.04f; // menos que isso = ruído
    private static final float MAX_AREA = 0.80f; // mais que isso = luz ou celular balançando
    private static final float TRAVEL = 0.18f;   // deslocamento para disparar
    private static final long COOLDOWN_MS = 600;

    private static final int W = 40, H = 30;
    private final int[] prev = new int[W * H];
    private final Listener listener;
    private boolean hasPrev, tracking, locked;
    private float startX, startY;
    private int quiet;
    private long startedAt, firedAt;

    MotionDetector(Listener l) { listener = l; }

    @Override public void analyze(ImageProxy img) {
        ImageProxy.PlaneProxy plane = img.getPlanes()[0];
        ByteBuffer buf = plane.getBuffer();
        int row = plane.getRowStride(), px = plane.getPixelStride();
        int w = img.getWidth(), h = img.getHeight();
        int count = 0, sx = 0, sy = 0;
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                int v = buf.get((y * h / H) * row + (x * w / W) * px) & 0xFF;
                if (hasPrev && Math.abs(v - prev[y * W + x]) > DIFF) { count++; sx += x; sy += y; }
                prev[y * W + x] = v;
            }
        }
        hasPrev = true;
        int rotation = img.getImageInfo().getRotationDegrees();
        img.close();

        long now = System.currentTimeMillis();
        float area = count / (float) (W * H);
        if (area < MIN_AREA || area > MAX_AREA) {
            if (++quiet >= 3) { tracking = false; locked = false; }
            return;
        }
        quiet = 0;
        if (locked || now - firedAt < COOLDOWN_MS) return; // ignora a volta da mão

        float x = sx / (float) count / (W - 1), y = sy / (float) count / (H - 1);
        float ux = x, uy = y;
        if (rotation == 90) { ux = 1 - y; uy = x; }
        else if (rotation == 180) { ux = 1 - x; uy = 1 - y; }
        else if (rotation == 270) { ux = y; uy = 1 - x; }
        ux = 1 - ux; // espelho: direita do usuário = direita

        if (!tracking || now - startedAt > 400) {
            tracking = true; startX = ux; startY = uy; startedAt = now;
            return;
        }
        float dx = ux - startX, dy = uy - startY;
        if (Math.max(Math.abs(dx), Math.abs(dy)) < TRAVEL) return;
        tracking = false; locked = true; firedAt = now;
        if (Math.abs(dx) > Math.abs(dy)) listener.onSwipe(dx > 0 ? 1 : -1, 0);
        else listener.onSwipe(0, dy > 0 ? 1 : -1);
    }
}
