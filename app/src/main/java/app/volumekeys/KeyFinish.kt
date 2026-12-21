package app.volumekeys

import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.RippleDrawable
import android.widget.ImageButton
import androidx.core.graphics.toColorInt

// The preview and floating window use the same native drawable factory.
class KeyFinish(private val style: Int, dark: Boolean, private val shape: Int) {
    private fun radius(default: Float): Float = when (shape) {
        1 -> .5f
        2 -> .24f
        3 -> .045f
        else -> default
    }
    private val palette = when (style) {
        1 -> if (dark) listOf("#29292D","#FFFFFF","#626268","#404046")
             else listOf("#FAFAFC","#17171C","#BABBC4","#ECECF1")
        2 -> if (dark) listOf("#302942","#251D39","#827495","#D6BEFF")
             else listOf("#EDE5FF","#FFFFFF","#927AB6","#614598")
        3 -> listOf("#191D22","#FFCE82","#77736D","#34393F")
        else -> if (dark) listOf("#173637","#AEF5D6","#51877C","#173637")
             else listOf("#E2F6ED","#084B3D","#7BAE9C","#E2F6ED")
    }.map { it.toColorInt() }

    fun rail(side: Int, visual: Int): android.graphics.drawable.Drawable {
        val gap = (side - visual) / 2
        val base = base(visual)
        return if (side == visual) base else InsetDrawable(base, gap, gap, side - visual - gap, gap)
    }
    private fun base(side: Int) = GradientDrawable().apply {
        setColor(palette[0])
        cornerRadius = side * radius(when (style) { 1 -> .35f; 3 -> .20f; else -> .5f })
        setStroke((side / 52).coerceAtLeast(1), palette[2])
    }
    fun decorate(view: ImageButton, icon: Int, side: Int, visual: Int) {
        val grip = icon == R.drawable.ic_grip
        view.setImageResource(icon)
        view.setColorFilter(if (grip && style == 2) palette[3] else palette[1])
        val inset = ((side - visual) / 2 + visual * .075f).toInt()
        val face = if ((style == 0 && shape == 0) || grip) null else InsetDrawable(GradientDrawable().apply {
            setColor(if (style == 0) (palette[1] and 0x00FFFFFF) or 0x22000000 else palette[3])
            cornerRadius = (side - 2 * inset) * radius(when (style) { 1 -> .33f; 2 -> .5f; else -> .16f })
        }, inset)
        view.background = RippleDrawable(ColorStateList.valueOf(0x408797A6), face, null)
        val pad = ((side - visual * .80f) / 2).toInt().coerceAtLeast(0)
        view.scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
        view.setPadding(pad, pad, pad, pad)
        view.isHapticFeedbackEnabled = false
    }
}
