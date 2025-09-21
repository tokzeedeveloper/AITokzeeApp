package live.videocall

import android.animation.AnimatorSet
import android.animation.ArgbEvaluator
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.animation.ValueAnimator.setFrameDelay
import android.app.ActivityManager
import android.app.Service
import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.UnderlineSpan
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.transition.Fade
import androidx.transition.TransitionManager
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import live.videocall.chat.R

fun View.visible() {
    visibility = View.VISIBLE
}

fun View.isVisible(): Boolean {
    return visibility == View.VISIBLE
}

fun View.isInvisible(): Boolean {
    return visibility == View.INVISIBLE
}

fun View.isGone(): Boolean {
    return visibility == View.GONE
}

fun View.invisible() {
    visibility = View.INVISIBLE
}

fun View.gone() {
    visibility = View.GONE
}

fun View.disable() {
    isEnabled = false
}

fun View.enable() {
    isEnabled = true
}

fun View.enableWithAlpha() {
    isEnabled = true
    alpha = 1f
}

fun View.enableWithAlphaVisible() {
    visibility = View.VISIBLE
    isEnabled = true
    alpha = 1f
}

fun View.disableWithAlphaVisible() {
    isEnabled = false
    alpha = 0.2f
}

fun View.disableWithAlphaVisible4() {
    isEnabled = false
    alpha = 0.4f
}

fun View.disableWithAlpha() {
    isEnabled = false
    alpha = 0.5f
}

fun View.disableWithAlphaDarker() {
    isEnabled = false
    isClickable = false
    alpha = 0.1f
}

fun View.slideVisibility(visibility: Boolean, durationTime: Long = 300) {
    val transition =
        Fade().apply {
            duration = durationTime
            addTarget(this@slideVisibility)
        }
    TransitionManager.beginDelayedTransition(this.parent as ViewGroup, transition)
    this.isVisible = visibility
}

fun Any.shortToast(message: String) {
    Handler(Looper.getMainLooper()).post {
        Toast.makeText(BestieApp.instance, message, Toast.LENGTH_SHORT).show()
    }
}

fun Any.longToast(message: String) {
    Handler(Looper.getMainLooper()).post {
        Toast.makeText(BestieApp.instance, message, Toast.LENGTH_LONG).show()
    }
}

fun View.hideKeyboard(context: Context) {
    val inputMethodManager =
        context.getSystemService(Context.INPUT_METHOD_SERVICE)
                as android.view.inputmethod.InputMethodManager
    inputMethodManager.hideSoftInputFromWindow(this.windowToken, 0)
}

fun TextView.underline() {
    paintFlags = paintFlags or Paint.UNDERLINE_TEXT_FLAG
}

fun TextView.showStrikeThrough(show: Boolean) {
    paintFlags =
        if (show) paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        else paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
}

fun View.performPressAnimation(scaleSize: Float = 1.1f, duration: Long = 100) {
    val scaleUpX = ObjectAnimator.ofFloat(this, View.SCALE_X, 1f, scaleSize)
    val scaleUpY = ObjectAnimator.ofFloat(this, View.SCALE_Y, 1f, scaleSize)
    val scaleDownX = ObjectAnimator.ofFloat(this, View.SCALE_X, scaleSize, 1f)
    val scaleDownY = ObjectAnimator.ofFloat(this, View.SCALE_Y, scaleSize, 1f)

    val scaleUp =
        AnimatorSet().apply {
            playTogether(scaleUpX, scaleUpY)
            this.duration = duration
        }

    val scaleDown =
        AnimatorSet().apply {
            playTogether(scaleDownX, scaleDownY)
            this.duration = duration
        }

    scaleUp.start()
    scaleUp.addListener(
        object : android.animation.AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: android.animation.Animator) {
                scaleDown.start()
            }
        }
    )
}

fun TextView.animateTextChangeWithColor(newValue: Int) {
    if (newValue == 0) {
        this.text = "0"
        return
    }
    val oldValue = this.text.toString().toIntOrNull() ?: 0
    val animator = ValueAnimator.ofInt(oldValue, newValue)
    animator.duration = 1500 // Animation duration in milliseconds

    val colorAnimator = ValueAnimator.ofObject(ArgbEvaluator(), Color.RED, Color.WHITE)
    colorAnimator.duration = 1000 // Match the duration of the number animation

    animator.addUpdateListener { animation ->
        val animatedValue = animation.animatedValue as Int
        this.text = animatedValue.toString()
    }

    colorAnimator.addUpdateListener { animation ->
        val color = animation.animatedValue as Int
        this.setTextColor(color)
    }

    animator.start()
    colorAnimator.start()

    // Reset color after animation
    postDelayed({ this.setTextColor(Color.WHITE) }, 1000)
}

fun animateProgressBar(progressBar: ProgressBar, duration: Long = 10000L) {
    // Cancel any ongoing animation
    progressBar.clearAnimation()

    // Set initial state
    progressBar.max = 100
    progressBar.progress = 100

    // Create countdown animator with perfectly linear decrease
    ValueAnimator.ofInt(100, 0).apply {
        this.duration = duration

        // Use LinearInterpolator for completely even decrease rate
        interpolator = LinearInterpolator()

        addUpdateListener { animation ->
            progressBar.setProgress((animation.animatedValue as Int).toInt(), true)
        }

        // Use consistent frame timing
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            setFrameDelay(16) // Consistent 60fps timing
        }

        start()
    }
}

