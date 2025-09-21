package live.videocall

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.graphics.toColorInt
import androidx.core.view.WindowCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.auth.api.phone.SmsRetriever

import com.google.android.material.textfield.TextInputEditText
import com.msg91.sendotp.OTPWidget
import com.truecaller.android.sdk.oAuth.CodeVerifierUtil
import com.truecaller.android.sdk.oAuth.TcOAuthCallback
import com.truecaller.android.sdk.oAuth.TcOAuthData
import com.truecaller.android.sdk.oAuth.TcOAuthError
import com.truecaller.android.sdk.oAuth.TcSdk
import com.truecaller.android.sdk.oAuth.TcSdkOptions
import io.appwrite.services.Functions
import java.io.IOException
import java.math.BigInteger
import java.security.SecureRandom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import live.videocall.BestieApp.Companion.client
import live.videocall.IntroUtil.setPrivacyPolicyLink
import live.videocall.Validator.validatePhoneNumber
import live.videocall.chat.BuildConfig
import live.videocall.chat.BytemaskConfig
import live.videocall.chat.R
import com.otpview.OTPListener
import com.otpview.OTPTextView
import okhttp3.Call
import okhttp3.Callback
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.json.JSONObject
import timber.log.Timber

class LoginActivity : AppCompatActivity(), TcOAuthCallback {
    private lateinit var llPhoneNumber: LinearLayout
    private lateinit var edtPhoneNumber: EditText
    private lateinit var otpView: OTPTextView
    private lateinit var tvPhone: TextView
    private lateinit var checkBox: CheckBox

    var otpFields = emptyList<EditText>()
    private var otpValues = ""

    private var btnRequestOTP: ButtonLoading? = null
    private var btnVerify: ButtonLoading? = null

    private lateinit var onOTPLayout: RelativeLayout
    private lateinit var btnResendOTP: TextView
    private lateinit var autoFetchingOTPText: TextView
    private lateinit var otpProgressBar: ProgressBar

    private var otpCountdownJob: Job? = null
    private val timeout = 1000L

    private var stateRequested = ""
    private var codeVerifier = ""

    private var phoneHintJob: Job? = null

    private var widgetId = "35667a69527a343230363234"
    private var tokenAuth = "457204TiAuBpZq8qDG685f7be3P1"
    private var messageId = ""

    private lateinit var smsBroadcastReceiver: SMSBroadcastReceiver

    companion object {
        fun start(context: Context) {
            val intent = Intent(context, LoginActivity::class.java)
            context.startActivity(intent)
        }
    }

