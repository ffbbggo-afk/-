package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.data.database.AppDatabase
import com.example.data.database.RescueLog
import com.example.data.database.RescueRepository
import com.example.ui.AppTab
import com.example.ui.ChefRescueViewModel
import com.example.ui.ChefRescueViewModelFactory
import com.example.ui.DisasterLevel
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: ChefRescueViewModel
    private lateinit var textToSpeech: TextToSpeech
    private var speechRecognizer: SpeechRecognizer? = null
    private var isSpeechRecognizerActive = false

    // Live listening state for speech UI
    private val isListeningState = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1. Initialize Database, Repository, and ViewModel
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = RescueRepository(database.rescueDao())
        viewModel = ViewModelProvider(this, ChefRescueViewModelFactory(repository))[ChefRescueViewModel::class.java]

        // 2. Initialize Text To Speech (Arabic)
        textToSpeech = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = textToSpeech.setLanguage(Locale("ar"))
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Toast.makeText(this, "اللغة العربية لخدمات الصوت غير مدعومة على هذا الجهاز", Toast.LENGTH_LONG).show()
                }
            }
        }

        // 3. Collect Speak Events from ViewModel
        lifecycleScope.launch {
            viewModel.speakEvent.collect { text ->
                if (::textToSpeech.isInitialized) {
                    textToSpeech.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ChefRescueTTS")
                }
            }
        }

        // 4. Initialize SpeechRecognizer
        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        }

        setContent {
            MyApplicationTheme {
                // FORCE RTL layout for clean Arabic typesetting, margins and icons symmetry
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        contentWindowInsets = WindowInsets.statusBars
                    ) { innerPadding ->
                        MainContentScreen(
                            viewModel = viewModel,
                            isListening = isListeningState.value,
                            onMicClicked = { onVoiceInputRequested() },
                            onSpeakAloud = { speakTextAloud(it) },
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }
            }
        }
    }

    // Trigger Speech Recognition
    private fun onVoiceInputRequested() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 101)
            return
        }

        if (speechRecognizer == null) {
            // Emulators or older devices might lack the speech engine. 
            // We'll show a fallback message, but let Compose simulate it perfectly so they can still test.
            Toast.makeText(this, "المساعد الصوتي محاكي في هذا الجهاز. اختر إحدى المشكلات السريعة بالأسفل!", Toast.LENGTH_LONG).show()
            return
        }

        if (isSpeechRecognizerActive) {
            speechRecognizer?.stopListening()
            isListeningState.value = false
            isSpeechRecognizerActive = false
            return
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar")
        }

        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListeningState.value = true
                isSpeechRecognizerActive = true
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                isListeningState.value = false
                isSpeechRecognizerActive = false
            }

            override fun onError(error: Int) {
                isListeningState.value = false
                isSpeechRecognizerActive = false
                val errorMsg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "خطأ في تسجيل الصوت"
                    SpeechRecognizer.ERROR_CLIENT -> "خطأ في العميل"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "صلاحية الميكروفون مفقودة"
                    SpeechRecognizer.ERROR_NETWORK -> "خطأ في الشبكة"
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "انتهت مهلة الشبكة"
                    SpeechRecognizer.ERROR_NO_MATCH -> "لم يتم التعرف على الصوت"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "المحرك مشغول"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "لم يتم سماع أي صوت"
                    else -> "فشل التعرف على الصوت"
                }
                Toast.makeText(this@MainActivity, errorMsg, Toast.LENGTH_SHORT).show()
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val spokenText = matches[0]
                    viewModel.setOriginalProblem(spokenText)
                    Toast.makeText(this@MainActivity, "تم التقاط: $spokenText", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        speechRecognizer?.startListening(intent)
    }

    private fun speakTextAloud(text: String) {
        if (::textToSpeech.isInitialized) {
            textToSpeech.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ChefRescueTTS_Manual")
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 101 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            onVoiceInputRequested()
        } else {
            Toast.makeText(this, "يلزم تفعيل صلاحية الميكروفون لاستخدام البحث الصوتي المباشر!", Toast.LENGTH_LONG).show()
        }
    }

    override fun onDestroy() {
        if (::textToSpeech.isInitialized) {
            textToSpeech.stop()
            textToSpeech.shutdown()
        }
        speechRecognizer?.destroy()
        super.onDestroy()
    }
}

