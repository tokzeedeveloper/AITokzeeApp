package live.videocall

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.text.HtmlCompat
import androidx.core.view.WindowCompat
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.lifecycleScope
import com.airbnb.epoxy.EpoxyRecyclerView
import com.github.javiersantos.materialstyleddialogs.MaterialStyledDialog
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.gson.Gson
import com.tencent.mmkv.MMKV
import io.appwrite.Query
import io.appwrite.extensions.toJson
import io.appwrite.services.Functions
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import live.videocall.BestieApp.Companion.client
import live.videocall.BestieApp.Companion.databases
import live.videocall.Storage.HOST_UPI
import live.videocall.chat.BuildConfig
import live.videocall.chat.BytemaskConfig
import live.videocall.chat.R
import org.greenrobot.eventbus.EventBus
import org.json.JSONObject
import timber.log.Timber
import java.util.Locale

@Suppress(
    "MISSING_DEPENDENCY_CLASS_IN_EXPRESSION_TYPE",
    "MISSING_DEPENDENCY_CLASS_IN_LAMBDA_PARAMETER"
)
class PayoutsActivity : AppCompatActivity() {

    private lateinit var tvTotalAmountEarned: TextView
    private var btnWithdraw: ButtonLoading? = null
    private lateinit var tvSubHeader: TextView
    private lateinit var rootView: View
    private lateinit var progressBar: ProgressBar
    private lateinit var payoutsLayout: RelativeLayout
    private lateinit var llEmpty: LinearLayout

    private var payoutBottomSheet: BottomSheetDialog? = null

    private var maxWithdrawAmount = 0
    private var minWithdrawAmount = 0

    private lateinit var earningsController: EarningsController
    private lateinit var rvEarnings: EpoxyRecyclerView

