package com.bezelblend.app

import android.content.Context
import android.graphics.*
import android.os.Build
import android.view.View

class BezelOverlayView(context: Context) : View(context) {

    var borderWidthPx: Float = 90f
        set(value) {
            field = value
            invalidate()
        }

    var cornerRadiusPx: Float = 48f
        set(value) {
            field = value
            invalidate()
        }

    var overlayAlpha: Int = 230 // 0 ~ 255
        set(value) {
            field = value.coerceIn(0, 255)
            invalidate()
        }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val notchPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    }

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        val bezelColor = Color.argb(overlayAlpha, 0, 0, 0)

        // 1. 4면(상, 하, 좌, 우) 부드러운 선형 그라데이션
        drawEdgeGradient(canvas, 0f, 0f, w, borderWidthPx, 0f, 0f, 0f, borderWidthPx, bezelColor)
        drawEdgeGradient(canvas, 0f, h - borderWidthPx, w, h, 0f, h, 0f, h - borderWidthPx, bezelColor)
        drawEdgeGradient(canvas, 0f, 0f, borderWidthPx, h, 0f, 0f, borderWidthPx, 0f, bezelColor)
        drawEdgeGradient(canvas, w - borderWidthPx, 0f, w, h, w, 0f, w - borderWidthPx, 0f, bezelColor)

        // 2. 갤럭시 탭 울트라 노치(Display Cutout) 자동 감지 및 블렌딩
        drawNotchBlend(canvas, w, h)

        // 3. 화면 모서리 둥글게(태블릿 곡률 맞춤) 처리
        val saveCount = canvas.saveLayer(0f, 0f, w, h, null)
        paint.shader = null
        paint.color = bezelColor
        canvas.drawRect(0f, 0f, w, h, paint)

        rect.set(0f, 0f, w, h)
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, clearPaint)
        canvas.restoreToCount(saveCount)
    }

    private fun drawNotchBlend(canvas: Canvas, w: Float, h: Float) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return

        val cutouts = rootWindowInsets?.displayCutout?.boundingRects
        if (cutouts.isNullOrEmpty()) return

        for (cutout in cutouts) {
            // 노치 중심 좌표 계산
            val cx = cutout.exactCenterX()
            val cy = cutout.exactCenterY()
            // 노치 크기보다 약간 더 넓게 퍼지도록 반지름 설정
            val baseSize = maxOf(cutout.width(), cutout.height()).toFloat()
            val radius = (baseSize * 1.15f) + (borderWidthPx * 0.65f)

            // 노치 중심으로 갈수록 진해지는 원형(Radial) 그라데이션
            notchPaint.shader = RadialGradient(
                cx, cy, radius,
                intArrayOf(
                    Color.argb(overlayAlpha, 0, 0, 0),
                    Color.argb((overlayAlpha * 0.65f).toInt(), 0, 0, 0),
                    Color.argb((overlayAlpha * 0.2f).toInt(), 0, 0, 0),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.35f, 0.7f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, radius, notchPaint)
        }
    }

    private fun drawEdgeGradient(
        canvas: Canvas,
        left: Float, top: Float, right: Float, bottom: Float,
        x0: Float, y0: Float, x1: Float, y1: Float,
        startColor: Int
    ) {
        paint.shader = LinearGradient(
            x0, y0, x1, y1,
            intArrayOf(startColor, Color.argb((overlayAlpha * 0.45f).toInt(), 0, 0, 0), Color.TRANSPARENT),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(left, top, right, bottom, paint)
    }
}
