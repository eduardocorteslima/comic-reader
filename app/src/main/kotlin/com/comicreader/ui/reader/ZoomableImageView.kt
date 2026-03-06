package com.comicreader.ui.reader

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Matrix
import android.graphics.PointF
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.appcompat.widget.AppCompatImageView
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class ZoomableImageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatImageView(context, attrs, defStyleAttr) {

    private val matrix = Matrix()
    private val savedMatrix = Matrix()

    private var mode = NONE
    private val start = PointF()
    private val mid = PointF()
    private var dist = 1f
    private var currentScale = 1f

    private val minScale = 1f
    private val maxScale = 5f
    private val doubleTapScale = 2.5f

    private var viewWidth = 0f
    private var viewHeight = 0f
    private var imageWidth = 0f
    private var imageHeight = 0f
    private var lastImageWidth = 0f
    private var lastImageHeight = 0f

    private val scaleDetector = ScaleGestureDetector(context, ScaleListener())
    private val gestureDetector = GestureDetector(context, GestureListener())

    init {
        imageMatrix = matrix
        scaleType = ScaleType.MATRIX
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        viewWidth = (right - left).toFloat()
        viewHeight = (bottom - top).toFloat()
        fitImageToView()
    }

    override fun setImageDrawable(drawable: Drawable?) {
        super.setImageDrawable(drawable)
        drawable ?: return
        imageWidth = drawable.intrinsicWidth.toFloat()
        imageHeight = drawable.intrinsicHeight.toFloat()
        if (viewWidth > 0 && viewHeight > 0) {
            fitImageToView()
        }
    }

    private fun fitImageToView() {
        val drawable = drawable ?: return
        val dWidth = drawable.intrinsicWidth.toFloat()
        val dHeight = drawable.intrinsicHeight.toFloat()
        if (dWidth <= 0 || dHeight <= 0) return

        val scaleX = viewWidth / dWidth
        val scaleY = viewHeight / dHeight
        val scale = min(scaleX, scaleY)

        matrix.setScale(scale, scale)

        val redundantXSpace = viewWidth - scale * dWidth
        val redundantYSpace = viewHeight - scale * dHeight
        matrix.postTranslate(redundantXSpace / 2, redundantYSpace / 2)

        imageWidth = scale * dWidth
        imageHeight = scale * dHeight
        currentScale = scale
        imageMatrix = matrix
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        gestureDetector.onTouchEvent(event)

        when (event.action and MotionEvent.ACTION_MASK) {
            MotionEvent.ACTION_DOWN -> {
                savedMatrix.set(matrix)
                start.set(event.x, event.y)
                mode = DRAG
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                dist = spacing(event)
                if (dist > 10f) {
                    savedMatrix.set(matrix)
                    midPoint(mid, event)
                    mode = ZOOM
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                mode = NONE
                fixTranslation()
            }
            MotionEvent.ACTION_MOVE -> {
                if (mode == DRAG && currentScale > minScale + 0.01f) {
                    matrix.set(savedMatrix)
                    val dx = event.x - start.x
                    val dy = event.y - start.y
                    matrix.postTranslate(dx, dy)
                    fixTranslation()
                }
            }
        }
        imageMatrix = matrix
        return true
    }

    private fun fixTranslation() {
        val values = FloatArray(9)
        matrix.getValues(values)
        val transX = values[Matrix.MTRANS_X]
        val transY = values[Matrix.MTRANS_Y]
        val scale = values[Matrix.MSCALE_X]

        val imgW = (drawable?.intrinsicWidth ?: return) * scale
        val imgH = (drawable?.intrinsicHeight ?: return) * scale

        var fixTransX = 0f
        var fixTransY = 0f

        if (imgW < viewWidth) {
            fixTransX = (viewWidth - imgW) / 2 - transX
        } else if (transX > 0) {
            fixTransX = -transX
        } else if (transX + imgW < viewWidth) {
            fixTransX = viewWidth - (transX + imgW)
        }

        if (imgH < viewHeight) {
            fixTransY = (viewHeight - imgH) / 2 - transY
        } else if (transY > 0) {
            fixTransY = -transY
        } else if (transY + imgH < viewHeight) {
            fixTransY = viewHeight - (transY + imgH)
        }

        matrix.postTranslate(fixTransX, fixTransY)
    }

    private inner class ScaleListener : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            val scaleFactor = detector.scaleFactor
            val values = FloatArray(9)
            matrix.getValues(values)
            val currentScaleValue = values[Matrix.MSCALE_X]
            val newScale = currentScaleValue * scaleFactor

            if (newScale < minScale) {
                matrix.setScale(minScale, minScale)
                val drawable = drawable ?: return true
                val imgW = drawable.intrinsicWidth * minScale
                val imgH = drawable.intrinsicHeight * minScale
                matrix.postTranslate((viewWidth - imgW) / 2, (viewHeight - imgH) / 2)
                currentScale = minScale
            } else if (newScale > maxScale) {
                // do nothing
            } else {
                matrix.postScale(scaleFactor, scaleFactor, detector.focusX, detector.focusY)
                currentScale = newScale
            }
            fixTranslation()
            imageMatrix = matrix
            return true
        }
    }

    private inner class GestureListener : GestureDetector.SimpleOnGestureListener() {
        override fun onDoubleTap(e: MotionEvent): Boolean {
            val values = FloatArray(9)
            matrix.getValues(values)
            val currentScaleValue = values[Matrix.MSCALE_X]
            if (currentScaleValue > minScale + 0.1f) {
                // Reset to fit
                fitImageToView()
            } else {
                // Zoom to double tap scale
                val targetScale = doubleTapScale / currentScaleValue
                matrix.postScale(targetScale, targetScale, e.x, e.y)
                currentScale = doubleTapScale
                fixTranslation()
                imageMatrix = matrix
            }
            return true
        }
    }

    private fun spacing(event: MotionEvent): Float {
        val x = event.getX(0) - event.getX(1)
        val y = event.getY(0) - event.getY(1)
        return kotlin.math.sqrt((x * x + y * y).toDouble()).toFloat()
    }

    private fun midPoint(point: PointF, event: MotionEvent) {
        point.set(
            (event.getX(0) + event.getX(1)) / 2,
            (event.getY(0) + event.getY(1)) / 2
        )
    }

    companion object {
        private const val NONE = 0
        private const val DRAG = 1
        private const val ZOOM = 2
    }
}
