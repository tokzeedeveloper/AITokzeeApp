package live.buddy

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.airbnb.epoxy.EpoxyRecyclerView
import com.cashfree.pg.api.CFPaymentGatewayService
import com.cashfree.pg.base.exception.CFException
import com.cashfree.pg.core.api.CFSession
import com.cashfree.pg.core.api.callback.CFCheckoutResponseCallback
import com.cashfree.pg.core.api.utils.CFErrorResponse
import com.cashfree.pg.core.api.webcheckout.CFWebCheckoutPayment
import com.cashfree.pg.core.api.webcheckout.CFWebCheckoutTheme
import com.cashfree.pg.ui.api.upi.intent.CFIntentTheme
import com.cashfree.pg.ui.api.upi.intent.CFUPIIntentCheckout
import com.cashfree.pg.ui.api.upi.intent.CFUPIIntentCheckoutPayment
import com.google.gson.Gson
import com.razorpay.Checkout
import com.razorpay.PaymentData
import com.razorpay.PaymentResultListener
import com.razorpay.PaymentResultWithDataListener
import com.tencent.mmkv.MMKV
import io.appwrite.services.Functions
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import live.buddy.BuddyApp.Companion.client
import live.buddycall.chat.BuildConfig
import live.buddycall.chat.R
import org.greenrobot.eventbus.EventBus
import org.json.JSONObject
import timber.log.Timber

class PackagesActivity : AppCompatActivity(), CFCheckoutResponseCallback, PaymentResultWithDataListener {

  private lateinit var rvPackages: EpoxyRecyclerView
  private lateinit var walletController: WalletController
  private val spanCount = 3
  private var currentPurchaseItem: Package? = null
  private lateinit var tvSupport: TextView
  private lateinit var tvWallet: TextView
  private lateinit var progressBar: ProgressBar

  private lateinit var paymentLoadingLayout: RelativeLayout
  private lateinit var paymentSuccessLayout: RelativeLayout
  private lateinit var tvPaymentStatusMessage: TextView

  private var checkout: Checkout? = null

  companion object {
    const val ARG_PRICE = "ARG_PRICE"
    const val ARG_COINS = "ARG_COINS"
    const val ARG_PACKAGE_ID = "ARG_PACKAGE_ID"

    fun start(context: android.content.Context) {
      val intent = Intent(context, PackagesActivity::class.java)
      context.startActivity(intent)
    }

    fun startWithPackage(context: Context, price: Int, coins: Int, packageId: String) {
      val intent = Intent(context, PackagesActivity::class.java)
      intent.putExtra(ARG_PRICE, price)
      intent.putExtra(ARG_COINS, coins)
      intent.putExtra(ARG_PACKAGE_ID, packageId)
      context.startActivity(intent)
    }
  }

  override fun onBackPressed() {
    if (paymentLoadingLayout.isVisible()) {
      return
    }
    super.onBackPressed()
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
    setContentView(R.layout.activity_packages)
    WindowCompat.setDecorFitsSystemWindows(window, false)
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

    if (savedInstanceState != null && currentPurchaseItem == null) {
        try {
          val json = savedInstanceState.getString("current_purchase_item_json")
          if (!json.isNullOrEmpty()) {
            currentPurchaseItem = Gson().fromJson(json, Package::class.java)
            Timber.i("Current purchase item restored: $currentPurchaseItem")
          }
        } catch (e: Exception) {
          Timber.e("Failed to parse currentPurchaseItem from bundle: ${e.message}")
        }
    }

    initUI()
    try {
      CFPaymentGatewayService.getInstance().setCheckoutCallback(this)
    } catch (e: CFException) {
      Timber.e(e.message)
      e.printStackTrace()
    }

    try {
      checkout = Checkout()
      if (BuildConfig.DEBUG) {
        checkout?.setKeyID("rzp_test_AHrKZOqGXdYkTk")
      } else {
        checkout?.setKeyID("rzp_live_MUMaHv38wPDZeJ")
      }
    } catch (exception: Exception) {
      Timber.e(exception)
    }
  }

