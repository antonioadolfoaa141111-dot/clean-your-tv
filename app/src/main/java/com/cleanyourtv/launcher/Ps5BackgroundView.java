package com.cleanyourtv.launcher;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;

public class Ps5BackgroundView extends View {

    private int currentAmbient = 0xFF1E3A5F;
    private ValueAnimator colorAnimator;

    private final Paint bgPaint = new Paint();
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint vignettePaint = new Paint();
    private final Paint wavePaint1 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint wavePaint2 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path wavePath = new Path();

    private boolean wavesEnabled = true;
    private boolean paused = false;
    private float phase = 0f;

    public Ps5BackgroundView(Context context) {
        super(context);
        bgPaint.setColor(0xFF06080D);

        wavePaint1.setStyle(Paint.Style.STROKE);
        wavePaint1.setStrokeWidth(2.6f * context.getResources().getDisplayMetrics().density);
        wavePaint1.setColor(0x28FFFFFF);

        wavePaint2.setStyle(Paint.Style.STROKE);
        wavePaint2.setStrokeWidth(1.8f * context.getResources().getDisplayMetrics().density);
        wavePaint2.setColor(0x2438BDF8);
    }

    public void setAmbientColor(int targetColor) {
        if (targetColor == currentAmbient) return;
        if (colorAnimator != null) colorAnimator.cancel();

        colorAnimator = ValueAnimator.ofObject(new ArgbEvaluator(), currentAmbient, targetColor);
        colorAnimator.setDuration(420);
        colorAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                currentAmbient = (int) animation.getAnimatedValue();
                updateGlowShader(getWidth(), getHeight());
                invalidate();
            }
        });
        colorAnimator.start();
    }

    public void setWavesEnabled(boolean enabled) {
        this.wavesEnabled = enabled;
        invalidate();
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
        if (!paused) invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        updateGlowShader(w, h);
        vignettePaint.setShader(new LinearGradient(
                0, 0, 0, h,
                new int[]{0x4405070C, 0x0805070C, 0x9905070C, 0xEC05070C},
                new float[]{0f, 0.34f, 0.72f, 1f},
                Shader.TileMode.CLAMP
        ));
    }

    private void updateGlowShader(int w, int h) {
        if (w <= 0 || h <= 0) return;
        int centerColor = Color.argb(185, Color.red(currentAmbient), Color.green(currentAmbient), Color.blue(currentAmbient));
        int midColor = Color.argb(75, Color.red(currentAmbient), Color.green(currentAmbient), Color.blue(currentAmbient));
        glowPaint.setShader(new RadialGradient(
                w * 0.62f, h * 0.24f, Math.max(w, h) * 0.78f,
                new int[]{centerColor, midColor, 0x0006080D},
                new float[]{0f, 0.48f, 1f},
                Shader.TileMode.CLAMP
        ));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w == 0 || h == 0) return;

        canvas.drawRect(0, 0, w, h, bgPaint);
        canvas.drawRect(0, 0, w, h, glowPaint);

        if (wavesEnabled) {
            drawWave(canvas, w, h * 0.80f, h * 0.032f, 0.0045f, phase, wavePaint1);
            drawWave(canvas, w, h * 0.86f, h * 0.038f, 0.0036f, -phase * 0.8f, wavePaint2);
        }

        canvas.drawRect(0, 0, w, h, vignettePaint);

        if (wavesEnabled && !paused) {
            phase += 0.035f;
            postInvalidateDelayed(34);
        }
    }

    private void drawWave(Canvas canvas, int w, float yBase, float amp, float freq, float offset, Paint paint) {
        wavePath.reset();
        int step = Math.max(24, w / 28);
        for (int x = 0; x <= w + step; x += step) {
            float y = yBase + (float) Math.sin(x * freq + offset) * amp;
            if (x == 0) wavePath.moveTo(x, y);
            else wavePath.lineTo(x, y);
        }
        canvas.drawPath(wavePath, paint);
    }
}
