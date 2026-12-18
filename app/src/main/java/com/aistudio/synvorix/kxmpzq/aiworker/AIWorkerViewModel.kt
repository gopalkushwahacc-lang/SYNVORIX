package com.aistudio.synvorix.kxmpzq.aiworker

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.synvorix.kxmpzq.data.AiKeyStore
import com.aistudio.synvorix.kxmpzq.data.WorkerPlatformKeysStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

/**
 * MVVM ViewModel for the standalone AI Worker module.
 * All tasks, messages, and verified payments are persisted in Room (AIWorkerDatabase),
 * while optional external API keys are stored encrypted inside AiKeyStore.
 */
class AIWorkerViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val database = AIWorkerDatabase.getInstance(appContext)
    private val repository = AIWorkerRepository(database)
    private val aiKeyStore = AiKeyStore(appContext)
    private val notificationHelper = AIWorkerNotificationHelper(appContext)
    private val engine = AIWorkerEngine(appContext, repository, aiKeyStore, notificationHelper)

    private val _activeTasks = MutableStateFlow<List<AITask>>(emptyList())
    val activeTasks: StateFlow<List<AITask>> = _activeTasks.asStateFlow()

    private val _notifications = MutableStateFlow<List<String>>(emptyList())
    val notifications: StateFlow<List<String>> = _notifications.asStateFlow()

    private val _verifiedEarnings = MutableStateFlow(0.0)
    val verifiedEarnings: StateFlow<Double> = _verifiedEarnings.asStateFlow()

    private val _isWorking = MutableStateFlow(false)
    val isWorking: StateFlow<Boolean> = _isWorking.asStateFlow()

    private val kitPrefs = appContext.getSharedPreferences("alex_freelance_launch_kit", Context.MODE_PRIVATE)
    private val _launchKit = MutableStateFlow<FreelanceLaunchKit?>(loadSavedLaunchKit())
    val launchKit: StateFlow<FreelanceLaunchKit?> = _launchKit.asStateFlow()

    val recentMessages: StateFlow<List<ClientMessage>> = repository.recentMessagesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    val platformKeysStatus: StateFlow<WorkerPlatformKeysStatus> = aiKeyStore.workerPlatformKeysFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = WorkerPlatformKeysStatus()
        )

    init {
        loadTasks()
        refreshEarnings()
        AIWorkerEngine.schedule24x7Worker(appContext)
    }

    /**
     * Loads and observes tasks from Room Database reactively.
     */
    fun loadTasks() {
        viewModelScope.launch {
            repository.tasksFlow.collect { tasks ->
                _activeTasks.value = tasks
            }
        }
    }

    /**
     * Submits the user-provided OTP/verification code and resumes the paused task.
     */
    fun approveOTP(taskId: String, otp: String) {
        val cleanOtp = otp.trim()
        viewModelScope.launch(Dispatchers.IO) {
            val task = repository.getTaskById(taskId) ?: return@launch
            val resumed = task.copy(
                status = TaskStatus.ACTIVE,
                lastStatusNote = if (cleanOtp.isNotEmpty()) {
                    "OTP submitted (${cleanOtp.take(6)}). Resuming execution..."
                } else {
                    "Manual verification approved. Resuming execution..."
                }
            )
            repository.upsertTask(resumed)
            pushBanner("OTP approved for '${task.taskName}'. Resuming task.")
            runCatching {
                val executed = engine.executeTask(resumed)
                pushBanner("Task '${executed.taskName}' updated: ${executed.lastStatusNote}")
            }.onFailure { err ->
                pushBanner("Error resuming '${task.taskName}': ${err.localizedMessage ?: "Retry"}")
            }
        }
    }

    /**
     * Starts all ACTIVE or FAILED tasks asynchronously in background coroutines.
     */
    fun startAllTasks() {
        viewModelScope.launch(Dispatchers.IO) {
            if (_isWorking.value) return@launch
            _isWorking.value = true
            try {
                val tasks = repository.getAllTasksOnce()
                if (tasks.isEmpty()) {
                    pushBanner("No client tasks queued yet. Tap '+ New Task' to add a real client order.")
                    return@launch
                }
                val runnable = tasks.filter {
                    it.status == TaskStatus.ACTIVE || it.status == TaskStatus.FAILED
                }
                if (runnable.isEmpty()) {
                    pushBanner("Pending tasks need OTP/API Login first. Check alerts.")
                    return@launch
                }
                runnable.forEach { task ->
                    runCatching {
                        val started = engine.startTask(task)
                        engine.executeTask(started)
                    }.onFailure { err ->
                        repository.updateStatus(
                            task.id,
                            TaskStatus.FAILED,
                            err.localizedMessage ?: "Execution interrupted"
                        )
                    }
                }
                AIWorkerEngine.runImmediateBackgroundPass(appContext)
                pushBanner("Started ${runnable.size} AI Worker tasks in background.")
            } finally {
                _isWorking.value = false
            }
        }
    }

    /**
     * Updates the verified earnings StateFlow strictly from real VERIFIED_PAID Room records.
     */
    fun refreshEarnings() {
        viewModelScope.launch {
            repository.verifiedEarningsFlow.collect { sum ->
                _verifiedEarnings.value = sum
            }
        }
    }

    fun addClientTask(
        taskName: String,
        clientName: String,
        clientMessage: String,
        platform: String,
        taskType: WorkerTaskType,
        agreedAmountInr: Double
    ) {
        if (taskName.isBlank() || clientName.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val newTask = AITask(
                id = "W-" + UUID.randomUUID().toString().take(6).uppercase(),
                taskName = taskName.trim(),
                clientName = clientName.trim(),
                status = TaskStatus.ACTIVE,
                clientMessage = clientMessage.trim().ifBlank { "Please prepare deliverable as discussed." },
                deadline = System.currentTimeMillis() + 24L * 60L * 60L * 1000L,
                paymentAmount = agreedAmountInr.coerceAtLeast(0.0),
                platform = platform,
                taskType = taskType.name,
                lastStatusNote = "Queued for AI Worker execution."
            )
            repository.upsertTask(newTask)
            pushBanner("Added task '${newTask.taskName}' for ${newTask.clientName}.")
        }
    }

    fun executeSingleTask(task: AITask) {
        viewModelScope.launch(Dispatchers.IO) {
            _isWorking.value = true
            try {
                val updated = engine.executeTask(task)
                pushBanner(updated.lastStatusNote)
            } catch (e: Exception) {
                repository.updateStatus(task.id, TaskStatus.FAILED, e.localizedMessage ?: "AI execution error")
                pushBanner("Task '${task.taskName}' error: ${e.localizedMessage ?: "Check network/App Check"}")
            } finally {
                _isWorking.value = false
            }
        }
    }

    fun sendClientChat(taskId: String, clientMessage: String) {
        if (clientMessage.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            _isWorking.value = true
            try {
                val reply = engine.chatWithClient(clientMessage.trim(), taskId)
                pushBanner("AI Reply ready: ${reply.take(70)}...")
            } catch (e: Exception) {
                pushBanner("Chat AI failed: ${e.localizedMessage ?: "Retry"}")
            } finally {
                _isWorking.value = false
            }
        }
    }

    fun deliverSingleTask(task: AITask) {
        viewModelScope.launch(Dispatchers.IO) {
            _isWorking.value = true
            try {
                val result = engine.deliverTask(task)
                pushBanner(result.lastStatusNote)
            } finally {
                _isWorking.value = false
            }
        }
    }

    fun triggerOtpPauseAlert(task: AITask) {
        viewModelScope.launch(Dispatchers.IO) {
            engine.handleOTPRequest(task)
            pushBanner("SYNVORIX ALERT sent: OTP required for '${task.taskName}'.")
        }
    }

    fun runAutoQaCheck(task: AITask) {
        viewModelScope.launch(Dispatchers.IO) {
            _isWorking.value = true
            try {
                val raw = task.generatedOutput.ifBlank { engine.executeTask(task).generatedOutput }
                val qa = engine.runAiQualityGate(task, raw)
                repository.upsertTask(
                    task.copy(
                        generatedOutput = qa.polishedDeliverable,
                        lastStatusNote = qa.summary
                    )
                )
                pushBanner(qa.summary)
            } finally {
                _isWorking.value = false
            }
        }
    }

    fun generateLaunchKit(platform: String, serviceNiche: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _isWorking.value = true
            try {
                val kit = engine.generateFreelanceLaunchKit(platform, serviceNiche)
                saveLaunchKit(kit)
                _launchKit.value = kit
                pushBanner("${kit.platform} Profile, Gig & First-Order Pitch ready! Copy/Share ya Signup kholkar OTP/KYC complete karein.")
            } catch (e: Exception) {
                pushBanner("Launch kit error: ${e.localizedMessage ?: "Retry"}")
            } finally {
                _isWorking.value = false
            }
        }
    }

    private fun saveLaunchKit(kit: FreelanceLaunchKit) {
        val obj = JSONObject().apply {
            put("platform", kit.platform)
            put("niche", kit.niche)
            put("signupUrl", kit.signupUrl)
            put("profileBio", kit.profileBio)
            put("gigTitle", kit.gigTitle)
            put("packagesAndPricing", kit.packagesAndPricing)
            put("firstOrderPitch", kit.firstOrderPitch)
            put("generatedAtMillis", kit.generatedAtMillis)
        }
        kitPrefs.edit().putString("latest_kit", obj.toString()).apply()
    }

    private fun loadSavedLaunchKit(): FreelanceLaunchKit? {
        val raw = kitPrefs.getString("latest_kit", null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            FreelanceLaunchKit(
                platform = o.optString("platform", "Fiverr"),
                niche = o.optString("niche", ""),
                signupUrl = o.optString("signupUrl", "https://www.fiverr.com/join"),
                profileBio = o.optString("profileBio", ""),
                gigTitle = o.optString("gigTitle", ""),
                packagesAndPricing = o.optString("packagesAndPricing", ""),
                firstOrderPitch = o.optString("firstOrderPitch", ""),
                generatedAtMillis = o.optLong("generatedAtMillis", 0L)
            )
        }.getOrNull()
    }

    fun checkOrRecordPayment(task: AITask, manualVerifiedAmount: Double? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            if (manualVerifiedAmount != null && manualVerifiedAmount > 0.0) {
                engine.recordVerifiedPaymentInternal(task, manualVerifiedAmount)
                pushBanner("Verified payment ₹${"%,.2f".format(manualVerifiedAmount)} logged for '${task.taskName}'.")
            } else {
                val confirmed = engine.trackPayment(task)
                pushBanner(
                    if (confirmed) {
                        "Verified payout confirmed for '${task.taskName}'!"
                    } else {
                        "Payment still unverified for '${task.taskName}' (₹0.00 until settled)."
                    }
                )
            }
        }
    }

    fun savePlatformApiKey(platform: String, rawKey: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                if (rawKey.isBlank()) {
                    aiKeyStore.clearWorkerPlatformKey(platform)
                    pushBanner("$platform API key cleared from AiKeyStore.")
                } else {
                    aiKeyStore.saveWorkerPlatformKey(platform, rawKey)
                    pushBanner("$platform API key encrypted & saved in AiKeyStore.")
                }
            }.onFailure { err ->
                pushBanner(err.localizedMessage ?: "Could not save $platform key.")
            }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteTask(taskId)
        }
    }

    private fun pushBanner(message: String) {
        val current = _notifications.value
        _notifications.value = (listOf(message) + current).take(12)
    }
}