@Composable
fun MainContentScreen(
    viewModel: ChefRescueViewModel,
    isListening: Boolean,
    onMicClicked: () -> Unit,
    onSpeakAloud: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTab by viewModel.activeTab.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 1. Beautiful Responsive App Bar Header
        AppBarHeader(viewModel)

        // 2. Interactive Main Viewport Area based on selected Tab
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (activeTab) {
                AppTab.RESCUE -> RescueTabScreen(viewModel, isListening, onMicClicked, onSpeakAloud)
                AppTab.RECYCLE -> RecycleTabScreen(viewModel, onSpeakAloud)
                AppTab.HISTORY -> HistoryTabScreen(viewModel, onSpeakAloud)
            }
        }

        // 3. Custom Aesthetic Material 3 Navigation Bar at the bottom
        BottomNavigationBar(
            activeTab = activeTab,
            onTabSelected = { viewModel.selectTab(it) }
        )
    }
}

@Composable
fun AppBarHeader(viewModel: ChefRescueViewModel) {
    val activeTab by viewModel.activeTab.collectAsState()
    val emergencyActive by viewModel.emergencyModeActive.collectAsState()

    val headerBgColor = if (emergencyActive) {
        Color(0xFFE74C3C) // Emergency Active glows red/crimson
    } else {
        MaterialTheme.colorScheme.primary
    }

    val animatedBgColor by animateColorAsState(
        targetValue = headerBgColor,
        animationSpec = tween(500), label = ""
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)),
        colors = CardDefaults.cardColors(containerColor = animatedBgColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(Color.White.copy(alpha = 0.25f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Restaurant,
                            contentDescription = "App Icon",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "إسعاف الطباخ 🧑‍🍳",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "منقذ الطبخ الذكي الفوري بالصوت",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }

                // Quick status indicator for Emergency Mode (وضع الطوارئ)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(
                            color = if (emergencyActive) Color.White else Color.White.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable { viewModel.toggleEmergencyMode() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Emergency,
                        contentDescription = "Emergency Status",
                        tint = if (emergencyActive) Color(0xFFE74C3C) else Color.White,
                        modifier = Modifier
                            .size(16.dp)
                            .graphicsLayer {
                                if (emergencyActive) {
                                    // Make emergency icon flash
                                    val scale = 1.1f
                                    scaleX = scale
                                    scaleY = scale
                                }
                            }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (emergencyActive) "الطوارئ نشط 🚨" else "وضع الطوارئ 📴",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (emergencyActive) Color(0xFF2C3E50) else Color.White
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RescueTabScreen(
    viewModel: ChefRescueViewModel,
    isListening: Boolean,
    onMicClicked: () -> Unit,
    onSpeakAloud: (String) -> Unit
) {
    val context = LocalContext.current
    val originalProblem by viewModel.originalProblem.collectAsState()
    val disasterLevel by viewModel.disasterLevel.collectAsState()
    val availableIngredients by viewModel.availableIngredients.collectAsState()
    val selectedIngredients by viewModel.selectedIngredients.collectAsState()
    val isGeneratingSolution by viewModel.isGeneratingSolution.collectAsState()
    val solutionResult by viewModel.solutionResult.collectAsState()
    val rescueErrorMsg by viewModel.rescueErrorMsg.collectAsState()
    val emergencyActive by viewModel.emergencyModeActive.collectAsState()

    var customIngredient by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current

    // Preset Arabic cooking disaster helper chips
    val presetDisasters = listOf(
        "المرق مالح جداً 🧂" to "المرق طلع مالح جداً والطبخة على النار",
        "الدجاج احترق من برة ونيء من جوة 🍗" to "الدجاج احترق من الخارج لكنه لا يزال نيئاً من الداخل",
        "البشاميل تكتل وخرب 🥣" to "صلصة البشاميل تكتلت تماماً وأصبحت مليئة بالقطع",
        "الشوربة خفيفة ومائية جداً 🍜" to "الشوربة خفيفة ومائية جداً وأريد جعلها سميكة",
        "الكيكة هبطت بالفرن 🧁" to "الكيكة لم ترتفع وهبطت من المنتصف في الفرن",
        "الأرز احترق من الأسفل 🍚" to "الأرز احترق والتصق بأسفل القدر وخرجت رائحة حرق"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Hero Graphic Banner from generator
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(bottom = 12.dp),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.img_cooking_rescue_banner),
                    contentDescription = "منقذ الطبخ",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                // Linear dark gradient overlay for text readability
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f)),
                                startY = 100f
                            )
                        )
                )
                Text(
                    text = "إنقاذ فوري لأي حادثة مطبخية!",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                )
            }
        }

        // 1. Microphone Input and Voice Recorder Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "1. قل أو اكتب مشكلتك الآن بصوتك 🎤",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Start
                )
                
                Spacer(modifier = Modifier.height(14.dp))

                // Pulsing Mic Circle Button
                val infiniteTransition = rememberInfiniteTransition(label = "")
                val micScale by infiniteTransition.animateFloat(
                    initialValue = 1f,
                    targetValue = if (isListening) 1.25f else 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(800),
                        repeatMode = RepeatMode.Reverse
                    ), label = ""
                )

                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .scale(micScale)
                        .background(
                            color = if (isListening) Color(0xFFE74C3C).copy(alpha = 0.2f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                            shape = CircleShape
                        )
                        .border(
                            width = 2.dp,
                            color = if (isListening) Color(0xFFE74C3C) else MaterialTheme.colorScheme.primary,
                            shape = CircleShape
                        )
                        .clip(CircleShape)
                        .clickable { onMicClicked() }
                        .testTag("mic_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Default.Mic else Icons.Default.Mic,
                        contentDescription = "اضغط للتحدث",
                        tint = if (isListening) Color(0xFFE74C3C) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (isListening) "جاري الاستماع... تكلّم الآن بصوت واضح" else "اضغط على الميكروفون للتحدث أو اختر مشكلة سريعة بالأسفل",
                    fontSize = 11.sp,
                    color = if (isListening) Color(0xFFE74C3C) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Custom Voice Waveform Simulator (very polished canvas!)
                if (isListening) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(20.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(8) { index ->
                            val heightRatio = remember { mutableStateOf(0.2f) }
                            LaunchedEffect(key1 = true) {
                                while (true) {
                                    heightRatio.value = kotlin.random.Random.nextFloat() * 0.8f + 0.2f
                                    kotlinx.coroutines.delay((50..150).random().toLong())
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .width(4.dp)
                                    .fillMaxHeight(heightRatio.value)
                                    .background(Color(0xFFE74C3C), RoundedCornerShape(2.dp))
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Problem input TextField
                OutlinedTextField(
                    value = originalProblem,
                    onValueChange = { viewModel.setOriginalProblem(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("problem_input"),
                    label = { Text("اكتب تفاصيل مشكلة الطبخ هنا...") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                    ),
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { keyboardController?.hide() })
                )

                // Preset Cooking Problems
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "مشكلات طبخ شائعة سريعة (اضغط للتجربة المباشرة):",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Start
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presetDisasters.forEach { (label, fullText) ->
                        val isSelected = originalProblem == fullText
                        Box(
                            modifier = Modifier
                                .padding(vertical = 3.dp)
                                .background(
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    viewModel.setOriginalProblem(fullText)
                                    Toast
                                        .makeText(context, "تم تحديد المشكلة الشائعة!", Toast.LENGTH_SHORT)
                                        .show()
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // 2. Disaster Scale Selection Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "2. درجة الكارثة (مستوى المشكلة) ⚠️",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DisasterLevel.values().forEach { level ->
                        val isSelected = disasterLevel == level
                        val levelColor = Color(level.colorHex)
                        
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    color = if (isSelected) levelColor else levelColor.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) levelColor else levelColor.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { viewModel.setDisasterLevel(level) }
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = level.arabicLabel,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else levelColor
                            )
                        }
                    }
                }
            }
        }

        // 3. Fridge Ingredients Smart Selector Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "3. ما الذي يتوفر في ثلاجتك ومطبخك الآن؟ 🍋",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "سيقوم المستشار الذكي بإصلاح الطبخة باستخدام المتاح لديك فقط دون الحاجة للتسوق!",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Categorized Ingredient Multi-select Chip Groups
                viewModel.ingredientCategories.forEach { (categoryName, list) ->
                    Text(
                        text = categoryName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)
                    )
                    
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        list.forEach { ingredient ->
                            val isSelected = selectedIngredients.contains(ingredient)
                            Box(
                                modifier = Modifier
                                    .padding(vertical = 3.dp)
                                    .background(
                                        color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { viewModel.toggleIngredient(ingredient) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = ingredient,
                                        fontSize = 11.sp,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Medium
                                    )
                                    if (isSelected) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("✓", color = Color.White, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Custom Added Ingredients List (if any)
                val standardIngredients = viewModel.ingredientCategories.values.flatten().toSet()
                val customIngredients = availableIngredients.filter { !standardIngredients.contains(it) }
                if (customIngredients.isNotEmpty()) {
                    Text(
                        text = "مكوناتك الإضافية المخصصة ➕",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        customIngredients.forEach { ingredient ->
                            val isSelected = selectedIngredients.contains(ingredient)
                            Box(
                                modifier = Modifier
                                    .padding(vertical = 3.dp)
                                    .background(
                                        color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { viewModel.toggleIngredient(ingredient) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = ingredient,
                                        fontSize = 11.sp,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Medium
                                    )
                                    if (isSelected) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("✓", color = Color.White, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Add Custom Ingredient Input
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customIngredient,
                        onValueChange = { customIngredient = it },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        placeholder = { Text("أضف مكوناً آخر متوفراً لديك...", fontSize = 11.sp) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.secondary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (customIngredient.isNotBlank()) {
                                viewModel.addCustomIngredient(customIngredient.trim())
                                customIngredient = ""
                                keyboardController?.hide()
                            }
                        },
                        modifier = Modifier.height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "أضف")
                    }
                }
            }
        }

        // 4. Hands-free Voice Mode (وضع الطوارئ) Switch Row
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (emergencyActive) Color(0xFFFEF9E7) else MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(
                width = if (emergencyActive) 1.5.dp else 1.dp,
                color = if (emergencyActive) Color(0xFFF39C12) else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Emergency,
                            contentDescription = "Emergency Mode",
                            tint = if (emergencyActive) Color(0xFFE74C3C) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "وضع طوارئ المطبخ 🚨 (Hands-Free)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (emergencyActive) Color(0xFFB7950B) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "مثالي للأيدي المتسخة! سيقوم التطبيق بقراءة الحل بصوته تلقائياً بمجرد إيجاده فورياً دون الحاجة للمس الشاشة.",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = emergencyActive,
                    onCheckedChange = { viewModel.toggleEmergencyMode() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFFF39C12),
                        checkedTrackColor = Color(0xFFFEF9E7)
                    )
                )
            }
        }

        // Action Trigger Button
        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = {
                keyboardController?.hide()
                viewModel.rescueDish()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("rescue_button"),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Restaurant,
                    contentDescription = "أنقذ الطبخة",
                    tint = Color.White
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "أنقذ الطبخة الآن ⚡",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        // 5. Solution Response and Error Display Section
        Spacer(modifier = Modifier.height(16.dp))

        if (isGeneratingSolution) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "جاري الاتصال بالمستشار الصوتي الفوري...",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "نحلل الكارثة ونبحث في مطبخك عن حلول سريعة لإنقاذ الموقف...",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        rescueErrorMsg?.let { errorText ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFDEDEC)),
                border = BorderStroke(1.dp, Color(0xFFE74C3C))
            ) {
                Text(
                    text = errorText,
                    color = Color(0xFFC0392B),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(16.dp),
                    textAlign = TextAlign.Center
                )
            }
        }

        solutionResult?.let { solution ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Restaurant,
                                    contentDescription = "Rescue Solution",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "وصفة الإنقاذ الفورية 💡",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Speak Aloud Button manually
                        IconButton(
                            onClick = { onSpeakAloud(solution) },
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f), CircleShape)
                                .size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = "استمع للحل بصوت واضح",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(14.dp)
                    ) {
                        Text(
                            text = solution,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 22.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "✓ تم حفظ هذه الحلول تلقائياً في السجل للرجوع إليها مستقبلاً.",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecycleTabScreen(
    viewModel: ChefRescueViewModel,
    onSpeakAloud: (String) -> Unit
) {
    val ruinedDishName by viewModel.ruinedDishName.collectAsState()
    val isGeneratingRecycle by viewModel.isGeneratingRecycle.collectAsState()
    val recycleResult by viewModel.recycleResult.collectAsState()
    val recycleErrorMsg by viewModel.recycleErrorMsg.collectAsState()
    val keyboardController = LocalSoftwareKeyboardController.current

    val presetRuinedDisasters = listOf(
        "كيكة هبطت بالكامل 🍰" to "كيكة اسفنجية هبطت من المنتصف وتلف شكلها",
        "أرز محروق ومعجن 🍚" to "أرز مصري معجن جداً ومحترق قليلاً من الأسفل",
        "مكرونة مفرطة السلق 🍝" to "مكرونة مسلوقة زيادة عن اللزوم وتلصقت ببعضها",
        "خضار مسلوق مهترئ 🥦" to "خضار مشكل مسلوق لدرجة الاهتراء والذوبان"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Recycle Banner
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "حتى لو خربت تماماً، الشيف المبتكر ما يرميها! ♻️",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "إذا تلفت وصفتك بالكامل ولم تعد صالحة لشكلها الأصلي، المستشار سيعطيك فكرة إعادة تدوير عبقرية ومبتكرة لتحويل التالف لطبق شهي آخر وتمنع الهدر!",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    lineHeight = 18.sp
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "ما هي الطبخة التالفة التي تريد تدويرها؟ 🧁",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = ruinedDishName,
                    onValueChange = { viewModel.setRuinedDishName(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ruined_dish_input"),
                    label = { Text("مثلاً: كيكة هبطت، أرز معجن، بشاميل خفيف...") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.secondary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { keyboardController?.hide() })
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "وصفات تالفة شائعة لإعادة التدوير الفوري:",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Start
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presetRuinedDisasters.forEach { (label, fullText) ->
                        val isSelected = ruinedDishName == fullText
                        Box(
                            modifier = Modifier
                                .padding(vertical = 3.dp)
                                .background(
                                    color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    viewModel.setRuinedDishName(fullText)
                                    keyboardController?.hide()
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Recycle Action Button
        Button(
            onClick = {
                keyboardController?.hide()
                viewModel.recycleDish()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("recycle_button"),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Book,
                    contentDescription = "ابتكر طبقاً جديداً",
                    tint = Color.White
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "ابتكر حلاً لإعادة التدوير ✨",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isGeneratingRecycle) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "جاري ابتكار فكرة تدوير للطبق الفاشل...",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "ننسق مكونات المطبخ ونصنع لك طبقاً فاخراً جديداً ومبتكراً...",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        recycleErrorMsg?.let { errorText ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFDEDEC)),
                border = BorderStroke(1.dp, Color(0xFFE74C3C))
            ) {
                Text(
                    text = errorText,
                    color = Color(0xFFC0392B),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(16.dp),
                    textAlign = TextAlign.Center
                )
            }
        }

        recycleResult?.let { resultRecipe ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Book,
                                    contentDescription = "Recycling Concept",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "الفكرة الذكية لإعادة التدوير 🌟",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        // Play audio
                        IconButton(
                            onClick = { onSpeakAloud(resultRecipe) },
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f), CircleShape)
                                .size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = "استمع للوصفة البديلة بصوت واضح",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(14.dp)
                    ) {
                        Text(
                            text = resultRecipe,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 22.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryTabScreen(
    viewModel: ChefRescueViewModel,
    onSpeakAloud: (String) -> Unit
) {
    val logs by viewModel.allLogs.collectAsState()
    var expandedLogId by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "سجل الإسعافات السابقة 📜",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "تصفح المشكلات والحلول السابقة التي أنقذت أطباقك",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
            if (logs.isNotEmpty()) {
                IconButton(
                    onClick = { viewModel.clearAllLogs() },
                    modifier = Modifier.background(Color(0xFFFADBD8), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "مسح السجل بالكامل",
                        tint = Color(0xFFC0392B)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (logs.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = "السجل فارغ",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "السجل فارغ تماماً",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                    Text(
                        text = "لم تقم بأي عمليات إنقاذ طعام بعد. حلولك ستظهر هنا تلقائياً!",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(logs) { log ->
                    val isExpanded = expandedLogId == log.id
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .clickable {
                                expandedLogId = if (isExpanded) null else log.id
                            },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .background(
                                                    color = if (log.isRecycled) MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = if (log.isRecycled) "إعادة تدوير ♻️" else "إنقاذ طبق 🆘",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (log.isRecycled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (log.disasterLevel == "CATASTROPHIC") "درجة: كارثية 🔥" else if (log.disasterLevel == "MODERATE") "درجة: متوسطة 😟" else "درجة: بسيطة 😅",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when (log.disasterLevel) {
                                                "CATASTROPHIC" -> Color(0xFFE74C3C)
                                                "MODERATE" -> Color(0xFFF39C12)
                                                else -> Color(0xFF2ECC71)
                                            }
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = log.originalProblem,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = if (isExpanded) Int.MAX_VALUE else 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    // Star Favorite Button
                                    IconButton(
                                        onClick = { viewModel.toggleFavorite(log) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (log.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = "حفظ في المفضلة",
                                            tint = if (log.isFavorite) Color(0xFFE74C3C) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    // Delete Log Item
                                    IconButton(
                                        onClick = { viewModel.deleteLog(log) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "حذف الوصفة من السجل",
                                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    // Arrow Indicator
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                        contentDescription = "التفاصيل",
                                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            // Expanded Solution Result
                            AnimatedVisibility(visible = isExpanded) {
                                Column(modifier = Modifier.padding(top = 10.dp)) {
                                    if (log.availableIngredients.isNotBlank()) {
                                        Text(
                                            text = "المكونات المتاحة وقتها: ${log.availableIngredients}",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                            fontWeight = FontWeight.Medium
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .padding(10.dp)
                                    ) {
                                        Column {
                                            Text(
                                                text = log.solutionText,
                                                fontSize = 12.sp,
                                                lineHeight = 20.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            // Play TTS manually
                                            Button(
                                                onClick = { onSpeakAloud(log.solutionText) },
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                                                modifier = Modifier.align(Alignment.End),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Default.VolumeUp,
                                                        contentDescription = "استمع للحل بصوت واضح",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "استمع بصوت واضح 🔊",
                                                        fontSize = 10.sp,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BottomNavigationBar(
    activeTab: AppTab,
    onTabSelected: (AppTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .border(width = 0.5.dp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
            .padding(WindowInsets.navigationBars.asPaddingValues())
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BottomNavigationItem(
            tab = AppTab.RESCUE,
            label = "إنقاذ الطبخة 🆘",
            activeIcon = Icons.Default.Restaurant,
            isActive = activeTab == AppTab.RESCUE,
            onClicked = { onTabSelected(AppTab.RESCUE) }
        )

        BottomNavigationItem(
            tab = AppTab.RECYCLE,
            label = "إعادة التدوير ♻️",
            activeIcon = Icons.Default.Book,
            isActive = activeTab == AppTab.RECYCLE,
            onClicked = { onTabSelected(AppTab.RECYCLE) }
        )

        BottomNavigationItem(
            tab = AppTab.HISTORY,
            label = "سجل الإنقاذات 📜",
            activeIcon = Icons.Default.History,
            isActive = activeTab == AppTab.HISTORY,
            onClicked = { onTabSelected(AppTab.HISTORY) }
        )
    }
}

@Composable
fun BottomNavigationItem(
    tab: AppTab,
    label: String,
    activeIcon: androidx.compose.ui.graphics.vector.ImageVector,
    isActive: Boolean,
    onClicked: () -> Unit
) {
    val activeColor = if (tab == AppTab.RECYCLE) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    val animatedColor by animateColorAsState(
        targetValue = if (isActive) activeColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
        label = ""
    )

    Column(
        modifier = Modifier
            .clickable { onClicked() }
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = activeIcon,
            contentDescription = label,
            tint = animatedColor,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            color = animatedColor
        )
    }
}
