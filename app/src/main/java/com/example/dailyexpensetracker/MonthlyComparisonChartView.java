package com.example.dailyexpensetracker;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class MonthlyComparisonChartView extends View {

    private List<Long> monthlyTotals;
    private List<Calendar> months;
    private Paint paint;

    public MonthlyComparisonChartView(
            Context context,
            List<Long> monthlyTotals,
            List<Calendar> months) {

        super(context);

        this.monthlyTotals = monthlyTotals;
        this.months = months;

        paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    }

    private float dp(float value) {
        return value * getResources()
                .getDisplayMetrics().density;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (monthlyTotals == null || monthlyTotals.isEmpty()) {
            return;
        }

        float maxAmount = 1;

        for (Long amount : monthlyTotals) {
            maxAmount = Math.max(maxAmount, amount);
        }

        float chartWidth = getWidth() - dp(30);
        float startX = dp(15);
        float bottomY = dp(180);
        float maxBarHeight = dp(120);

        int count = monthlyTotals.size();

        float slotWidth = chartWidth / count;
        float barWidth = slotWidth * 0.5f;

        for (int i = 0; i < count; i++) {

            float barHeight =
                    (monthlyTotals.get(i) / maxAmount)
                            * maxBarHeight;

            float left = startX + (i * slotWidth)
                    + (slotWidth - barWidth) / 2;

            float top = bottomY - barHeight;

            // Bar
            paint.setColor(Color.rgb(21, 150, 91));

            canvas.drawRoundRect(
                    left,
                    top,
                    left + barWidth,
                    bottomY,
                    dp(6),
                    dp(6),
                    paint
            );

            // Month label
            String month = new SimpleDateFormat(
                    "MMM",
                    Locale.getDefault()
            ).format(months.get(i).getTime());

            paint.setColor(Color.DKGRAY);
            paint.setTextSize(dp(12));
            paint.setTextAlign(Paint.Align.CENTER);

            canvas.drawText(
                    month,
                    left + barWidth / 2,
                    bottomY + dp(20),
                    paint
            );

            // Amount label
            String amount = String.format(
                    Locale.getDefault(),
                    "₹%.0f",
                    monthlyTotals.get(i) / 100.0
            );

            paint.setTextSize(dp(10));

            canvas.drawText(
                    amount,
                    left + barWidth / 2,
                    top - dp(8),
                    paint
            );
        }
    }

    @Override
    protected void onMeasure(
            int widthMeasureSpec,
            int heightMeasureSpec) {

        setMeasuredDimension(
                MeasureSpec.getSize(widthMeasureSpec),
                (int) dp(220)
        );
    }
}
