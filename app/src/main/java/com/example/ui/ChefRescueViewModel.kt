package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.api.Content
import com.example.data.api.GeminiRequest
import com.example.data.api.Part
import com.example.data.api.RetrofitClient
import com.example.data.database.RescueLog
import com.example.data.database.RescueRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab {
    RESCUE,    // إنقاذ الطبخة
    RECYCLE,   // إعادة التدوير
    HISTORY    // السجل والإنقاذات
}

enum class DisasterLevel(val arabicLabel: String, val colorHex: Long) {
    SIMPLE("بسيطة 😅", 0xFF2ECC71),
    MODERATE("متوسطة 😟", 0xFFF39C12),
    CATASTROPHIC("كارثية 🔥", 0xFFE74C3C)
}

class ChefRescueViewModel(private val repository: RescueRepository) : ViewModel() {

    // Active screen navigation tab
    private val _activeTab = MutableStateFlow(AppTab.RESCUE)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    // --- RECSUE STATE ---
    private val _originalProblem = MutableStateFlow("")
    val originalProblem: StateFlow<String> = _originalProblem.asStateFlow()

    private val _disasterLevel = MutableStateFlow(DisasterLevel.MODERATE)
    val disasterLevel: StateFlow<DisasterLevel> = _disasterLevel.asStateFlow()

    // Comprehensive ingredients categorized for easy browsing
    val ingredientCategories = mapOf(
        "الخضروات 🥦" to listOf("بطاطس", "ليمون", "طماطم", "بصل", "ثوم", "خيار", "جزر", "فلفل رومي", "كوسة", "باذنجان", "نعناع", "بقدونس", "كزبرة", "سبانخ", "قرنبيط", "ملفوف"),
        "الفواكه 🍎" to listOf("تفاح", "موز", "برتقال", "فراولة", "ليمون أخضر", "أفوكادو", "تمر", "مشمش", "خوخ", "رمان", "تين", "مانجو"),
        "الألبان والبيض 🥚" to listOf("بيض", "حليب", "زبادي", "قشطة", "جبنة فيتا", "جبنة موزاريلا", "كريمة طبخ", "زبدة", "لبنة", "مايونيز"),
        "التوابل والمنكهات 🧂" to listOf("ملح", "فلفل أسود", "كمون", "كركم", "زعتر", "خل", "خل تفاح", "عسل", "سكر", "دبس رمان", "صلصة صويا", "خردل"),
        "النشويات والبقالة 🍞" to listOf("خبز", "دقيق", "أرز", "مكرونة", "نشا", "بيكنج بودر", "خميرة", "زيت زيتون", "زيت نباتي", "صلصة طماطم", "شوفان")
    )

    // Default common ingredients that users can toggle
    private val _availableIngredients = MutableStateFlow(
        ingredientCategories.values.flatten().toSet()
    )
    val availableIngredients: StateFlow<Set<String>> = _availableIngredients.asStateFlow()

    private val _selectedIngredients = MutableStateFlow(setOf<String>())
    val selectedIngredients: StateFlow<Set<String>> = _selectedIngredients.asStateFlow()

    private val _isGeneratingSolution = MutableStateFlow(false)
    val isGeneratingSolution: StateFlow<Boolean> = _isGeneratingSolution.asStateFlow()

    private val _solutionResult = MutableStateFlow<String?>(null)
    val solutionResult: StateFlow<String?> = _solutionResult.asStateFlow()

    private val _rescueErrorMsg = MutableStateFlow<String?>(null)
    val rescueErrorMsg: StateFlow<String?> = _rescueErrorMsg.asStateFlow()

    // --- RECYCLE STATE ---
    private val _ruinedDishName = MutableStateFlow("")
    val ruinedDishName: StateFlow<String> = _ruinedDishName.asStateFlow()

    private val _isGeneratingRecycle = MutableStateFlow(false)
    val isGeneratingRecycle: StateFlow<Boolean> = _isGeneratingRecycle.asStateFlow()

    private val _recycleResult = MutableStateFlow<String?>(null)
    val recycleResult: StateFlow<String?> = _recycleResult.asStateFlow()

    private val _recycleErrorMsg = MutableStateFlow<String?>(null)
    val recycleErrorMsg: StateFlow<String?> = _recycleErrorMsg.asStateFlow()

    // --- EMERGENCY MODE (Voice Output/TTS Trigger) ---
    private val _emergencyModeActive = MutableStateFlow(false)
    val emergencyModeActive: StateFlow<Boolean> = _emergencyModeActive.asStateFlow()

    // Shared Flow to signal TTS engine in UI layer to speak aloud
    private val _speakEvent = MutableSharedFlow<String>()
    val speakEvent: SharedFlow<String> = _speakEvent.asSharedFlow()

