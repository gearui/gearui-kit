// One selected detail, usable logical width, at most one full-height hinge.
internal data class Pane(val x: Int, val width: Int)
internal data class Layout(val list: Pane?, val detail: Pane)

internal fun arrange(width: Int, left: Int, right: Int, rtl: Boolean): Layout {
    if (left == -1 && right == -1) {
        if (width < 720) return Layout(null, Pane(0, width))
        val list = Pane(if (rtl) width - 320 else 0, 320)
        return Layout(list, Pane(if (rtl) 0 else 320, width - 320))
    }
    require(left in 0 until right && right <= width)
    val a = Pane(0, left)
    val b = Pane(right, width - right)
    val (start, end) = if (rtl) b to a else a to b
    return when {
        start.width >= 320 && end.width >= 400 -> Layout(start, end)
        start.width > end.width -> Layout(null, start)
        else -> Layout(null, end)
    }
}