// Extension function for cleaner usage
fun ProgressBar.startSlowCountdown(duration: Long = 10000L) {
    animateProgressBar(this, duration)
}

fun LifecycleOwner.launchSafe(
    onError: (Throwable) -> Unit = { it.printStackTrace() },
    block: suspend CoroutineScope.() -> Unit,
) {
    lifecycleScope.launch {
        try {
            block()
        } catch (e: Exception) {
            onError(e)
        }
    }
}

fun getHostImage(avatar: String): Int {
    return when (avatar.toIntOrNull()) {
        1 -> R.drawable.host_avt_1
        2 -> R.drawable.host_avt_2
        3 -> R.drawable.host_avt_3
        4 -> R.drawable.host_avt_4
        5 -> R.drawable.host_avt_5
        6 -> R.drawable.host_avt_6
        7 -> R.drawable.host_avt_7
        8 -> R.drawable.host_avt_8
        9 -> R.drawable.host_avt_9
        10 -> R.drawable.host_avt_10
        11 -> R.drawable.host_avt_11
        12 -> R.drawable.host_avt_12
        13 -> R.drawable.host_avt_13
        14 -> R.drawable.host_avt_14
        15 -> R.drawable.host_avt_15
        16 -> R.drawable.host_avt_16
        17 -> R.drawable.host_avt_17
        18 -> R.drawable.host_avt_18
        19 -> R.drawable.host_avt_19
        20 -> R.drawable.host_avt_20
        21 -> R.drawable.host_avt_21
        22 -> R.drawable.host_avt_22
        else -> {
            R.drawable.host_avt_1
        }
    }
}

fun getNativeLanguageName(name: String): String {
    return when (name.lowercase(Locale.ROOT)) {
        "telugu" -> "తెలుగు"
        "hindi" -> "हिन्दी"
        "tamil" -> "தமிழ்"
        "kannada" -> "ಕನ್ನಡ"
        "malayalam" -> "മലയാളം"
        "bengali" -> "বাংলা"
        "marathi" -> "मराठी"
        "oriya" -> "ଓଡ଼ିଆ"
        else -> "English"
    }
}

fun getTimeDifference(createdAt: String, updatedAt: String): String {
    val dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.getDefault())
    dateFormat.timeZone = TimeZone.getTimeZone("UTC")

    val createdTime = dateFormat.parse(createdAt) ?: return "Invalid date"
    val updatedTime = dateFormat.parse(updatedAt) ?: return "Invalid date"

    val durationMillis = (updatedTime.time - createdTime.time)

    val minutes = TimeUnit.MILLISECONDS.toMinutes(durationMillis)
    val seconds = TimeUnit.MILLISECONDS.toSeconds(durationMillis) % 60

    return when {
        durationMillis < 60000 -> "$seconds second${if (seconds != 1L) "s" else ""}"
        minutes == 0L -> "$seconds seconds"
        seconds == 0L -> "$minutes minute${if (minutes > 1) "s" else ""}"
        else ->
            "$minutes minute${if (minutes > 1) "s" else ""} and $seconds second${if (seconds > 1) "s" else ""}"
    }
}

fun formatDateTime(createdAt: String): String {
    val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.getDefault())
    val outputFormat = SimpleDateFormat("dd MMM yyyy, hh:mm:ss a", Locale.getDefault())
    inputFormat.timeZone = TimeZone.getTimeZone("UTC")

    val date = inputFormat.parse(createdAt) ?: return "Invalid date"
    return outputFormat.format(date)
}

fun <T : Service> isServiceRunning(context: Context, serviceClass: Class<T>): Boolean {
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    return activityManager.getRunningServices(Integer.MAX_VALUE).any {
        it.service.className == serviceClass.name
    }
}

fun Context.isADBEnabled(): Boolean =
    Settings.Secure.getInt(contentResolver, Settings.Global.ADB_ENABLED, 0) == 1

fun isEmulator(): Boolean {
    return (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic") ||
            Build.FINGERPRINT.startsWith("generic") ||
            Build.FINGERPRINT.startsWith("unknown") ||
            Build.HARDWARE.contains("goldfish") ||
            Build.HARDWARE.contains("ranchu") ||
            Build.MODEL.contains("google_sdk") ||
            Build.MODEL.contains("Emulator") ||
            Build.MODEL.contains("Android SDK built for x86") ||
            Build.MANUFACTURER.contains("Genymotion") ||
            Build.PRODUCT.contains("sdk_google") ||
            Build.PRODUCT.contains("google_sdk") ||
            Build.PRODUCT.contains("sdk") ||
            Build.PRODUCT.contains("sdk_x86") ||
            Build.PRODUCT.contains("vbox86p") ||
            Build.PRODUCT.contains("emulator") ||
            Build.PRODUCT.contains("simulator"))
}

fun Any.isNetworkAvailable(): Boolean {
    val cm =
        BestieApp.instance.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return when {
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> true
        caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> true
        else -> false
    }
}