  @SuppressLint("SetTextI18n")
  private fun initUI() {
    rvPackages = findViewById(R.id.rvPackages)
    tvSupport = findViewById(R.id.tvSupport)
    tvWallet = findViewById(R.id.tvWallet)
    progressBar = findViewById(R.id.progressBar)
    paymentLoadingLayout = findViewById(R.id.paymentLoading)
    paymentSuccessLayout = findViewById(R.id.paymentSuccessLayout)
    tvPaymentStatusMessage = findViewById(R.id.tvPaymentStatusMessage)

    IntroUtil.setSupportLink(tvSupport, this)

    tvWallet.animateTextChangeWithColor(Storage.getUserBalance().toInt())

    findViewById<ImageView>(R.id.ivBack).setOnClickListener { finish() }

    val otherPrice = intent.getIntExtra(ARG_PRICE, 0)
    val otherCoins = intent.getIntExtra(ARG_COINS, 0)
    val packageId = intent.getStringExtra(ARG_PACKAGE_ID)
    if (otherPrice > 0 && otherCoins > 0 && !packageId.isNullOrEmpty()) {
      rvPackages.disableWithAlphaDarker()
      paymentLoadingLayout.visible()
      tvPaymentStatusMessage.text = "Processing Payment\nPlease Wait"
      currentPurchaseItem =
        Package(id = packageId.toInt(), final_price = otherPrice, coins = otherCoins)
      initPurchase(otherPrice, otherCoins)
    }

    walletController = WalletController { packageItem ->
      if (paymentLoadingLayout.isVisible()) {
        return@WalletController
      }
      rvPackages.disableWithAlphaDarker()
      paymentLoadingLayout.visible()
      tvPaymentStatusMessage.text = "Processing Payment\nPlease Wait"
      currentPurchaseItem = packageItem
      initPurchase(packageItem.final_price, packageItem.coins)
    }

    val gridLayoutManager = GridLayoutManager(this, spanCount)
    walletController.spanCount = spanCount
    gridLayoutManager.spanSizeLookup = walletController.spanSizeLookup

    rvPackages.apply {
      setControllerAndBuildModels(walletController)
      layoutManager = gridLayoutManager
    }

    PackagesManager().fetchPackages { packages ->
      walletController.showPackages(packages)
      progressBar.gone()
    }
  }

