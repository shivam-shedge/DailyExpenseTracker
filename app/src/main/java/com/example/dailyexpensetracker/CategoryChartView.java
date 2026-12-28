
package com.example.dailyexpensetracker;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.view.View;

import com.example.dailyexpensetracker.data.CategoryTotal;

import java.util.List;
import java.util.Locale;

public class CategoryChartView extends View {

    private List<CategoryTotal> categories;
    private Paint paint;

    public CategoryChartView(Context context,
                             List<CategoryTotal> categories) {
        super(context);

        this.categories = categories;
        paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    }

    private float dp(float value) {
        return value * getResources()
                .getDisplayMetrics().density;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (categories == null || categories.isEmpty()) {
            return;
        }

        float maxAmount = 1;

        for (CategoryTotal item : categories) {
            maxAmount = Math.max(maxAmount, item.total);
        }

        float left = dp(5);
        float right = getWidth() - dp(5);
        float chartWidth = right - left;

        float startY = dp(10);
        float barHeight = dp(14);
        float rowGap = dp(35);

        for (CategoryTotal item : categories) {

            // Category name
            paint.setColor(Color.rgb(23, 59, 43));
            paint.setTextSize(dp(14));
            paint.setTypeface(
                    android.graphics.Typeface.DEFAULT_BOLD
            );

            canvas.drawText(
                    item.category,
                    left,
                    startY + dp(15),
                    paint
            );

            // Expense amount
            String amount = String.format(
                    Locale.getDefault(),
                    "₹%,.2f",
                    item.total / 100.0
            );

            paint.setTextSize(dp(14));
            paint.setTypeface(
                    android.graphics.Typeface.DEFAULT
            );

            float amountWidth = paint.measureText(amount);

            canvas.drawText(
                    amount,
                    right - amountWidth,
                    startY + dp(15),
                    paint
            );

            // Background bar
            float barY = startY + dp(25);

            paint.setColor(Color.rgb(225, 237, 229));

            canvas.drawRoundRect(
                    left,
                    barY,
                    right,
                    barY + barHeight,
                    dp(8),
                    dp(8),
                    paint
            );

            // Green spending bar
            float barWidth =
                    (item.total / maxAmount) * chartWidth;

            paint.setColor(Color.rgb(21, 150, 91));

            canvas.drawRoundRect(
                    left,
                    barY,
                    left + barWidth,
                    barY + barHeight,
                    dp(8),
                    dp(8),
                    paint
            );

            startY += rowGap + dp(25);
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec,
                             int heightMeasureSpec) {

        int height = categories == null
                ? (int) dp(100)
                : (int) (categories.size() * dp(60) + dp(20));

        setMeasuredDimension(
                MeasureSpec.getSize(widthMeasureSpec),
                height
        );
    }
}
