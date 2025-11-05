package com.lsagwityi.campusscanner;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.util.HashMap;
import java.util.Map;

public class SimplePieChart extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private HashMap<String, Integer> data = new HashMap<>();

    public SimplePieChart(Context c) { super(c); }
    public SimplePieChart(Context c, AttributeSet a) { super(c, a); }

    public void setData(HashMap<String, Integer> d) {
        data = (d == null) ? new HashMap<>() : d;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        float w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f;
        float r = Math.min(cx, cy) - 8f;

        int total = 0;
        for (int v : data.values()) total += v;
        if (total <= 0) return;

        float start = -90f;
        int i = 0;
        for (Map.Entry<String, Integer> e : data.entrySet()) {
            paint.setColor(android.graphics.Color.HSVToColor(new float[]{(i * 63f) % 360f, 0.5f, 0.9f}));
            float sweep = (e.getValue() * 360f) / total;
            c.drawArc(cx - r, cy - r, cx + r, cy + r, start, sweep, true, paint);
            start += sweep;
            i++;
        }
    }
}
