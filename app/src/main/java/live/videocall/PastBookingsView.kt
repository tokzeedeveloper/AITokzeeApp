package live.videocall

import android.annotation.SuppressLint
import android.view.View
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.ContextCompat
import com.airbnb.epoxy.EpoxyAttribute
import com.airbnb.epoxy.EpoxyModelClass
import com.airbnb.epoxy.EpoxyModelWithHolder
import java.util.Locale
import live.videocall.chat.R

@EpoxyModelClass
abstract class PastBookingsView : EpoxyModelWithHolder<PastBookingsView.Holder>() {

    @EpoxyAttribute
    lateinit var bookings: Bookings

    @EpoxyAttribute(EpoxyAttribute.Option.DoNotHash)
    var clickListener: View.OnClickListener? = null

    override fun getDefaultLayout(): Int {
        return R.layout.item_past_bookings
    }

    @SuppressLint("SetTextI18n")
    override fun bind(holder: Holder) {
        holder.tvUserName.text = bookings.userName
        holder.tvCallType.text =
            bookings.callType?.replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
            }
        holder.tvAmount.setTextColor(ContextCompat.getColor(holder.tvAmount.context, R.color.white))
        if (bookings.hasHostJoined == false) {
            holder.tvAmount.text = "Missed Call"
            holder.tvAmount.setTextColor(ContextCompat.getColor(holder.tvAmount.context, R.color.color_red))
        } else if (bookings.hostEarnings == null) {
            holder.tvAmount.text = "₹0"
        } else {
            holder.tvAmount.text = "₹ " + bookings.hostEarnings
        }

        if (bookings.duration != null) {

            if (isLessThanOneMinute(bookings.duration!!)) {
                holder.tvTimestamp.text =
                    """
      Less than a minute
      ${formatDateTime(bookings.createdAtTimestamp!!)}
    """
                        .trimIndent()

                if (Storage.isOffsetEnabled() && isAroundOneMinute(bookings.duration!!)) {
                    holder.tvTimestamp.text =
                        """
      Around one minute
      ${formatDateTime(bookings.createdAtTimestamp!!)}
    """
                            .trimIndent()
                }

            } else {
                holder.tvTimestamp.text =
                    """
      ${formatDuration(bookings.duration.toString())}
      ${formatDateTime(bookings.createdAtTimestamp!!)}
    """
                        .trimIndent()
            }
        } else {
            if (bookings.createdAtTimestamp != null && bookings.updatedAtTimestamp != null) {
                holder.tvTimestamp.text =
                    """
      ${getTimeDifference(bookings.createdAtTimestamp!!, bookings.updatedAtTimestamp!!)}
      ${formatDateTime(bookings.createdAtTimestamp!!)}
    """
                        .trimIndent()
            }
        }

        if (bookings.hasHostJoined == false) {
            holder.tvTimestamp.text = formatDateTime(bookings.createdAtTimestamp!!)
        }

        if (bookings.hasHostJoined == true &&
            (bookings.hostEarnings == null || bookings.hostEarnings.toString() == "0")
        ) {
            holder.tvTimestamp.text =
                """
      Less than a minute
      ${formatDateTime(bookings.createdAtTimestamp!!)}
    """
                    .trimIndent()
        }
    }

    fun isAroundOneMinute(durationStr: String): Boolean {
        val totalSeconds = durationStr.toIntOrNull() ?: return false
        return totalSeconds in Storage.getStartOffset()..Storage.getEndOffset()
    }

    fun isLessThanOneMinute(durationStr: String): Boolean {
        val totalSeconds = durationStr.toIntOrNull() ?: return false
        return totalSeconds < 60
    }

    fun formatDuration(durationStr: String): String {
        val totalSeconds = durationStr.toIntOrNull() ?: return "Invalid duration"

        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60

        return when {
            minutes > 0 && seconds > 0 -> "${minutes} minute${if (minutes > 1) "s" else ""} ${seconds} second${if (seconds > 1) "s" else ""}"
            minutes > 0 -> "${minutes} minute${if (minutes > 1) "s" else ""}"
            else -> "${seconds} second${if (seconds > 1) "s" else ""}"
        }
    }

    class Holder : KotlinEpoxyHolder() {
        val tvUserName by bind<TextView>(R.id.tvUserName)
        val tvCallType by bind<TextView>(R.id.tvCallType)
        val tvTimestamp by bind<TextView>(R.id.tvTimestamp)
        val tvAmount by bind<TextView>(R.id.tvAmount)
    }
}