  private fun initPurchase(price: Int, coins: Int) {
    if (Storage.isRazorPayEnabled()) {
      lifecycleScope.launch {
        try {
          val functions = Functions(client)
          val response =
            functions.createExecution(
              functionId = "68387e2b001cf8a8816c",
              headers =
                mapOf(
                  "env" to if (BuildConfig.DEBUG) "dev" else "prod",
                  "amount" to price,
                  "customer-id" to Storage.getUserId(),
                  "coins" to if (Storage.shouldCreditFromFE()) "" else coins,
                  "customer-phone" to Storage.getUserPhoneNumber(),
                ),
            )
          if (response.status == "failed" || response.responseStatusCode == 500L) {
            Timber.e("Server could not process your request, Please try again later")
            shortToast("Server could not process your request, Please try again later.")
            return@launch
          }
          val responseBody = JSONObject(response.responseBody)
          Timber.i("Response: $responseBody")
          val orderId = responseBody.optString("order_id")
          val amount = responseBody.optLong("amount")

          if (orderId.isNullOrEmpty()) {
            Timber.e("Order ID is null")
            shortToast("Server could not process your request, Please try again later.")
            finish()
            return@launch
          }

          currentPurchaseItem = currentPurchaseItem?.copy(orderId = orderId)

          val options = JSONObject()
          options.put("name", "BuddyCall")
          options.put("amount", amount)
          options.put("currency", "INR")
          options.put("image", "https://res.cloudinary.com/dobwxe8tk/image/upload/v1748567427/buddy_az4ftj.webp")
          options.put("theme.color", "#1E1E1E")

          val retryObj = JSONObject()
          retryObj.put("enabled", true)
          retryObj.put("max_count", 4)
          options.put("retry", retryObj)

          val prefill = JSONObject()
          prefill.put("contact", Storage.getUserId())
          prefill.put("email", "dev_" + currentPurchaseItem?.coins + "@gmail.com")

          options.put("prefill",prefill)
          checkout?.open(this@PackagesActivity, options)

        } catch (ex: Exception) {
          Timber.e("Failed to process payment: ${ex.message}")
          shortToast("Failed to initiate payment due to: ${ex.message}")
          finish()
        }
      }
    } else {
      lifecycleScope.launch {
        try {
          val functions = Functions(client)
          val response =
            functions.createExecution(
              functionId = "67a8876300007f421e6a",
              headers =
                mapOf(
                  "env" to if (BuildConfig.DEBUG) "dev" else "prod",
                  "amount" to price,
                  "customer-id" to Storage.getUserId(),
                  "coins" to if (Storage.shouldCreditFromFE()) "" else coins,
                  "customer-phone" to Storage.getUserPhoneNumber(),
                ),
            )
          if (response.status == "failed" || response.responseStatusCode == 500L) {
            Timber.e("Server could not process your request, Please try again later")
            shortToast("Server could not process your request, Please try again later.")
            return@launch
          }

          val responseBody = JSONObject(response.responseBody)
          val sessionId = responseBody.optJSONObject("result")?.optString("payment_session_id")
          val orderId = responseBody.optJSONObject("result")?.optString("order_id")
          if (sessionId.isNullOrEmpty() || orderId.isNullOrEmpty()) {
            Timber.e("Session ID or Order ID is null: $sessionId, $orderId")
            shortToast("Server could not process your request, Please try again later.")
            finish()
            return@launch
          }

          val serverResponse = response.responseBody
          Timber.i("Purchase response: $serverResponse")

          val cfSession = CFSession.CFSessionBuilder()
            .setEnvironment(if (BuildConfig.DEBUG) CFSession.Environment.SANDBOX else CFSession.Environment.PRODUCTION)
            .setPaymentSessionID(sessionId)
            .setOrderId(orderId)
            .build()

          val cfTheme = CFIntentTheme.CFIntentThemeBuilder()
            .setBackgroundColor("#FFFFFF")
            .setPrimaryTextColor("#1E1E1E")
            .build()

          val cfupiIntentCheckout = CFUPIIntentCheckout.CFUPIIntentBuilder()
            .build()

          val cfupiIntentCheckoutPayment = CFUPIIntentCheckoutPayment.CFUPIIntentPaymentBuilder()
            .setSession(cfSession)
            .setCfUPIIntentCheckout(cfupiIntentCheckout)
            .setCfIntentTheme(cfTheme)
            .build()

          CFPaymentGatewayService.getInstance().doPayment(this@PackagesActivity, cfupiIntentCheckoutPayment)
        } catch (ex: Exception) {
          Timber.e("Failed to process payment: ${ex.message}")
          shortToast("Failed to initiate payment due to: ${ex.message}")
          finish()
        }
      }
    }
  }

  override fun onSaveInstanceState(outState: Bundle) {
    super.onSaveInstanceState(outState)
    currentPurchaseItem?.let {
      val packageJson = Gson().toJson(it)
      outState.putString("current_purchase_item_json", packageJson)
    }
  }

