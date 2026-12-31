package org.makemytvmine.preview;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import java.util.Random;

/** Landscape drawn entirely on the TV. */
final class Sky extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final LinearGradient sky = new LinearGradient(0, 0, 180, 540,
            new int[]{0xff091627, 0xff11243a, 0xff173448, 0xff101d2c},
            new float[]{0, .48f, .8f, 1}, Shader.TileMode.CLAMP);
    private final RadialGradient light = new RadialGradient(786, 500, 535,
            0x63387683, 0x00387683, Shader.TileMode.CLAMP);
    private final int[] colors = {0x61203347, 0x9b10283b, 0xff0d2031, 0xff081624};
    private final Path[] ranges = {
        ridge(1, 0,449,75,466,148,443,182,455,244,426,316,467,401,477,457,464,518,485,615,438,665,455,720,430,760,454,857,410,903,437,960,420),
        ridge(2, 0,449,57,469,111,463,137,474,198,457,228,469,271,461,407,499,470,482,501,492,627,463,647,469,701,446,737,459,808,433,880,460,960,431),
        ridge(3, 0,467,47,477,85,471,152,493,213,481,331,510,369,506,441,520,561,485,596,494,678,469,715,477,804,455,868,472,918,454,960,460),
        ridge(4, 0,487,107,503,126,501,252,524,305,511,402,529,535,521,638,494,710,505,797,482,835,490,960,465)
    };

    private static Path ridge(int seed, float... points) {
        Path line = new Path();
        line.moveTo(0, 540);
        Random random = new Random(seed);
        for (int i = 0; i < points.length - 2; i += 2) {
            for (float x = points[i]; x < points[i + 2]; x += 3) {
                float t = (x - points[i]) / (points[i + 2] - points[i]);
                line.lineTo(x, points[i + 1] + t * (points[i + 3] - points[i + 1]) + random.nextFloat() * 2);
            }
        }
        line.lineTo(960, points[points.length - 1]);
        line.lineTo(960, 540);
        line.close();
        return line;
    }

    @Override public void draw(Canvas canvas) {
        canvas.save();
        canvas.scale(getBounds().width() / 960f, getBounds().height() / 540f);
        paint.setShader(sky);
        canvas.drawRect(0, 0, 960, 540, paint);
        paint.setShader(light);
        canvas.drawRect(0, 0, 960, 540, paint);
        paint.setShader(null);
        for (int i = 0; i < colors.length; i++) {
            paint.setColor(colors[i]);
            canvas.drawPath(ranges[i], paint);
        }
        canvas.restore();
    }

    @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    @Override public void setAlpha(int value) {}
    @Override public void setColorFilter(ColorFilter filter) {}
}
