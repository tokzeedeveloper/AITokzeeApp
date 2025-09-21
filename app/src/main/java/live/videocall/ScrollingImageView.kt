package live.videocall

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Matrix
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.animation.LinearInterpolator
import androidx.appcompat.widget.AppCompatImageView

class ScrollingImageView : AppCompatImageView {
  private var matrix: Matrix? = null
  private var animator: ValueAnimator? = null
  private var drawableHeight: Int = 0
  private var viewHeight: Int = 0

  constructor(context: Context) : super(context) {
    init()
  }

  constructor(context: Context, attrs: AttributeSet?) : super(context, attrs) {
    init()
  }

  constructor(
    context: Context,
    attrs: AttributeSet?,
    defStyleAttr: Int,
  ) : super(context, attrs, defStyleAttr) {
    init()
  }

  private fun init() {
    scaleType = ScaleType.MATRIX
    matrix = Matrix()
  }

  override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
    super.onSizeChanged(w, h, oldw, oldh)
    setupScroll()
  }

  override fun setImageDrawable(drawable: Drawable?) {
    super.setImageDrawable(drawable)
    setupScroll()
  }

  private fun setupScroll() {
    drawable?.let { drawable ->
      // Get view and drawable dimensions
      viewHeight = height
      if (viewHeight <= 0) return

      // Scale drawable to fill width while maintaining aspect ratio
      val scale = width.toFloat() / drawable.intrinsicWidth.toFloat()
      drawableHeight = (drawable.intrinsicHeight * scale).toInt()

      // Only scroll if drawable is taller than view
      if (drawableHeight > viewHeight) {
        matrix?.setScale(scale, scale)
        imageMatrix = matrix
        startScrollAnimation()
      }
    }
  }

  private fun startScrollAnimation() {
    animator?.cancel()

    animator =
      ValueAnimator.ofFloat(0f, drawableHeight - viewHeight.toFloat()).apply {
        duration = 30000 // Adjust duration as needed
        repeatCount = ValueAnimator.INFINITE
        repeatMode = ValueAnimator.REVERSE
        interpolator = LinearInterpolator()

        addUpdateListener { animation ->
          val value = animation.animatedValue as Float
          matrix?.let { matrix ->
            matrix.reset()
            // Scale to fill width
            val scale = width.toFloat() / drawable!!.intrinsicWidth.toFloat()
            matrix.setScale(scale, scale)
            // Translate vertically
            matrix.postTranslate(0f, -value)
            imageMatrix = matrix
          }
        }
        start()
      }
  }

  fun stopScrolling() {
    animator?.cancel()
  }

  override fun onDetachedFromWindow() {
    super.onDetachedFromWindow()
    animator?.cancel()
  }
}