    companion object {
        const val EXTRA_HOST_BALANCE = "host_balance"
        const val EXTRA_HOST_UPI_ID = "host_upi_id"

        fun start(context: Context, hostBalance: Int, hostUpiId: String) {
            val intent = Intent(context, PayoutsActivity::class.java)
            intent.putExtra(EXTRA_HOST_BALANCE, hostBalance)
            intent.putExtra(EXTRA_HOST_UPI_ID, hostUpiId)
            context.startActivity(intent)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        btnWithdraw?.cleanUp()
        btnWithdraw?.clearAnimation()
        btnWithdraw = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContentView(R.layout.activity_payouts)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        tvTotalAmountEarned = findViewById(R.id.tvTotalAmountEarned)
        tvSubHeader = findViewById(R.id.tvSubHeader)
        btnWithdraw = findViewById(R.id.btnWithdraw)
        rootView = findViewById(R.id.main)
        progressBar = findViewById(R.id.progressBar)
        payoutsLayout = findViewById(R.id.payoutsLayout)
        rvEarnings = findViewById(R.id.rvEarnings)
        llEmpty = findViewById(R.id.ll_empty)

        findViewById<ImageView>(R.id.ivBack).setOnClickListener {
            finish()
        }

        btnWithdraw?.disableWithAlpha()

        tvSubHeader.setOnClickListener {
            showPayoutBottomSheet()
        }

        checkPayoutEligibility()
        fetchRecentEarnings()
    }

    @SuppressLint("SetTextI18n")
    private fun checkPayoutEligibility() {
        HostManager.getPayoutConfig { isEnabled, amount, maxAmount ->
            minWithdrawAmount = amount.toInt()
            maxWithdrawAmount = maxAmount.toInt()

            val hostBalance = intent.getIntExtra(EXTRA_HOST_BALANCE, 0)
            tvTotalAmountEarned.text = "\u20B9" + hostBalance.toString()

            payoutsLayout.visible()
            progressBar.gone()
            if (isEnabled) {
                val withdrawMsg = """
                                    Withdraw Money<br>
                                    <font color="#AFAFAF"><small><i>(Limit: Min. ₹$amount, Max. ₹$maxAmount)</i></small></font>
                                """.trimIndent()
                tvSubHeader.text =
                    HtmlCompat.fromHtml(withdrawMsg, HtmlCompat.FROM_HTML_MODE_LEGACY)
                if (hostBalance < minWithdrawAmount) {
                    btnWithdraw?.disableWithAlpha()
                } else {
                    btnWithdraw?.enableWithAlpha()
                }
            } else {
                tvSubHeader.text = "Payouts are currently disabled"
                btnWithdraw?.disableWithAlpha()
            }
        }
    }

    fun isValidUpiId(upiId: String): Boolean {
        val upiRegex = "^[a-zA-Z0-9._-]+@[a-zA-Z]+$".toRegex()
        return upiRegex.matches(upiId)
    }

    private fun fetchRecentEarnings() {
        lifecycleScope.launch {
            try {
                val functions = Functions(client)

                val earningsFromDB =
                    databases.listDocuments(
                        databaseId = BytemaskConfig.databaseID,
                        collectionId = BytemaskConfig.payoutsCollectionID,
                        queries =
                            listOf(
                                Query.equal("beneficiary_id", Storage.getUserId()),
                                Query.orderDesc("\$createdAt")
                            ),
                    )

                val earningsList = mutableListOf<Earnings>()
                earningsFromDB.documents.forEach {
                    val appwriteTransaction = it.data.toJson()
                    val earning = Gson().fromJson(appwriteTransaction, Earnings::class.java)
                    earningsList.add(earning)
                }

                if (earningsFromDB.documents.isNotEmpty()) llEmpty.gone() else llEmpty.visible()

                Timber.i("Earnings: $earningsList")

                earningsController = EarningsController()

                rvEarnings.apply { setControllerAndBuildModels(earningsController) }
                earningsController.addRecentEarnings(earningsList)

                earningsList.forEach {
                    try {
                        if (it.status != "SUCCESS") {
                            val response =
                                functions.createExecution(
                                    functionId = "6828d9cf003de0f1eea6",
                                    headers =
                                        mapOf(
                                            "transfer-id" to it.id.toLong(),
                                            "env" to if (BuildConfig.DEBUG) "dev" else "prod",
                                        ),
                                )
                            val serverResponse = response.responseBody
                            Timber.i("Payout status response: $serverResponse")
                            val jsonObject = JSONObject(serverResponse).optJSONObject("result")
                            if (jsonObject?.optString("status") == "SUCCESS" && jsonObject.optString(
                                    "status_code"
                                ) == "COMPLETED"
                            ) {
                                earningsController.updateEarnings(it.copy(status = "SUCCESS"))
                            } else if (JSONObject(serverResponse).optString("message")
                                    .toLowerCase(Locale.ROOT).contains("failed")
                            ) {
                                val result =
                                    extractStatusInfo(JSONObject(serverResponse).optString("message"))
                                earningsController.updateEarnings(it.copy(status = result))
                            }
                        }
                    } catch (exception: Exception) {
                        Timber.e(exception)
                    }
                }

            } catch (exception: Exception) {
                Timber.e(exception)
                shortToast("Error fetching recent transactions: ${exception.message}")
            }
        }
    }

    fun extractStatusInfo(inputString: String): String {
        try {
            // Define regex patterns to extract status and status_code
            val statusPattern = "status=([A-Z_]+)"
            val statusCodePattern = "status_code=([A-Z_]+)"

            // Find the matches
            val statusMatch = Regex(statusPattern).find(inputString)
            val statusCodeMatch = Regex(statusCodePattern).find(inputString)

            // Extract the values if matches are found
            val status = statusMatch?.groupValues?.get(1) ?: ""
            val statusCode = statusCodeMatch?.groupValues?.get(1) ?: ""

            // Special case for PENDING status
            if (status == "PENDING") {
                return "Processing"
            }

            // Format the status by capitalizing only the first letter
            val formattedStatus = status.lowercase().replaceFirstChar { it.uppercase() }

            // Format the status code by inserting spaces before capital letters
            val formattedStatusCode = statusCode.replace("_", " ").split(" ")
                .joinToString(" ") { word ->
                    word.lowercase().replaceFirstChar { it.uppercase() }
                }

            return "$formattedStatus, $formattedStatusCode"
        } catch (exception: Exception) {
            Timber.e(exception)
            if (inputString.toLowerCase(Locale.ROOT).contains("pending"))
                return "Processing"
            return "Failed"
        }
    }

    fun containsOnlyNumbers(input: String): Boolean {
        return input.isNotEmpty() && input.matches(Regex("^[0-9]+$"))
    }

    @SuppressLint("SetTextI18n")
    private fun showPayoutBottomSheet() {
        payoutBottomSheet = BottomSheetDialog(this)
        payoutBottomSheet?.setContentView(R.layout.bottom_sheet_payouts)

        val llUpi = payoutBottomSheet?.findViewById<LinearLayout>(R.id.llUpi)
        val llAmount = payoutBottomSheet?.findViewById<LinearLayout>(R.id.llAmount)
        val edtUpi = payoutBottomSheet?.findViewById<EditText>(R.id.edtUpi)
        val edtAmount = payoutBottomSheet?.findViewById<EditText>(R.id.edtAmount)
        val btnWithdrawMoney = payoutBottomSheet?.findViewById<ButtonLoading>(R.id.btnWithdrawMoney)
        val tvError = payoutBottomSheet?.findViewById<TextView>(R.id.tvError)
        val amountToWithdraw = intent.getIntExtra(EXTRA_HOST_BALANCE, 0)

        edtUpi?.setText(Storage.getHostUpiId())
        edtAmount?.setText(amountToWithdraw.toString())

        edtUpi?.onFocusChangeListener = View.OnFocusChangeListener { _, hasFocus ->
            llUpi?.setBackgroundResource(
                if (hasFocus) R.drawable.edt_bg_focused
                else R.drawable.edt_bg_default
            )
        }
        edtAmount?.onFocusChangeListener = View.OnFocusChangeListener { _, hasFocus ->
            llAmount?.setBackgroundResource(
                if (hasFocus) R.drawable.edt_bg_focused
                else R.drawable.edt_bg_default
            )
        }

        edtAmount?.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                tvError?.text = ""
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        btnWithdrawMoney?.setOnClickListener {
            if (!containsOnlyNumbers(edtAmount?.text.toString())) {
                shortToast("Withdrawal amount should be a whole number")
                return@setOnClickListener
            }

            val amountToWithdrawInt = edtAmount?.text.toString().toInt()

            if (amountToWithdrawInt <= 0) {
                //shortToast("Withdrawal amount should be greater than 0")
                tvError?.text = "Withdrawal amount should be greater than 0"
                return@setOnClickListener
            }

            if (amountToWithdrawInt < minWithdrawAmount) {
                //shortToast("Minimum withdrawal amount is $minWithdrawAmount")
                tvError?.text = "Minimum withdrawal amount is $minWithdrawAmount"
                return@setOnClickListener
            }

            if (amountToWithdrawInt > maxWithdrawAmount) {
                //shortToast("Maximum withdrawal amount is $maxWithdrawAmount")
                tvError?.text = "Maximum withdrawal amount is $maxWithdrawAmount"
                return@setOnClickListener
            }

            if (amountToWithdrawInt > amountToWithdraw) {
                //shortToast("You can only withdraw up to your available balance of \u20B9$amountToWithdraw")
                tvError?.text =
                    "You can only withdraw up to your available balance of \u20B9$amountToWithdraw"
                return@setOnClickListener
            }

            if (!isValidUpiId(edtUpi?.text.toString().trim())) {
                //shortToast("Invalid UPI ID. Please enter a valid UPI ID.")
                tvError?.text = "Invalid UPI ID. Please enter a valid UPI ID."
                return@setOnClickListener
            }

            MaterialStyledDialog.Builder(this)
                .setTitle("Verify UPI ID")
                .setDescription(
                    """
          ${edtUpi?.text.toString().trim()}
          Amount ₹$amountToWithdrawInt
                    
          If you've entered wrong UPI ID, the money will be sent to that account and cannot be taken back.
        """.trimIndent()
                )
                .setIcon(R.drawable.currency_rupee_24px)
                .setNegativeText("Cancel")
                .setHeaderColor(R.color.color_theme)
                .onNegative { payoutBottomSheet?.dismiss() }
                .setPositiveText("Confirm")
                .onPositive {
                    MMKV.defaultMMKV().encode(HOST_UPI, edtUpi?.text.toString().trim())
                    lifecycleScope.launch {
                        try {
                            btnWithdrawMoney.setLoading(true)
                            val functions = Functions(client)
                            val response =
                                functions.createExecution(
                                    functionId = "6828c63f001f877dea0d",
                                    headers =
                                        mapOf(
                                            "beneficiary-id" to Storage.getUserId(),
                                            "beneficiary-name" to Storage.getUserName(),
                                            "beneficiary-vpa" to Storage.getHostUpiId(),
                                            "withdrawal-amount" to amountToWithdrawInt,
                                            "env" to if (BuildConfig.DEBUG) "dev" else "prod",
                                        ),
                                )

                            if (response.status == "failed" || response.responseStatusCode == 500L) {
                                Timber.e(
                                    "Server could not process your request for login, Please try again later: ${Storage.getUserId()}"
                                )
                                shortToast("Server could not process your request, Please try again later.")
                                btnWithdrawMoney.setLoading(false)
                                return@launch
                            }
                            val serverResponse = response.responseBody
                            Timber.i("Payout response: $serverResponse")
                            payoutBottomSheet?.dismiss()
                            EventBus.getDefault()
                                .postSticky(HostDashboard.HostDashboardEvent.PayoutSuccess)
                            delay(100)
                            finish()
                        } catch (exception: Exception) {
                            shortToast("Failed to withdraw money. Please try again - ${exception.message}")
                            Timber.e(exception)
                        }
                    }
                }
                .show()
        }

        payoutBottomSheet?.show()

        payoutBottomSheet?.setOnDismissListener {
            rootView.animate().alpha(1f).setDuration(1000).start()
        }

        rootView.animate().alpha(0.5f).setDuration(1000).start()
    }
}
