package live.videocall

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.airbnb.epoxy.EpoxyRecyclerView
import com.airbnb.lottie.LottieAnimationView
import com.github.squti.androidwaverecorder.RecorderState
import com.github.squti.androidwaverecorder.WaveRecorder
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.permissionx.guolindev.PermissionX
import com.tencent.mmkv.MMKV
import io.appwrite.services.Functions
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import live.videocall.BestieApp.Companion.client
import live.videocall.chat.BuildConfig
import live.videocall.chat.BytemaskConfig
import live.videocall.chat.R
import com.google.android.material.textfield.TextInputEditText
import timber.log.Timber
import java.util.Locale

class CreateHostActivity : AppCompatActivity() {
    private lateinit var audioPlayer: AudioPlayer
    private lateinit var hostsCarouselController: HostsCarouselController
    private lateinit var selectedImageID: String

    private lateinit var edtHostName: TextInputEditText
    private lateinit var edtAge: TextInputEditText
    private lateinit var hostPhoneNumber: TextView
    private lateinit var savedVoiceSampleLayout: RelativeLayout
    private lateinit var ivPlay: ImageView
    private var btnSubmit: ButtonLoading? = null

    private lateinit var chipRecordAudio: TextView
    private lateinit var languageChipGroup: ChipGroup

    private lateinit var cbTamil: Chip
    private lateinit var cbTelugu: Chip
    private lateinit var cbMalayalam: Chip
    private lateinit var cbKannada: Chip
    private lateinit var cbGujurati: Chip
    private lateinit var cbHindi: Chip

    private lateinit var mainLayout: LinearLayout

    private var selectedLanguage: String? = null
    private var selectedInterests: String? = null

    private var recordJob: Job? = null

    private var hasRecordedVoiceSample = false

    private lateinit var filePath: String
    private lateinit var waveRecorder: WaveRecorder

    private var isRecording = false

    private val debouncer = Debouncer(2000)
    private val throttler = Throttler(3000)

