package com.carhome.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import java.util.Calendar;

/** The "Analog" clock style: a clean round face with hour and minute hands. */
public class AnalogClockView extends View {

    private final Paint face = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tick = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hour = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint minute = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);

    public AnalogClockView(Context c, Palette p) {
        super(c);
        face.setColor(p.glass ? 0x40000000 : p.panel);
        ring.setStyle(Paint.Style.STROKE);
        ring.setColor(p.line);
        tick.setColor(p.sub);
        tick.setStrokeCap(Paint.Cap.ROUND);
        hour.setColor(p.text);
        hour.setStrokeCap(Paint.Cap.ROUND);
        minute.setColor(p.text);
        minute.setStrokeCap(Paint.Cap.ROUND);
        dot.setColor(p.accent);
        setContentDescription(L.t("Clock"));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        float r = Math.min(w, h) / 2f * 0.94f;
        float cx = w / 2f;
        float cy = h / 2f;
        ring.setStrokeWidth(r * 0.03f);
        canvas.drawCircle(cx, cy, r, face);
        canvas.drawCircle(cx, cy, r, ring);
        for (int i = 0; i < 12; i++) {
            double a = Math.toRadians(i * 30);
            boolean big = i % 3 == 0;
            tick.setStrokeWidth(r * (big ? 0.05f : 0.025f));
            float r1 = r * (big ? 0.76f : 0.82f);
            float r2 = r * 0.9f;
            canvas.drawLine(cx + (float) Math.sin(a) * r1, cy - (float) Math.cos(a) * r1,
                    cx + (float) Math.sin(a) * r2, cy - (float) Math.cos(a) * r2, tick);
        }
        Calendar now = Calendar.getInstance();
        float m = now.get(Calendar.MINUTE) + now.get(Calendar.SECOND) / 60f;
        float hr = now.get(Calendar.HOUR) + m / 60f;
        hour.setStrokeWidth(r * 0.08f);
        minute.setStrokeWidth(r * 0.05f);
        hand(canvas, cx, cy, hr * 30f, r * 0.5f, hour);
        hand(canvas, cx, cy, m * 6f, r * 0.74f, minute);
        canvas.drawCircle(cx, cy, r * 0.07f, dot);
        postInvalidateDelayed(20000);
    }

    private static void hand(Canvas c, float cx, float cy, float deg, float len, Paint p) {
        double a = Math.toRadians(deg);
        c.drawLine(cx, cy, cx + (float) Math.sin(a) * len, cy - (float) Math.cos(a) * len, p);
    }
}