    private fun startSMSRetriever() {
        val client = SmsRetriever.getClient(this)
        val task = client.startSmsRetriever()

        task.addOnSuccessListener {
            // SMS Retriever started successfully
            Timber.d("SMS Retriever started")
        }

        task.addOnFailureListener {
            // Failed to start SMS Retriever
            Timber.e("Failed to start SMS Retriever")
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        TcSdk.clear()
        btnRequestOTP?.cleanUp()
        btnRequestOTP?.clearAnimation()
        btnRequestOTP = null
    }

    override fun onStart() {
        super.onStart()
        EventBus.getDefault().register(this)
        val intentFilter = IntentFilter(SmsRetriever.SMS_RETRIEVED_ACTION)
        ContextCompat.registerReceiver(
            this,
            smsBroadcastReceiver,
            intentFilter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onStop() {
        EventBus.getDefault().unregister(this)
        super.onStop()
        unregisterReceiver(smsBroadcastReceiver)
    }

    @Subscribe
    fun onOTPReceived(event: SMSBroadcastReceiver.OTP) {
        Timber.i("OTP received: ${event.otp}")
        try {
            otpView.setOTP(event.otp)
        } catch (_: Exception) {
        }
        //otpView.setText(event.otp)
        verifyOTP()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupUI()
        setupListeners()
        initTruecallerSDK()

        smsBroadcastReceiver = SMSBroadcastReceiver()

        startSMSRetriever()
    }

    private fun initTruecallerSDK() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                if (!Storage.isTruecallerEnabled()) {
                    Timber.i("Truecaller SDK is not enabled")
                    return@launch
                }

                val tcSdkOptions =
                    TcSdkOptions.Builder(this@LoginActivity, this@LoginActivity)
                        .buttonColor("#298DFF".toColorInt())
                        .buttonTextColor("#000000".toColorInt())
                        .loginTextPrefix(TcSdkOptions.LOGIN_TEXT_PREFIX_TO_CONTINUE)
                        .ctaText(TcSdkOptions.CTA_TEXT_CONTINUE)
                        .buttonShapeOptions(TcSdkOptions.BUTTON_SHAPE_ROUNDED)
                        .footerType(TcSdkOptions.FOOTER_TYPE_SKIP)
                        .sdkOptions(TcSdkOptions.OPTION_VERIFY_ONLY_TC_USERS)
                        .build()
                TcSdk.init(tcSdkOptions)

                if (TcSdk.getInstance().isOAuthFlowUsable) {
                    phoneHintJob?.cancel()
                    stateRequested = BigInteger(130, SecureRandom()).toString(32)
                    TcSdk.getInstance().setOAuthState(stateRequested)
                    TcSdk.getInstance().setOAuthScopes(arrayOf("phone"))
                    codeVerifier = CodeVerifierUtil.generateRandomCodeVerifier()
                    val codeChallenge = CodeVerifierUtil.getCodeChallenge(codeVerifier)
                    codeChallenge?.let { TcSdk.getInstance().setCodeChallenge(it) }
                        ?: Timber.e("Code challenge is null, cannot proceed!")
                    TcSdk.getInstance().getAuthorizationCode(this@LoginActivity)
                    AnalyticsWrapper.viewedTruecallerBottomSheet()
                }
            } catch (exception: Exception) {
                Timber.e("Failed to initialize Truecaller SDK: $exception")
            }
        }
    }

    private fun setupUI() {
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContentView(R.layout.activity_login)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        llPhoneNumber = findViewById(R.id.llPhoneNumber)
        edtPhoneNumber = findViewById(R.id.edtPhoneNumber)
        btnRequestOTP = findViewById(R.id.btnRequestOTP)
        btnVerify = findViewById(R.id.btnVerify)
        otpView = findViewById(R.id.otp_view)
        onOTPLayout = findViewById(R.id.onOTPLayout)
        btnResendOTP = findViewById(R.id.btnResendOTP)
        autoFetchingOTPText = findViewById(R.id.tvAutoReadOTP)
        otpProgressBar = findViewById(R.id.otpProgressBar)
        tvPhone = findViewById(R.id.tvPhone)
        checkBox = findViewById(R.id.cbLockHint)

        setPrivacyPolicyLink(checkBox, this)
        //findViewById<ImageView>(R.id.ivBack).setOnClickListener { finish() }
    }

    private fun setupListeners() {
        otpView.otpListener = object : OTPListener {
            override fun onInteractionListener() {

            }

            override fun onOTPComplete(otp: String) {
                otpValues = otp
                otpView.hideKeyboard(this@LoginActivity)
                otpProgressBar.gone()
                autoFetchingOTPText.gone()
            }
        }

        edtPhoneNumber.onFocusChangeListener = View.OnFocusChangeListener { _, hasFocus ->
            llPhoneNumber.setBackgroundResource(
                if (hasFocus) R.drawable.edt_bg_focused
                else R.drawable.edt_bg_default
            )
        }

        btnRequestOTP?.setOnClickListener {
            if (checkBox.isChecked) requestOTP()
            else shortToast("Check agree to continue.")
        }

        btnResendOTP.setOnClickListener {
            // Handle resend OTP click
            if (btnResendOTP.text.toString().equals(getString(R.string.resend_code))) {
                AnalyticsWrapper.clickedResendOTPEvent(edtPhoneNumber.text.toString().trim())
                btnResendOTP.text = ""
                validateAndRequestOTP()
                shortToast("OTP resent")
            }
        }

        btnVerify?.setOnClickListener {
            if (otpValues.isEmpty()) {
                shortToast("Please enter OTP")
            } else {
                verifyOTP()
            }
        }
    }

    private fun requestOTP() {
        /*edtPhoneNumber.hideKeyboard(this)
        if (BuildConfig.DEBUG) {
            verifyOTP()
            return
        }*/

        validateAndRequestOTP()
    }