    // --- DATABASE HISTORIC LOGS ---
    val allLogs: StateFlow<List<RescueLog>> = repository.allLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val favoriteLogs: StateFlow<List<RescueLog>> = repository.favoriteLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun setOriginalProblem(problem: String) {
        _originalProblem.value = problem
    }

    fun setDisasterLevel(level: DisasterLevel) {
        _disasterLevel.value = level
    }

    fun toggleIngredient(ingredient: String) {
        val current = _selectedIngredients.value.toMutableSet()
        if (current.contains(ingredient)) {
            current.remove(ingredient)
        } else {
            current.add(ingredient)
        }
        _selectedIngredients.value = current
    }

    fun addCustomIngredient(ingredient: String) {
        if (ingredient.isNotBlank()) {
            val currentIngs = _availableIngredients.value.toMutableSet()
            currentIngs.add(ingredient)
            _availableIngredients.value = currentIngs

            val selected = _selectedIngredients.value.toMutableSet()
            selected.add(ingredient)
            _selectedIngredients.value = selected
        }
    }

    fun setRuinedDishName(dish: String) {
        _ruinedDishName.value = dish
    }

    fun toggleEmergencyMode() {
        _emergencyModeActive.value = !_emergencyModeActive.value
    }

    fun clearRescueState() {
        _originalProblem.value = ""
        _selectedIngredients.value = emptySet()
        _solutionResult.value = null
        _rescueErrorMsg.value = null
    }

    fun clearRecycleState() {
        _ruinedDishName.value = ""
        _recycleResult.value = null
        _recycleErrorMsg.value = null
    }

    // --- GEMINI API CALL FOR COOKING EMERGENCY RESCUE ---
    fun rescueDish() {
        val problem = _originalProblem.value.trim()
        if (problem.isEmpty()) {
            _rescueErrorMsg.value = "الرجاء ذكر مشكلة الطبخ أولاً!"
            return
        }

        _isGeneratingSolution.value = true
        _solutionResult.value = null
        _rescueErrorMsg.value = null

        viewModelScope.launch {
            val ingredientsList = _selectedIngredients.value.joinToString("، ")
            val levelLabel = _disasterLevel.value.arabicLabel

            val systemInstruction = """
                أنت "مستشار الطبخ الذكي الفوري" أو "الشيف العبقري لإنقاذ الطبخ". أنت لست مجرد كتاب وصفات، بل أنت عالم كيمياء طهي ومخترع حلول فورية (Kitchen Hacker).
                مهمتك هي إيجاد الحلول العلمية والعملية فوراً لأي كارثة مطبخية يمر بها المستخدم، باستخدام المكونات التي يحددها لك فقط في مطبخه وثلاجته!
                
                قواعد الإجابة باللغة العربية:
                1. حدد التفسير العلمي السريع للخطأ وطريقة معالجته (مثال: لمعادلة الملوحة الزائدة نستخدم الأحماض أو السكريات أو النشا لامتصاص الملح).
                2. قدم حلولاً مرتبة على شكل خطوات واضحة جداً (1، 2، 3) وسريعة للتنفيذ في نفس اللحظة.
                3. اعتمد بنسبة 100% على المكونات التي حدد المستخدم أنها متوفرة لديه. وإذا لم تكن كافية، اقترح البدائل المتاحة الأكثر شيوعاً في البيوت العربية.
                4. استخدم نبرة مشجعة، مرحة، مليئة بالحماس والذكاء لتهدئة روع الطباخ!
            """.trimIndent()
            
            val promptText = """
                المشكلة المطبخية: $problem
                درجة الخطورة/الكارثة: $levelLabel
                المكونات المتاحة حالياً في ثلاجة ومطبخ المستخدم: ${if (ingredientsList.isEmpty()) "لا يوجد مكونات محددة" else ingredientsList}
                
                التعليمات التفصيلية للذكاء الاصطناعي:
                - ابدأ بـ: "🚨 تشخيص منقذ الطبخ الذكي: [اكتب تشخيصاً كيميائياً فكاهياً وذكياً للخطأ]"
                - قدم الحلول الإبداعية الذكية لإنقاذ هذه الكارثة فوراً بناءً على المكونات المتوفرة لديه.
                - ركز على التكتيكات مثل:
                  * تعديل الملوحة (بطاطس، حمض مثل الليمون، تخفيف، سكر).
                  * تعديل الحموضة أو المرارة أو الحرارة الزائدة.
                  * حلول التكتل في الصلصات (تصفية، خفق سريع، نشا، خلاط).
                  * إنقاذ الاحتراق الخارجي مع بقاء الداخل نيئاً (تغطية، خفض الحرارة، إضافة سوائل، تكتيك الفرن).
                - قدم الخطوات على شكل نقاط مرقمة واضحة جداً وسهلة المتابعة أثناء وقوف المستخدم في المطبخ ويداه مبللتان.
            """.trimIndent()

            try {
                val apiKey = BuildConfig.GEMINI_API_KEY
                val request = GeminiRequest(
                    contents = listOf(Content(parts = listOf(Part(text = promptText)))),
                    systemInstruction = Content(parts = listOf(Part(text = systemInstruction)))
                )
                
                val response = RetrofitClient.service.generateContent(apiKey, request)
                val solution = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                
                if (solution != null) {
                    _solutionResult.value = solution
                    
                    // Save to Room Database
                    repository.insert(
                        RescueLog(
                            originalProblem = problem,
                            availableIngredients = ingredientsList,
                            disasterLevel = _disasterLevel.value.name,
                            solutionText = solution,
                            isRecycled = false
                        )
                    )

                    // If in Emergency Mode, speak out loud!
                    if (_emergencyModeActive.value) {
                        _speakEvent.emit(stripMarkdown(solution))
                    }
                } else {
                    _rescueErrorMsg.value = "لم نتمكن من الحصول على حل، الرجاء المحاولة مرة أخرى."
                }
            } catch (e: Exception) {
                _rescueErrorMsg.value = "حدث خطأ في الاتصال بالذكاء الاصطناعي: ${e.localizedMessage ?: e.message}"
            } finally {
                _isGeneratingSolution.value = false
            }
        }
    }