    override fun onDestroy() {
        super.onDestroy()
        btnSubmit?.cleanUp()
        btnSubmit?.clearAnimation()
        btnSubmit = null
    }

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, CreateHostActivity::class.java))
        }
    }

    fun containsOnlyNumbers(input: String): Boolean {
        return input.isNotEmpty() && input.matches(Regex("^[0-9]+$"))
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContentView(R.layout.activity_create_host)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        edtHostName = findViewById(R.id.ti_edt_name)
        hostPhoneNumber = findViewById(R.id.tvPhoneNumber)
        chipRecordAudio = findViewById(R.id.tvRecordAudio)
        mainLayout = findViewById(R.id.main)
        edtAge = findViewById(R.id.ti_edt_age)
        languageChipGroup = findViewById(R.id.chips_group_language)
        savedVoiceSampleLayout = findViewById(R.id.savedVoiceSampleLayout)
        ivPlay = findViewById(R.id.ivPlay)
        btnSubmit = findViewById(R.id.btnSubmit)

        cbKannada = findViewById(R.id.cbKannada)
        cbGujurati = findViewById(R.id.cbGujurati)
        cbHindi = findViewById(R.id.cbHindi)
        cbTamil = findViewById(R.id.cbTamil)
        cbMalayalam = findViewById(R.id.cbMalayalam)
        cbTelugu = findViewById(R.id.cbTelugu)

        Storage.getSupportedLanguages().forEach {
            if (it.name.toLowerCase(Locale.ROOT).contains("kannada")) {
                cbKannada.visible()
            } else if (it.name.toLowerCase(Locale.ROOT).contains("gujurati")) {
                cbGujurati.visible()
            } else if (it.name.toLowerCase(Locale.ROOT).contains("hindi")) {
                cbHindi.visible()
            } else if (it.name.toLowerCase(Locale.ROOT).contains("tamil")) {
                cbTamil.visible()
            } else if (it.name.toLowerCase(Locale.ROOT).contains("malayalam")) {
                cbMalayalam.visible()
            }
        }

        filePath = filesDir.absolutePath + "/${Storage.getUserId()}_voice_sample.wav"
        waveRecorder = WaveRecorder(filePath)
        audioPlayer = AudioPlayer()

        edtAge.addTextChangedListener(
            object : TextWatcher {
                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) {
                }

                @SuppressLint("SetTextI18n")
                override fun onTextChanged(
                    input: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {
                    debouncer.publish {
                        if (input.toString().length == 2 || input.toString().length == 1) {
                            if (!containsOnlyNumbers(input.toString())) {
                                shortToast("Age must be a number")
                            } else {
                                if (input.toString().toInt() < 18) {
                                    edtAge.hideKeyboard(this@CreateHostActivity)
                                    edtAge.setText("")
                                    edtAge.error = "You must be at least 18 years old to continue"
                                }
                            }
                        }
                    }
                }

                override fun afterTextChanged(s: Editable?) {}
            }
        )

        ivPlay.setOnClickListener {
            audioPlayer.playStopAudio(filePath) { isPlaying ->
                if (isPlaying) {
                    ivPlay.setImageResource(R.drawable.round_stop_circle_24)
                } else {
                    ivPlay.setImageResource(R.drawable.round_play_circle_24)
                }
            }
        }

        findViewById<ImageView>(R.id.ivBack).setOnClickListener { onBackPressed() }
        chipRecordAudio.setOnClickListener {
            val hasMicrophonePermission =
                PermissionX.isGranted(this, android.Manifest.permission.RECORD_AUDIO)
            if (!hasMicrophonePermission) {
                PermissionX.init(this)
                    .permissions(android.Manifest.permission.RECORD_AUDIO)
                    .onForwardToSettings { scope, deniedList ->
                        scope.showForwardToSettingsDialog(
                            deniedList,
                            "Please grant microphone permission to record your voice sample",
                            "Okay",
                            "Cancel",
                        )
                    }
                    .request { allGranted, grantedList, deniedList ->
                        if (allGranted) {
                            showRecordAudioDialog()
                        } else {
                            shortToast("Microphone permission is needed to record your voice sample")
                        }
                    }
            } else {
                showRecordAudioDialog()
            }
        }

        languageChipGroup.setOnCheckedChangeListener { group, checkedId ->
            val chip: Chip? = group.findViewById(checkedId)
            chip?.let { chipView -> selectedLanguage = chipView.text.toString() }
        }

        waveRecorder.onStateChangeListener = {
            Timber.d("RecorderState : $it")

            when (it) {
                RecorderState.RECORDING -> {}
                RecorderState.STOP -> {
                    Timber.d("Recording saved at $filePath")
                    savedVoiceSampleLayout.visible()
                }

                RecorderState.PAUSE -> {}
                RecorderState.SKIPPING_SILENCE -> {}
            }
        }

        btnSubmit?.setOnClickListener { submitHostData() }

        initHostsCarouselController()
    }

    fun hasSpecialCharacters(input: String): Boolean {
        val regex = Regex("[^a-zA-Z0-9\\s]")
        return regex.containsMatchIn(input)
    }

    private fun submitHostData() {
        val name = edtHostName.text.toString().trim()
        if (name.isEmpty()) {
            shortToast("Please enter your name")
            return
        }

        if (hasSpecialCharacters(name)) {
            shortToast("Name cannot contain special characters")
            return
        }

        if (name.matches(Regex("^\\d+$"))) {
            shortToast("Name cannot be only numbers")
            return
        }

        if (!name.matches(Regex(".*[a-zA-Z].*"))) {
            shortToast("Name must contain at least one letter")
            return
        }

        val age = edtAge.text.toString().replace(" years", "").trim()
        if (age.isEmpty()) {
            shortToast("Please enter your age")
            return
        }

        if (!containsOnlyNumbers(edtAge.text.toString())) {
            shortToast("Enter valid age")
            return
        }

        val ageVerification = edtAge.text.toString().replace(" years", "").trim()
        if (ageVerification.toInt() < 18) {
            shortToast("You must be at least 18 years old to continue")
            return
        }

        val selectedLanguage = selectedLanguage?.trim()
        if (selectedLanguage.isNullOrEmpty()) {
            shortToast("Please select a language")
            return
        }

        if (!hasRecordedVoiceSample) {
            shortToast("Please record your voice sample")
            return
        }

        if (!(::selectedImageID.isInitialized)) {
            shortToast("Please select an avatar")
            return
        }

        val selectedImage = selectedImageID

        Timber.i(
            """
            User ID: ${Storage.getUserId()}
            Host Name: $name
            Host Age: $age
            Selected Image: $selectedImage
            Selected Language: $selectedLanguage
            Voice Sample: $filePath
        """
                .trimIndent()
        )

        lifecycleScope.launch {
            try {
                btnSubmit?.setLoading(true)

                val functions = Functions(client)
                val response =
                    functions.createExecution(
                        functionId = BytemaskConfig.hostCreationFunctionID,
                        headers =
                            mapOf(
                                "env" to if (BuildConfig.DEBUG) "dev" else "prod",
                                "phone-number" to Storage.getUserId(),
                                "name" to name,
                                "age" to age,
                                "upi-id" to "",
                                "id" to Storage.getUserId(),
                                "call-token" to Storage.getStreamToken(),
                                "avatar" to selectedImage,
                                "language" to selectedLanguage,
                                "interests" to selectedInterests,
                                "country-code" to "+91",
                                "advert-id" to Storage.getAdvertisingId(),
                                "device-class" to Storage.getDevicePerfClass().toString(),
                            ),
                    )

                if (response.responseStatusCode == 501L) {
                    Timber.e("Error creating host: $response")
                    longToast("$name already exists, please try using a different name")
                    btnSubmit?.setLoading(false)
                    return@launch
                }

                if (response.status == "failed" || response.responseStatusCode == 500L) {
                    Timber.e("Error creating host: $response")
                    longToast("Server could not process your request: $response")
                    btnSubmit?.setLoading(false)
                    return@launch
                }

                MMKV.defaultMMKV().encode(Storage.VERIFYING_HOST, true)
                HostVerifyActivity.startAndUpload(this@CreateHostActivity, true)
                finishAffinity()
            } catch (e: Exception) {
                Timber.e("Error occurred while creating host: $e")
                longToast("Server could not process your request")
                btnSubmit?.setLoading(false)
                return@launch
            }
        }
    }

    override fun onBackPressed() {
        super.onBackPressed()
    }

    private fun showRecordAudioDialog() {
        if (selectedLanguage == null) {
            shortToast("Please select a language to continue recording")
            return
        }

        val welcomeBottomSheet = BottomSheetDialog(this)
        welcomeBottomSheet.setContentView(R.layout.bottom_sheet_audio_recording)

        val header = welcomeBottomSheet.findViewById<TextView>(R.id.voiceSampleHeader)
        val question = welcomeBottomSheet.findViewById<TextView>(R.id.voiceSampleQuestion)
        val lottieAnimationView =
            welcomeBottomSheet.findViewById<LottieAnimationView>(R.id.lottieAnimationView)
        welcomeBottomSheet.findViewById<ImageView>(R.id.ivClose)?.setOnClickListener {
            welcomeBottomSheet.dismiss()
        }

        val recordButton = welcomeBottomSheet.findViewById<ButtonLoading>(R.id.btnStartRecord)
        recordButton?.setOnClickListener {
            throttler.publish {
                if (isRecording) {
                    Timber.d("Recording finished")
                    hasRecordedVoiceSample = true
                    isRecording = false
                    waveRecorder.stopRecording()
                    welcomeBottomSheet.dismiss()
                    recordJob?.cancel()
                } else {
                    Timber.d("Recording started")
                    waveRecorder.startRecording()
                    isRecording = true
                    recordButton.setText("Ends in 14s")
                    recordButton.isEnabled = false
                    lottieAnimationView?.visible()

                    recordJob = lifecycleScope.launch {
                        repeat(15) {
                            if (isActive) {
                                if (it == 14) {
                                    Timber.d("Recording finished from timer")
                                    hasRecordedVoiceSample = true
                                    isRecording = false
                                    waveRecorder.stopRecording()
                                    welcomeBottomSheet.dismiss()
                                    recordJob?.cancel()
                                } else {
                                    recordButton.setText("Ends in ${14 - it}s")
                                }
                                delay(1000)
                            }
                        }
                    }
                }
            }
        }

        header?.text = Storage.getVoiceSampleHint(selectedLanguage!!).first
        question?.text =
            Storage.getVoiceSampleHint(selectedLanguage!!).second +
                    " \n\nPress record to begin."

        welcomeBottomSheet.show()

        welcomeBottomSheet.setOnDismissListener {
            recordJob?.cancel()
            isRecording = false
            mainLayout.animate().alpha(1f).setDuration(1000).start()
        }

        mainLayout.animate().alpha(0.1f).setDuration(1000).start()
    }

    private fun initHostsCarouselController() {
        hostsCarouselController = HostsCarouselController { selectedImage ->
            Timber.i("Selected Image: $selectedImage")
            selectedImageID = selectedImage
        }

        findViewById<EpoxyRecyclerView>(R.id.rvHosts).apply {
            setController(hostsCarouselController)

            val hostImages =
                AssetImageLoader.getAllImageUris(this@CreateHostActivity).toMutableList()
            val hostImageData = arrayListOf<HostsCarouselController.HostCarouselData>()

            hostImages.sortWith(compareBy { extractNumericPart(it) })
            hostImages.forEachIndexed { index, data ->
                hostImageData.add(
                    HostsCarouselController.HostCarouselData((index + 1).toString(), data, false)
                )
            }
            hostsCarouselController.addList(hostImageData.shuffled())
        }
    }

    private fun extractNumericPart(path: String): Int {
        val regex = """host_avt_(\d+)""".toRegex()
        return regex.find(path)?.groupValues?.get(1)?.toInt() ?: 0
    }
}
