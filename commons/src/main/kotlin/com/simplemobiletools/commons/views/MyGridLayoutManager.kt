package com.simplemobiletools.commons.views

import android.content.Context
import android.util.AttributeSet
import android.util.Log
import android.view.View
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.abs

class MyGridLayoutManager : GridLayoutManager {
    constructor(context: Context, spanCount: Int) : super(context, spanCount)

    constructor(context: Context, attrs: AttributeSet, defStyleAttr: Int, defStyleRes: Int) : super(context, attrs, defStyleAttr, defStyleRes)

    constructor(context: Context, spanCount: Int, orientation: Int, reverseLayout: Boolean) : super(context, spanCount, orientation, reverseLayout)

    // fixes crash java.lang.IndexOutOfBoundsException: Inconsistency detected...
    // taken from https://stackoverflow.com/a/33985508/1967672
    override fun supportsPredictiveItemAnimations() = false

    // below all method use for focus because when up and down focus to not proper showing focus
    override fun onFocusSearchFailed(
        focused: View,
        focusDirection: Int,
        recycler: RecyclerView.Recycler,
        state: RecyclerView.State
    ): View? {
        super.onFocusSearchFailed(
            focused, focusDirection,
            recycler, state
        ) ?: return null
//        val fromPos = getPosition(focusedChild!!)
//        val nextPos = getNextViewPos(fromPos, focusDirection)
//        scrollToPosition(nextPos)
//        Log.e("Grid :", "$nextPos")
//        return findViewByPosition(nextPos)
        focusedChild?.post {
            val fromPos = getPosition(focusedChild!!)
            val nextPos = getNextViewPos(fromPos, focusDirection)
            scrollToPosition(nextPos)
            findViewByPosition(nextPos)
            Log.e("Grid :", "$nextPos")
            return@post scrollToPosition(nextPos)
        }
        return null
    }

    private fun getNextViewPos(fromPos: Int, direction: Int): Int {
        val offset = calcOffsetToNextView(direction)
        return if (hitBorder(fromPos, offset)) {
            fromPos
        } else fromPos + offset
    }

    private fun calcOffsetToNextView(direction: Int): Int {
        val spanCount = spanCount
        val orientation = orientation
        if (orientation == VERTICAL) {
            when (direction) {
                View.FOCUS_DOWN -> return spanCount
                View.FOCUS_UP -> return -spanCount
                View.FOCUS_RIGHT -> return 1
                View.FOCUS_LEFT -> return -1
            }
        } else if (orientation == HORIZONTAL) {
            when (direction) {
                View.FOCUS_DOWN -> return 1
                View.FOCUS_UP -> return -1
                View.FOCUS_RIGHT -> return spanCount
                View.FOCUS_LEFT -> return -spanCount
            }
        }
        return 0
    }

    private fun hitBorder(from: Int, offset: Int): Boolean {
        val spanCount = spanCount
        return if (abs(offset) == 1) {
            val spanIndex = from % spanCount
            val newSpanIndex = spanIndex + offset
            newSpanIndex < 0 || newSpanIndex >= spanCount
        } else {
            val newPos = from + offset
            newPos in spanCount..-1
//            newPos < 0 && newPos >= spanCount
        }
    }
}
