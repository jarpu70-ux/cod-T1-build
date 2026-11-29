package mx.jorge.codt1;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;

public final class BarcodeRenderer {
    // Geometry copied from the Codg reference PNG. Keeping every barcode
    // module on an integer pixel boundary prevents thin bars from merging.
    static final int CANVAS_WIDTH = 1000;
    static final int CANVAS_HEIGHT = 211;
    static final int MODULE_WIDTH = 6;
    static final int BAR_TOP = 32;
    static final int BAR_HEIGHT = 120;
    // Android's 26 px monospace font produces digit glyphs about 16-17 px
    // high and the same roughly 290 px text width seen in the Codg sample.
    static final float TEXT_SIZE = 26f;
    static final float TEXT_BASELINE = 174f;

    private BarcodeRenderer() {}

    public static Bitmap render(String payload) {
        Code128Codec.Encoded encoded = Code128Codec.encodeDigits(payload);
        int symbolModules = 0;
        for (int value : encoded.symbols) {
            String pattern = Code128Codec.PATTERNS[value];
            for (int i = 0; i < pattern.length(); i++) symbolModules += pattern.charAt(i) - '0';
        }

        int symbolWidth = symbolModules * MODULE_WIDTH;
        if (symbolWidth > CANVAS_WIDTH) {
            throw new IllegalArgumentException("El CODE 128 no cabe en el formato T1.");
        }

        Bitmap bitmap = Bitmap.createBitmap(CANVAS_WIDTH, CANVAS_HEIGHT, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.WHITE);

        Paint bars = new Paint();
        bars.setColor(Color.BLACK);
        bars.setStyle(Paint.Style.FILL);
        bars.setAntiAlias(false);

        // A 19-digit T1 symbol occupies 156 modules: 936 px. Centering leaves
        // the same 32 px quiet area on each side as Codg's 1000 px reference.
        float x = (CANVAS_WIDTH - symbolWidth) / 2f;
        for (int value : encoded.symbols) {
            String pattern = Code128Codec.PATTERNS[value];
            boolean drawBar = true;
            for (int i = 0; i < pattern.length(); i++) {
                int segment = (pattern.charAt(i) - '0') * MODULE_WIDTH;
                if (drawBar) canvas.drawRect(x, BAR_TOP, x + segment, BAR_TOP + BAR_HEIGHT, bars);
                x += segment;
                drawBar = !drawBar;
            }
        }

        Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        text.setColor(Color.BLACK);
        text.setTextSize(TEXT_SIZE);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL));
        canvas.drawText(payload, CANVAS_WIDTH / 2f, TEXT_BASELINE, text);
        return bitmap;
    }
}