  override fun onPaymentVerify(orderID: String) {
    Timber.i("onPaymentVerify: $orderID")
    lifecycleScope.launch {
      try {
        paymentLoadingLayout.visible()
        tvPaymentStatusMessage.text = "Verifying Payment\n\nPlease do not navigate away from this page"

        val functions = Functions(client)
        val response =
          functions.createExecution(
            functionId = "67aa9a8c0003ab7cda14",
            headers =
              mapOf(
                "order-id" to orderID,
                "user-id" to Storage.getUserId(),
                "write-credits" to if (Storage.shouldCreditFromFE()) "false" else "true",
                "coins" to currentPurchaseItem?.coins.toString(),
                "env" to if (BuildConfig.DEBUG) "dev" else "prod",
              ),
          )
        if (response.status == "failed" || response.responseStatusCode == 500L) {
          AnalyticsWrapper.paymentFailed(
            "Our server error, status failed or 500",
            currentPurchaseItem?.id.toString(),
            orderID,
            currentPurchaseItem?.final_price.toString(),
          )
          Timber.e("Server could not verify your request, Please try again later")
          shortToast("Server could not verify your request, Please try again later.")
          finish()
          return@launch
        }
        val serverResponse = response.responseBody
        Timber.i("Verification response: $serverResponse")
        val responseBody = JSONObject(response.responseBody)
        val orderStatus = responseBody.optJSONObject("result")?.optString("payment_status")
        if (orderStatus?.toLowerCase(Locale.ROOT) == "success") {
          val currentRechargeCount = Storage.getRechargeCount()
          MMKV.defaultMMKV().encode(Storage.RECHARGE_COUNT, currentRechargeCount + 1)

          lifecycleScope.launch {
            currentPurchaseItem?.let {
              val userId = Storage.getUserId()
              UserManager.updateUserCoins(
                orderID = orderID,
                userId = userId,
                coins = it.coins.toLong(),
                packageAmount = it.final_price.toLong(),
                packageId = it.id.toString(),
                packageHighlightText = it.highlight_text,
              )
              paymentLoadingLayout.gone()
              paymentSuccessLayout.visible()
              val message =
                """
                Successful Payment
                
                ${it.coins} coins added to your account
              """
                  .trimIndent()
              tvPaymentStatusMessage.text = message
            }
            BuddyApp.instance.startPaymentCoolDownJob()
            EventBus.getDefault().postSticky(Dashboard.FeedEvents.RefreshFeedEvent(currentPurchaseItem?.coins ?: 0, currentPurchaseItem?.final_price?: 0))
            delay(5000)
            finish()
          }
        } else {
          AnalyticsWrapper.paymentFailed(
            "Order status was not SUCCESS",
            currentPurchaseItem?.id.toString(),
            orderID,
            currentPurchaseItem?.final_price.toString(),
          )
          shortToast("Failed to verify order")
          Timber.e("Failed to verify order for status: $responseBody")
          finish()
        }
      } catch (exception: Exception) {
        AnalyticsWrapper.paymentFailed(
          "Exception during verifying payments: ${exception.message}",
          currentPurchaseItem?.id.toString(),
          orderID,
          currentPurchaseItem?.final_price.toString(),
        )
        shortToast("Failed to verify payment")
        Timber.e("Exception during verifying payments: ${exception.message}")
        finish()
      }
    }
  }

  override fun onPaymentFailure(cfErrorResponse: CFErrorResponse, orderID: String) {
    AnalyticsWrapper.paymentFailed(
      cfErrorResponse.message,
      currentPurchaseItem?.id.toString(),
      orderID,
      currentPurchaseItem?.final_price.toString(),
    )
    rvPackages.enableWithAlpha()
    paymentLoadingLayout.gone()
    shortToast(
      """
      Payment failed with error: ${cfErrorResponse.message}
    """
        .trimIndent()
    )
    Timber.e("onPaymentFailure: ${cfErrorResponse.message} || $orderID")
    lifecycleScope.launch {
      try {
        val functions = Functions(client)
        val response =
          functions.createExecution(
            functionId = "67bece8800198b548b26",
            headers =
              mapOf(
                "message" to
                  "Failed to process payment %0A %0AReason: ${cfErrorResponse.message}%0AAmount: ${currentPurchaseItem?.final_price}%0AOrderID: $orderID",
                "env" to if (BuildConfig.DEBUG) "dev" else "prod",
              ),
          )
        if (response.status == "failed" || response.responseStatusCode == 500L) {
          Timber.e("Could not send failure message to server")
          return@launch
        }
      } catch (exception: Exception) {
        Timber.e("Could not send failure message to server: ${exception.message}")
      }
    }
  }

  override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
    val paymentId = razorpayPaymentId
    val orderID = currentPurchaseItem?.orderId ?: "NA"

