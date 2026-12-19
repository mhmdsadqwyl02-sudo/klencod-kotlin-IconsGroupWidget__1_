package com.iconsgroup.widget

import android.content.Context
import android.view.View
import android.widget.ScrollView

/** ScrollView بحد أقصى للارتفاع: تبقى الشاشة الرئيسية ظاهرة فوق نافذة الإعدادات. */
class MaxHeightScrollView(ctx: Context, private val maxHeightPx: Int) : ScrollView(ctx) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val h = View.MeasureSpec.makeMeasureSpec(maxHeightPx, View.MeasureSpec.AT_MOST)
        super.onMeasure(widthMeasureSpec, h)
    }
}