    private fun verifyOTP() {
        autoFetchingOTPText.gone()
        otpProgressBar.gone()

        btnVerify?.setLoading(true)
        createUser(edtPhoneNumber.text.toString().trim())
    }

    @SuppressLint("SetTextI18n")
    private fun validateAndRequestOTP() {
        if (!validatePhoneNumber(edtPhoneNumber.text.toString())) {
            shortToast("Please enter a valid phone number.")
            return
        }

        tvPhone.setText("+91 " + edtPhoneNumber.text.toString())

        AnalyticsWrapper.loginInitiatedEvent(edtPhoneNumber.text.toString().trim())

        btnRequestOTP?.setLoading(true)

        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    OTPWidget.sendOTP(
                        widgetId,
                        tokenAuth,
                        "91" + edtPhoneNumber.text.toString().trim()
                    )
                } catch (e: Exception) {
                    Timber.e("Exception sending OTP: ${e.message}")
                    return@withContext """{"type":"error"}"""
                }
            }

            Timber.i("OTP result: $result")
            if (JSONObject(result).optString("type") == "error") {
                shortToast("Failed to send OTP")
                btnRequestOTP?.setLoading(false)
                btnResendOTP.text = getString(R.string.resend_code)
                return@launch
            }

            if (JSONObject(result).has("message") && JSONObject(result).optString("type") == "success") {
                messageId = JSONObject(result).optString("message")
            }

            //delay(2000)
            //otpView.slideVisibility(true)

            //btnRequestOTP?.setText("Verify")
            btnRequestOTP?.setLoading(false)
            otpView.requestFocus()

            onOTPLayout.isVisible = true
            autoFetchingOTPText.visible()
            otpProgressBar.visible()

            startOTPCountdown()

            //delay(1000)
            otpView.requestFocus()
        }
    }

    private fun startOTPCountdown() {
        otpCountdownJob =
            lifecycleScope.launch {
                repeat(20) {
                    delay(1000)
                    btnResendOTP.text =
                        if (it == 19) {
                            btnResendOTP.setTextColor(getColor(R.color.color_theme))
                            getString(R.string.resend_code)
                        } else {
                            btnResendOTP.setTextColor(getColor(R.color.white))
                            "Resend in ${20 - it}s"
                        }
                    btnResendOTP.isEnabled = true
                }
            }
    }

    private fun createUser(phoneNumber: String, isTruecaller: Boolean = false) {
        lifecycleScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    if (phoneNumber == "6666666666" && otpValues == "123456"
                    ) {

                    } else {
                        try {
                            OTPWidget.verifyOTP(
                                widgetId,
                                tokenAuth,
                                messageId,
                                otpValues
                            )
                        } catch (e: Exception) {
                            Timber.e("Exception verifying OTP: ${e.message}")
                            return@withContext """{"type":"error"}"""
                        }
                    }

                }
                Timber.i("OTP Verify Result: $result")

                val functions = Functions(client)
                val response =
                    functions.createExecution(
                        functionId = BytemaskConfig.loginFunctionID,
                        headers =
                            mapOf(
                                "user-phone-number" to phoneNumber,
                                "country-code" to "+91",
                                "advert-id" to Storage.getAdvertisingId(),
                                "device-class" to Storage.getDevicePerfClass().toString(),
                                "env" to if (BuildConfig.DEBUG) "dev" else "prod",
                            ),
                    )

                if (response.status == "failed" || response.responseStatusCode == 500L) {
                    btnVerify?.setLoading(false)
                    Timber.e(
                        "Server could not process your request for login, Please try again later: $phoneNumber"
                    )
                    shortToast("Server could not process your request, Please try again later.")
                    //btnRequestOTP.revertAnimation()
                    AnalyticsWrapper.loginFailedEvent(
                        edtPhoneNumber.text.toString().trim(),
                        "Server could not process your request for login, Please try again later: $phoneNumber",
                    )
                    return@launch
                }

                val serverResponse = response.responseBody
                Timber.i("Login response: $serverResponse")

                UserManager.validateAndNavigate(
                    phoneNumber,
                    serverResponse,
                    this@LoginActivity,
                    isTruecaller
                )
                btnVerify?.setLoading(false)
            } catch (e: Exception) {
                btnVerify?.setLoading(false)
                AnalyticsWrapper.loginFailedEvent(
                    edtPhoneNumber.text.toString().trim(),
                    e.message.toString(),
                )
                Timber.e("Exception creating user during login: ${e.message}")
            }
        }
    }


    @Deprecated(
        "This method has been deprecated in favor of using the Activity Result API\n      which brings increased type safety via an {@link ActivityResultContract} and the prebuilt\n      contracts for common intents available in\n      {@link androidx.activity.result.contract.ActivityResultContracts}, provides hooks for\n      testing, and allow receiving results in separate, testable classes independent from your\n      activity. Use\n      {@link #registerForActivityResult(ActivityResultContract, ActivityResultCallback)}\n      with the appropriate {@link ActivityResultContract} and handling the result in the\n      {@link ActivityResultCallback#onActivityResult(Object) callback}."
    )
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == TcSdk.SHARE_PROFILE_REQUEST_CODE) {
            TcSdk.getInstance().onActivityResultObtained(this, requestCode, resultCode, data)
        }
    }

    override fun onFailure(tcOAuthError: TcOAuthError) {
        Timber.e("OAuth failure occurred: $tcOAuthError")
    }

    override fun onSuccess(tcOAuthData: TcOAuthData) {
        Timber.i("""$tcOAuthData""".trimIndent())
        try {
            requestToken(tcOAuthData.authorizationCode)
        } catch (e: Exception) {
            Timber.e("Truecaller onSuccess failed with exception: $e")
        }
    }

    override fun onVerificationRequired(tcOAuthError: TcOAuthError?) {
        Timber.e("Verification required due to OAuth error: $tcOAuthError")
    }

    fun requestToken(authorizationCode: String) {
        val client = OkHttpClient()

        val formBody =
            FormBody.Builder()
                .add("grant_type", "authorization_code")
                .add("client_id", "x319k8lyitqbooyg5hfo7a1ssou1dgssjvcqoivwc3e")
                .add("code", authorizationCode)
                .add("code_verifier", codeVerifier)
                .build()

        val request =
            Request.Builder()
                .url("https://oauth-account-noneu.truecaller.com/v1/token")
                .post(formBody)
                .addHeader("Content-Type", "application/x-www-form-urlencoded")
                .build()

        client
            .newCall(request)
            .enqueue(
                object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        Timber.e("Failed to retrieve token: onFailure - ${e.message}")
                    }

                    override fun onResponse(call: Call, response: Response) {
                        response.use {
                            if (!it.isSuccessful) {
                                Timber.e("Failed to retrieve token: ${response.code} ${response.message}")
                            } else {
                                val responseBody = response.body?.string()
                                Timber.i("Token retrieval successful: $responseBody")
                                val token =
                                    JSONObject(responseBody.toString()).optString("access_token")
                                getUserInfo(token)
                            }
                        }
                    }
                })
    }

    fun getUserInfo(accessToken: String) {
        val client = OkHttpClient()

        val request =
            Request.Builder()
                .url("https://oauth-account-noneu.truecaller.com/v1/userinfo")
                .get()
                .addHeader("Authorization", "Bearer $accessToken")
                .build()

        client
            .newCall(request)
            .enqueue(
                object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        Timber.e("Failed to retrieve user info: onFailure - ${e.message}")
                    }

                    override fun onResponse(call: Call, response: Response) {
                        response.use {
                            if (!it.isSuccessful) {
                                Timber.e("Failed to user info: ${response.code} ${response.message}")
                            } else {
                                val responseBody = response.body?.string()
                                runOnUiThread {
                                    Timber.i("User info retrieval successful: $responseBody")
                                    val phoneNumber =
                                        JSONObject(responseBody.toString()).optString("phone_number")
                                    AnalyticsWrapper.loginSuccessfulWithTruecaller(phoneNumber)
                                    //btnRequestOTP.startAnimation()
                                    btnRequestOTP?.setLoading(true)
                                    createUser(
                                        phoneNumber.takeLast(
                                            maxOf(
                                                0,
                                                phoneNumber.length - 2
                                            )
                                        ), true
                                    )
                                }
                            }
                        }
                    }
                })
    }
}