    Timber.i("""
      OnPayment Success
      PaymentID: $paymentId
      OrderID: $orderID
    """.trimIndent())
    lifecycleScope.launch {
      try {
        paymentLoadingLayout.visible()
        tvPaymentStatusMessage.text = "Verifying Payment\n\nPlease do not navigate away from this page"

        val functions = Functions(client)
        val response =
          functions.createExecution(
            functionId = "6838fa900016706b129a",
            headers =
              mapOf(
                "order-id" to orderID,
                "payment-id" to paymentId,
                "user-id" to Storage.getUserId(),
                "coins" to currentPurchaseItem?.coins.toString(),
                "amount" to currentPurchaseItem?.final_price,
                "env" to if (BuildConfig.DEBUG) "dev" else "prod",
              ),
          )
        if (response.status == "failed" || response.responseStatusCode == 500L) {
          AnalyticsWrapper.paymentFailed(
            "Our server error, status failed or 500",
            currentPurchaseItem?.id.toString(),
            orderID,
            currentPurchaseItem?.final_price.toString(),
          )
          Timber.e("Server could not verify your request, Please try again later")
          shortToast("Server could not verify your request, Please try again later.")
          finish()
          return@launch
        }
        val serverResponse = response.responseBody
        Timber.i("Verification response: $serverResponse")
        println("Verification response: $serverResponse")
        val responseBody = JSONObject(response.responseBody)
        val orderStatus = responseBody.optJSONObject("result")?.optString("status")
        if (orderStatus?.toLowerCase(Locale.ROOT) == "captured") {
          val currentRechargeCount = Storage.getRechargeCount()
          MMKV.defaultMMKV().encode(Storage.RECHARGE_COUNT, currentRechargeCount + 1)

          lifecycleScope.launch {
            currentPurchaseItem?.let {
              val userId = Storage.getUserId()
              UserManager.updateUserCoins(
                orderID = orderID,
                userId = userId,
                coins = it.coins.toLong(),
                packageAmount = it.final_price.toLong(),
                packageId = it.id.toString(),
                packageHighlightText = it.highlight_text,
              )
              paymentLoadingLayout.gone()
              paymentSuccessLayout.visible()
              val message =
                """
                Successful Payment
                
                ${it.coins} coins added to your account
              """
                  .trimIndent()
              tvPaymentStatusMessage.text = message
            }
            BuddyApp.instance.startPaymentCoolDownJob()
            EventBus.getDefault().postSticky(Dashboard.FeedEvents.RefreshFeedEvent(currentPurchaseItem?.coins ?: 0, currentPurchaseItem?.final_price?: 0))
            delay(5000)
            finish()
          }
        } else {
          AnalyticsWrapper.paymentFailed(
            "Order status was not SUCCESS",
            currentPurchaseItem?.id.toString(),
            orderID,
            currentPurchaseItem?.final_price.toString(),
          )
          longToast("Failed to verify order: $responseBody")
          Timber.e("Failed to verify order for status: $responseBody")
          finish()
        }
      } catch (exception: Exception) {
        AnalyticsWrapper.paymentFailed(
          "Exception during verifying payments: ${exception.message}",
          currentPurchaseItem?.id.toString(),
          orderID,
          currentPurchaseItem?.final_price.toString(),
        )
        longToast("Failed to verify payment: ${exception.message}")
        Timber.e("Exception during verifying payments: ${exception.message}")
        finish()
      }
    }
  }

  override fun onPaymentError(errorCode: Int, response: String?, paymentData: PaymentData?) {
    Timber.i("onPayment Error Razorpay: $errorCode || $response || ${paymentData.toString()}")

    AnalyticsWrapper.paymentFailed(
      response.toString(),
      currentPurchaseItem?.id.toString(),
      paymentData?.orderId.toString(),
      currentPurchaseItem?.final_price.toString(),
    )
    rvPackages.enableWithAlpha()
    paymentLoadingLayout.gone()
    shortToast(
      """
      Payment failed with error code: $errorCode
    """
        .trimIndent()
    )
    Timber.e("onPaymentFailure: ${response.toString()} || ${paymentData?.orderId.toString()}")
    lifecycleScope.launch {
      try {
        val functions = Functions(client)
        val response =
          functions.createExecution(
            functionId = "67bece8800198b548b26",
            headers =
              mapOf(
                "message" to
                        "Failed to process payment %0A %0AReason: ${response.toString()}%0AAmount: ${currentPurchaseItem?.final_price}%0AOrderID: ${paymentData?.orderId}",
                "env" to if (BuildConfig.DEBUG) "dev" else "prod",
              ),
          )
        if (response.status == "failed" || response.responseStatusCode == 500L) {
          Timber.e("Could not send failure message to server")
          return@launch
        }
      } catch (exception: Exception) {
        Timber.e("Could not send failure message to server: ${exception.message}")
      }
    }
  }
}
