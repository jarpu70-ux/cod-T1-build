package mx.jorge.codt1;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;

public final class Ean13Renderer {
    // Geometría tomada directamente de la referencia de Codg: el símbolo de
    // 95 módulos ocupa 570 × 120 px. A 15 px/mm equivale a 38 × 8 mm.
    static final int CANVAS_WIDTH = 634;
    static final int CANVAS_HEIGHT = 211;
    static final int MODULE_WIDTH = 6;
    static final int BAR_TOP = 32;
    static final int BAR_HEIGHT = 120;
    // Igual que Codg, el texto ocupa aproximadamente 17 px de alto (≈1.1 mm).
    static final float TEXT_SIZE = 26f;
    static final float TEXT_BASELINE = 174f;

    private Ean13Renderer() {}

    public static Bitmap render(String value) {
        String bits = Ean13Codec.encode(value);
        int symbolWidth = bits.length() * MODULE_WIDTH;
        float startX = (CANVAS_WIDTH - symbolWidth) / 2f;

        Bitmap bitmap = Bitmap.createBitmap(CANVAS_WIDTH, CANVAS_HEIGHT, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.WHITE);

        Paint bars = new Paint();
        bars.setColor(Color.BLACK);
        bars.setStyle(Paint.Style.FILL);
        bars.setAntiAlias(false);
        for (int i = 0; i < bits.length(); i++) {
            if (bits.charAt(i) != '1') continue;
            float left = startX + i * MODULE_WIDTH;
            canvas.drawRect(left, BAR_TOP, left + MODULE_WIDTH, BAR_TOP + BAR_HEIGHT, bars);
        }

        Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        text.setColor(Color.BLACK);
        text.setTextSize(TEXT_SIZE);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL));
        String display = value.substring(0, 1) + " "
                + value.substring(1, 7) + " " + value.substring(7);
        canvas.drawText(display, CANVAS_WIDTH / 2f, TEXT_BASELINE, text);
        return bitmap;
    }
}