    // --- GEMINI API CALL FOR RECIPES RECYCLING ---
    fun recycleDish() {
        val ruinedDish = _ruinedDishName.value.trim()
        if (ruinedDish.isEmpty()) {
            _recycleErrorMsg.value = "الرجاء تحديد الطبخة الفاشلة!"
            return
        }

        _isGeneratingRecycle.value = true
        _recycleResult.value = null
        _recycleErrorMsg.value = null

        viewModelScope.launch {
            val systemInstruction = "أنت شيف مبتكر خبير في إعادة تدوير الأطباق والوصفات الفاشلة. عندما تفشل طبخة تماماً ولا يمكن إصلاحها، قم بتقديم فكرة مبتكرة وجديدة كلياً لتحويل هذا الطعام التالف إلى طبق آخر لذيذ ومميز جداً بدلاً من رميه. اكتب الرد باللغة العربية بأسلوب ملهم وشيق وخطوات واضحة."
            
            val promptText = """
                الطبخة التالفة/الفاشلة: $ruinedDish
                
                التعليمات: اقترح اسم طبق جديد تماماً مبتكر مبني على إعادة تدوير هذه الطبخة الفاشلة (مثلاً: تحويل كيكة هابطة إلى حلى كاسات، أو أرز معجن إلى كرات أرز مقرمشة).
                اذكر المكونات الإضافية البسيطة المطلوبة، واشرح طريقة التحضير بخطوات مرقمة سهلة.
            """.trimIndent()

            try {
                val apiKey = BuildConfig.GEMINI_API_KEY
                val request = GeminiRequest(
                    contents = listOf(Content(parts = listOf(Part(text = promptText)))),
                    systemInstruction = Content(parts = listOf(Part(text = systemInstruction)))
                )
                
                val response = RetrofitClient.service.generateContent(apiKey, request)
                val recyclingRecipe = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                
                if (recyclingRecipe != null) {
                    _recycleResult.value = recyclingRecipe
                    
                    // Save to Room Database as a recycled log
                    repository.insert(
                        RescueLog(
                            originalProblem = "إعادة تدوير: $ruinedDish",
                            availableIngredients = "",
                            disasterLevel = "CATASTROPHIC",
                            solutionText = recyclingRecipe,
                            isRecycled = true
                        )
                    )

                    // If in Emergency Mode, speak out loud!
                    if (_emergencyModeActive.value) {
                        _speakEvent.emit(stripMarkdown(recyclingRecipe))
                    }
                } else {
                    _recycleErrorMsg.value = "لم نتمكن من الحصول على فكرة إعادة تدوير، الرجاء المحاولة مرة أخرى."
                }
            } catch (e: Exception) {
                _recycleErrorMsg.value = "حدث خطأ في الاتصال بالذكاء الاصطناعي: ${e.localizedMessage ?: e.message}"
            } finally {
                _isGeneratingRecycle.value = false
            }
        }
    }

    fun toggleFavorite(log: RescueLog) {
        viewModelScope.launch {
            repository.update(log.copy(isFavorite = !log.isFavorite))
        }
    }

    fun deleteLog(log: RescueLog) {
        viewModelScope.launch {
            repository.deleteById(log.id)
        }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            repository.deleteAll()
        }
    }

    // Helper to strip markdown stars, hashes and backticks before speaking to TextToSpeech
    private fun stripMarkdown(text: String): String {
        return text.replace(Regex("[*#`_\\-]"), "")
    }
}

// Factory to instantiate our ViewModel with repository parameter
class ChefRescueViewModelFactory(private val repository: RescueRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ChefRescueViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ChefRescueViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
