package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DrawResult
import com.example.data.LotteryDatabase
import com.example.data.LotteryRepository
import com.example.data.Ticket
import com.example.data.UserAccount
import com.example.data.AdminDrawSettings
import com.example.data.WithdrawalRequest
import com.example.data.DepositRequest
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

data class BankDetails(
    val holderName: String = "",
    val ifscCode: String = "",
    val accountNumber: String = ""
)

class LotteryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: LotteryRepository
    
    val userAccount: StateFlow<UserAccount?>
    val adminDrawSettings: StateFlow<AdminDrawSettings?>
    val activeTickets: StateFlow<List<Ticket>>
    val allTickets: StateFlow<List<Ticket>>
    val recentDraws: StateFlow<List<DrawResult>>
    val withdrawalRequests: StateFlow<List<WithdrawalRequest>>
    val depositRequests: StateFlow<List<DepositRequest>>
    val notifications: StateFlow<List<com.example.data.Notification>>
    
    private val _supportMessages = MutableStateFlow<List<com.example.data.SupportMessage>>(emptyList())
    val supportMessages = _supportMessages.asStateFlow()
    val allSupportMessages: StateFlow<List<com.example.data.SupportMessage>>

    val totalMembersCount: StateFlow<Int>
    val activeUsersCount: StateFlow<Int>

    private val _isSessionLoaded = MutableStateFlow(false)
    val isSessionLoaded = _isSessionLoaded.asStateFlow()

    private val _timeUntilNextDraw = MutableStateFlow(0)
    val timeUntilNextDraw = _timeUntilNextDraw.asStateFlow()

    private val _drawTimeTable = MutableStateFlow<List<String>>(
        listOf(
            "09:00:00", "15:00:00", "18:00:00"
        )
    )
    val drawTimeTable = _drawTimeTable.asStateFlow()

    private val _currentShift = MutableStateFlow(DrawShift.NIGHT_PAUSE)
    val currentShift = _currentShift.asStateFlow()

    private val _liveNotice = MutableStateFlow<String?>(null)
    val liveNotice = _liveNotice.asStateFlow()

    private val _lastWonAmount = MutableStateFlow(0)
    val lastWonAmount = _lastWonAmount.asStateFlow()

    private val _lastDrawnNumber = MutableStateFlow<Int?>(null)
    val lastDrawnNumber = _lastDrawnNumber.asStateFlow()

    private val _lastDrawTickets = MutableStateFlow<List<Ticket>>(emptyList())
    val lastDrawTickets = _lastDrawTickets.asStateFlow()

    private val _showDrawResultDialog = MutableStateFlow(false)
    val showDrawResultDialog = _showDrawResultDialog.asStateFlow()

    private val _showRaffleResultDialog = MutableStateFlow(false)
    val showRaffleResultDialog = _showRaffleResultDialog.asStateFlow()

    private val _currentTimeString = MutableStateFlow("00:00:00 AM")
    val currentTimeString = _currentTimeString.asStateFlow()

    private val _referralCodeState = MutableStateFlow<String?>(null)
    val referralCodeState = _referralCodeState.asStateFlow()

    // Raffle Draw State
    private val _isRaffleAutoDeclared = MutableStateFlow(true)
    val isRaffleAutoDeclared: StateFlow<Boolean> = _isRaffleAutoDeclared.asStateFlow()

    private val _raffleTimeRemaining = MutableStateFlow(180) // 3 minutes
    val raffleTimeRemaining = _raffleTimeRemaining.asStateFlow()

    private val _lastRaffleResult = MutableStateFlow<Int?>(null)
    val lastRaffleResult = _lastRaffleResult.asStateFlow()

    private val _raffleHistory = MutableStateFlow<List<Int>>(emptyList())
    val raffleHistory = _raffleHistory.asStateFlow()

    private val _selectedRaffleTicket = MutableStateFlow<String?>(null)
    val selectedRaffleTicket = _selectedRaffleTicket.asStateFlow()

    private val _selectedRaffleAmount = MutableStateFlow<Int>(0)
    val selectedRaffleAmount = _selectedRaffleAmount.asStateFlow()

    private val _selectedRaffleTickets = MutableStateFlow<List<Pair<String, Int>>>(emptyList())
    val selectedRaffleTickets = _selectedRaffleTickets.asStateFlow()

    private val _lastRaffleTicket = MutableStateFlow<String?>(null)
    val lastRaffleTicket = _lastRaffleTicket.asStateFlow()

    private val _lastRaffleAmount = MutableStateFlow<Int>(0)
    val lastRaffleAmount = _lastRaffleAmount.asStateFlow()

    private val _lastRaffleWon = MutableStateFlow<Boolean>(false)
    val lastRaffleWon = _lastRaffleWon.asStateFlow()

    private val _lastRafflePrize = MutableStateFlow<Int>(0)
    val lastRafflePrize = _lastRafflePrize.asStateFlow()

    private val _lastRaffleTickets = MutableStateFlow<List<Pair<String, Int>>>(emptyList())
    val lastRaffleTickets = _lastRaffleTickets.asStateFlow()

    fun setReferralCode(code: String?) {
        _referralCodeState.value = code
    }

    private var timerJob: Job? = null
    private var raffleTimerJob: Job? = null

    init {
        val database = LotteryDatabase.getDatabase(application)
        repository = LotteryRepository(database.lotteryDao())
        
        userAccount = repository.userAccount.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )
        adminDrawSettings = repository.adminDrawSettings.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )
        activeTickets = repository.activeTickets.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
        allTickets = repository.allTickets.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
        recentDraws = repository.recentDraws.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
        withdrawalRequests = repository.getAllWithdrawalRequests().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
        depositRequests = repository.getAllDepositRequests().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
        notifications = repository.getAllNotifications().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
        totalMembersCount = repository.getTotalMembersCount().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )
        activeUsersCount = repository.getActiveUsersCount().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )
        
        allSupportMessages = repository.allSupportMessages.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        viewModelScope.launch {
            userAccount.collect { account ->
                if (account != null) {
                    repository.getSupportMessagesForUser(account.id).collect {
                        _supportMessages.value = it
                    }
                } else {
                    _supportMessages.value = emptyList()
                }
            }
        }

        viewModelScope.launch {
            try {
                repository.initializeAccount()
                // Ensure first database read of user session completes before setting loaded
                repository.userAccount.firstOrNull()
            } catch (e: Exception) {
                // Ignore
            } finally {
                _isSessionLoaded.value = true
            }
        }

        viewModelScope.launch {
            recentDraws.collect { draws ->
                val latest = draws.firstOrNull()
                if (latest != null) {
                    val lastShownTime = getApplication<Application>()
                        .getSharedPreferences("draw_prefs", android.content.Context.MODE_PRIVATE)
                        .getLong("last_shown_draw_time", -1L)
                    if (latest.timestamp > lastShownTime) {
                        getApplication<Application>()
                            .getSharedPreferences("draw_prefs", android.content.Context.MODE_PRIVATE)
                            .edit()
                            .putLong("last_shown_draw_time", latest.timestamp)
                            .apply()
                        
                        val winningNumber = latest.winningNumber
                        val currentTickets = _lastDrawTickets.value.ifEmpty { activeTickets.value }
                        val winningTickets = currentTickets.filter { it.number == winningNumber }
                        val totalWon = winningTickets.sumOf { it.amount * 85 }
                        
                        _lastWonAmount.value = totalWon
                        _lastDrawnNumber.value = winningNumber
                        _lastDrawTickets.value = currentTickets
                        _showDrawResultDialog.value = true
                    }
                }
            }
        }

        startTimer()
        startRaffleTimer()
    }

    fun getCurrentShift(hour: Int, minute: Int, second: Int): DrawShift {
        val totalSeconds = hour * 3600 + minute * 60 + second
        val sec05AM = 5 * 3600
        val sec09AM = 9 * 3600
        val sec03PM = 15 * 3600
        val sec06PM = 18 * 3600
        
        return when {
            totalSeconds in sec05AM until sec09AM -> DrawShift.MORNING
            totalSeconds in sec09AM until sec03PM -> DrawShift.DAY
            totalSeconds in sec03PM until sec06PM -> DrawShift.EVENING
            else -> DrawShift.NIGHT_PAUSE
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                val calendar = java.util.Calendar.getInstance()
                val currentHour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
                val currentMinute = calendar.get(java.util.Calendar.MINUTE)
                val currentSecond = calendar.get(java.util.Calendar.SECOND)
                val currentTimeStr = String.format("%02d:%02d:%02d", currentHour, currentMinute, currentSecond)
                
                val amPm = if (currentHour < 12) "AM" else "PM"
                val displayHour = when {
                    currentHour == 0 -> 12
                    currentHour > 12 -> currentHour - 12
                    else -> currentHour
                }
                _currentTimeString.value = String.format("%02d:%02d:%02d %s", displayHour, currentMinute, currentSecond, amPm)
                
                val shift = getCurrentShift(currentHour, currentMinute, currentSecond)
                _currentShift.value = shift
                
                // Check admin draw
                val settings = adminDrawSettings.value
                if (settings != null && settings.isDrawActive) {
                    if (currentHour == settings.targetTimeHH && 
                        currentMinute == settings.targetTimeMM &&
                        currentSecond == settings.targetTimeSS) {
                        performDraw(settings.declaredWinningNumber)
                        // Disable after draw
                        viewModelScope.launch {
                            repository.updateAdminDrawSettings(settings.targetTimeHH, settings.targetTimeMM, settings.targetTimeSS, false, null)
                        }
                    }
                }
                
                val timeTable = _drawTimeTable.value
                if (timeTable.isNotEmpty()) {
                    if (timeTable.contains(currentTimeStr)) {
                        if (!shift.isStopped) {
                            performDraw(null)
                        }
                        _timeUntilNextDraw.value = 0 
                    } else {
                        _timeUntilNextDraw.value = calculateSecondsToNextDraw(timeTable, calendar)
                    }
                } else {
                    _timeUntilNextDraw.value = 0
                }
                delay(1000)
            }
        }
    }

    private fun startRaffleTimer() {
        raffleTimerJob?.cancel()
        raffleTimerJob = viewModelScope.launch {
            while (true) {
                val currentEpochSeconds = System.currentTimeMillis() / 1000
                val elapsedInPeriod = currentEpochSeconds % 180
                val secondsRemaining = 180 - elapsedInPeriod
                _raffleTimeRemaining.value = secondsRemaining.toInt()
                
                val currentEpochId = currentEpochSeconds / 180
                val prevEpochId = currentEpochId - 1
                
                if (elapsedInPeriod in 0..5 && _isRaffleAutoDeclared.value) {
                    processLocalRaffleEpoch(prevEpochId)
                }
                delay(1000)
            }
        }
    }

    private fun processLocalRaffleEpoch(prevEpochId: Long) {
        val lastProcessedEpoch = getApplication<Application>()
            .getSharedPreferences("raffle_prefs", android.content.Context.MODE_PRIVATE)
            .getLong("last_processed_epoch_id", -1L)

        if (prevEpochId <= lastProcessedEpoch) return

        getApplication<Application>()
            .getSharedPreferences("raffle_prefs", android.content.Context.MODE_PRIVATE)
            .edit()
            .putLong("last_processed_epoch_id", prevEpochId)
            .apply()

        val selectedTickets = _selectedRaffleTickets.value
        val betAmounts = IntArray(100)
        var totalPool = 0
        for ((numStr, amt) in selectedTickets) {
            val num = numStr.toIntOrNull()
            if (num != null && num in 0..99) {
                betAmounts[num] += amt
                totalPool += amt
            }
        }

        val maxAllowedPayout = (totalPool * 0.40).toInt()
        val purchasedCandidates = mutableListOf<Int>()
        val unpurchasedCandidates = mutableListOf<Int>()

        for (i in 0..99) {
            val payout = betAmounts[i] * 15
            if (payout <= maxAllowedPayout) {
                if (betAmounts[i] > 0) {
                    purchasedCandidates.add(i)
                } else {
                    unpurchasedCandidates.add(i)
                }
            }
        }

        val seedRandom = java.util.Random(prevEpochId)
        val winningNumber = if (purchasedCandidates.isNotEmpty()) {
            purchasedCandidates[seedRandom.nextInt(purchasedCandidates.size)]
        } else if (unpurchasedCandidates.isNotEmpty()) {
            unpurchasedCandidates[seedRandom.nextInt(unpurchasedCandidates.size)]
        } else {
            seedRandom.nextInt(100)
        }

        applyRaffleResult(winningNumber)
    }

    private fun applyRaffleResult(winningNumber: Int) {
        _lastRaffleResult.value = winningNumber
        _raffleHistory.value = (_raffleHistory.value + winningNumber).takeLast(10)

        val selectedTickets = _selectedRaffleTickets.value
        _lastRaffleTickets.value = selectedTickets

        val winningTickets = selectedTickets.filter { it.first.toIntOrNull() == winningNumber }
        val totalPrize = winningTickets.sumOf { it.second * 15 }

        val lastTicketDesc = if (selectedTickets.isNotEmpty()) {
            selectedTickets.map { it.first }.joinToString(", ")
        } else {
            null
        }
        val lastTotalAmount = selectedTickets.sumOf { it.second }

        _lastRaffleTicket.value = lastTicketDesc
        _lastRaffleAmount.value = lastTotalAmount

        if (winningTickets.isNotEmpty()) {
            _lastRaffleWon.value = true
            _lastRafflePrize.value = totalPrize
            userAccount.value?.let { account ->
                viewModelScope.launch {
                    repository.addCreditsToUser(account.id, totalPrize)
                }
            }
        } else {
            _lastRaffleWon.value = false
            _lastRafflePrize.value = 0
        }

        _selectedRaffleTicket.value = null
        _selectedRaffleAmount.value = 0
        _selectedRaffleTickets.value = emptyList()
        _showRaffleResultDialog.value = true
    }

    fun clearRaffleResult() {
        _lastRaffleResult.value = null
        _lastRaffleTicket.value = null
        _lastRaffleAmount.value = 0
        _lastRaffleWon.value = false
        _lastRafflePrize.value = 0
        _lastRaffleTickets.value = emptyList()
    }

    fun selectRaffleTicket(number: String, amount: Int) {
        viewModelScope.launch {
            val account = userAccount.value ?: return@launch
            if (account.credits >= amount) {
                _selectedRaffleTicket.value = number
                _selectedRaffleAmount.value = amount
                _selectedRaffleTickets.value = _selectedRaffleTickets.value + Pair(number, amount)
                repository.deductCredits(amount)
            }
        }
    }

    private fun calculateSecondsToNextDraw(timeTable: List<String>, now: java.util.Calendar): Int {
        val currentSeconds = now.get(java.util.Calendar.HOUR_OF_DAY) * 3600 + 
                            now.get(java.util.Calendar.MINUTE) * 60 + 
                            now.get(java.util.Calendar.SECOND)
        
        var minDiff = Int.MAX_VALUE
        
        timeTable.forEach { timeStr ->
            val parts = timeStr.split(":")
            if (parts.size >= 2) {
                val hour = parts[0].toIntOrNull() ?: 0
                val minute = parts[1].toIntOrNull() ?: 0
                val second = if (parts.size == 3) parts[2].toIntOrNull() ?: 0 else 0
                var scheduledSeconds = hour * 3600 + minute * 60 + second
                
                if (scheduledSeconds <= currentSeconds) {
                    scheduledSeconds += 24 * 3600 // Next day
                }
                
                val diff = scheduledSeconds - currentSeconds
                if (diff < minDiff) {
                    minDiff = diff
                }
            }
        }
        
        return if (minDiff == Int.MAX_VALUE) DRAW_INTERVAL_SECONDS else minDiff
    }

    fun buyTicket(number: Int, amount: Int, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        if (_currentShift.value.isStopped) {
            onResult(false, "Draws are currently paused for the night shift.")
            return
        }
        val secondsLeft = _timeUntilNextDraw.value
        if (secondsLeft in 1..1200) {
            val mins = secondsLeft / 60
            val secs = secondsLeft % 60
            onResult(false, "Ticket sales closed! Next draw is in $mins m $secs s (closed 20 min before draw).")
            return
        }
        val currentAccount = userAccount.value ?: return
        if (currentAccount.credits >= amount) {
            viewModelScope.launch {
                repository.buyTicket(number, amount)
                onResult(true, "₹$amount ticket for number $number purchased successfully!")
            }
        } else {
            onResult(false, "Insufficient balance! Please deposit money first.")
        }
    }

    fun register(name: String, phone: String, passwordHash: String, referralCode: String? = null, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            repository.registerUser(name, phone, passwordHash, referralCode)
            onResult(true)
        }
    }

    fun login(phone: String, passwordHash: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = repository.loginUser(phone, passwordHash)
            onResult(success)
        }
    }

    fun resetPassword(phone: String, newPasswordHash: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = repository.resetPassword(phone, newPasswordHash)
            onResult(success)
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logoutUser()
        }
    }

    fun addDrawTime(time: String) {
        val trimmed = time.trim()
        val formattedTime = when {
            trimmed.matches(Regex("^\\d{1,2}:\\d{1,2}:\\d{1,2}$")) -> {
                val parts = trimmed.split(":")
                String.format("%02d:%02d:%02d", parts[0].toInt(), parts[1].toInt(), parts[2].toInt())
            }
            trimmed.matches(Regex("^\\d{1,2}:\\d{1,2}$")) -> {
                val parts = trimmed.split(":")
                String.format("%02d:%02d:00", parts[0].toInt(), parts[1].toInt())
            }
            trimmed.matches(Regex("^\\d{1,2}$")) -> {
                String.format("%02d:00:00", trimmed.toInt())
            }
            else -> return
        }

        val current = _drawTimeTable.value.toMutableList()
        if (!current.contains(formattedTime)) {
            current.add(formattedTime)
            current.sort()
            _drawTimeTable.value = current
        }
    }

    fun removeDrawTime(time: String) {
        val current = _drawTimeTable.value.toMutableList()
        current.remove(time)
        _drawTimeTable.value = current
    }

    fun resetDrawTimeTableToShifts() {
        _drawTimeTable.value = listOf(
            "09:00:00", "15:00:00", "18:00:00"
        )
    }

    fun setLiveNotice(notice: String?) {
        _liveNotice.value = notice
    }

    fun triggerManualDraw(forcedNumber: Int? = null, onComplete: (Int) -> Unit = {}) {
        performDraw(forcedNumber)
        val timeTable = _drawTimeTable.value
        if (timeTable.isNotEmpty()) {
            _timeUntilNextDraw.value = calculateSecondsToNextDraw(timeTable, java.util.Calendar.getInstance())
        } else {
            _timeUntilNextDraw.value = 0
        }
        val winningNum = forcedNumber ?: _lastDrawnNumber.value ?: 0
        onComplete(winningNum)
    }

    fun triggerManualRaffleDraw(forcedNumber: Int? = null, onComplete: (Int) -> Unit = {}) {
        val winningNumber = forcedNumber ?: Random.nextInt(100)
        applyRaffleResult(winningNumber)
        onComplete(winningNumber)
    }

    fun setRaffleAutoDeclared(enabled: Boolean) {
        _isRaffleAutoDeclared.value = enabled
    }

    fun updateBankDetails(holderName: String, ifscCode: String, accountNumber: String) {
        viewModelScope.launch {
            repository.updateBankDetails(holderName, ifscCode, accountNumber)
        }
    }

    fun updateAdminDrawSettings(hh: Int, mm: Int, ss: Int, active: Boolean, winningNumber: Int?) {
        viewModelScope.launch {
            repository.updateAdminDrawSettings(hh, mm, ss, active, winningNumber)
        }
    }

    fun withdraw(amount: Int, onResult: (Boolean, String) -> Unit) {
        val currentAccount = userAccount.value ?: return
        if (amount < 100 || amount > 50000) {
            onResult(false, "Withdrawal amount must be between ₹100 and ₹50,000")
            return
        }
        if (currentAccount.credits < amount) {
            onResult(false, "Insufficient balance")
            return
        }
        if (currentAccount.bankHolderName.isBlank() || 
            currentAccount.bankAccountNumber.isBlank() || 
            currentAccount.bankIfscCode.isBlank()) {
            onResult(false, "Please fill and save bank details first")
            return
        }
        
        viewModelScope.launch {
            repository.createWithdrawalRequest(amount, currentAccount)
            repository.addCredits(-amount)
            onResult(true, "Withdrawal request of ₹$amount submitted successfully")
        }
    }

    fun updateWithdrawalRequestStatus(id: Int, status: String) {
        viewModelScope.launch {
            repository.updateWithdrawalRequestStatus(id, status)
        }
    }

    fun deposit(amount: Int, onResult: (Boolean, String) -> Unit) {
        val currentAccount = userAccount.value ?: return
        if (amount < 100 || amount > 50000) {
            onResult(false, "Deposit amount must be between ₹100 and ₹50,000")
            return
        }
        
        viewModelScope.launch {
            repository.createDepositRequest(amount, currentAccount)
            onResult(true, "Deposit request of ₹$amount submitted successfully. Waiting for admin approval.")
        }
    }

    fun updateDepositRequestStatus(id: Int, status: String) {
        viewModelScope.launch {
            repository.updateDepositRequestStatus(id, status)
        }
    }

    fun sendNotification(title: String, message: String) {
        viewModelScope.launch {
            repository.sendNotification(title, message)
        }
    }
    
    fun deleteNotification(id: Int) {
        viewModelScope.launch {
            repository.deleteNotification(id)
        }
    }

    private fun performDraw(forcedNumber: Int? = null) {
        viewModelScope.launch {
            val winningNumber = if (forcedNumber != null) {
                forcedNumber
            } else {
                val tickets = activeTickets.value
                val betAmounts = IntArray(100)
                var totalPool = 0
                for (ticket in tickets) {
                    if (ticket.number in 0..99 && !ticket.isDrawn) {
                        betAmounts[ticket.number] += ticket.amount
                        totalPool += ticket.amount
                    }
                }
                
                val maxAllowedPayout = (totalPool * 0.40).toInt()
                val purchasedCandidates = mutableListOf<Int>()
                val unpurchasedCandidates = mutableListOf<Int>()
                
                for (i in 0..99) {
                    val payout = betAmounts[i] * 85
                    if (payout <= maxAllowedPayout) {
                        if (betAmounts[i] > 0) {
                            purchasedCandidates.add(i)
                        } else {
                            unpurchasedCandidates.add(i)
                        }
                    }
                }
                
                if (purchasedCandidates.isNotEmpty()) {
                    purchasedCandidates[Random.nextInt(purchasedCandidates.size)]
                } else if (unpurchasedCandidates.isNotEmpty()) {
                    unpurchasedCandidates[Random.nextInt(unpurchasedCandidates.size)]
                } else {
                    Random.nextInt(100)
                }
            }
            
            _lastDrawnNumber.value = winningNumber
            repository.performDraw(winningNumber)

            val currentTickets = activeTickets.value
            val winningTickets = currentTickets.filter { it.number == winningNumber }
            val totalWon = winningTickets.sumOf { it.amount * 85 }
            
            _lastWonAmount.value = totalWon
            _lastDrawTickets.value = currentTickets
            _showDrawResultDialog.value = true
        }
    }

    fun sendSupportMessage(message: String, isFromAdmin: Boolean = false, targetUserId: Int? = null, targetUserName: String? = null) {
        viewModelScope.launch {
            if (isFromAdmin && targetUserId != null && targetUserName != null) {
                repository.sendSupportMessage(targetUserId, targetUserName, message, true)
            } else {
                val account = userAccount.value ?: return@launch
                repository.sendSupportMessage(account.id, account.name, message, false)
            }
        }
    }
    
    fun dismissWinDialog() {
        _lastWonAmount.value = 0
        _lastDrawnNumber.value = null
        _lastDrawTickets.value = emptyList()
        _showDrawResultDialog.value = false
    }

    fun dismissRaffleResultDialog() {
        _showRaffleResultDialog.value = false
    }

    companion object {
        const val TICKET_COST = 10
        const val PAYOUT_PER_WIN = 500
        const val DRAW_INTERVAL_SECONDS = 30 // Draw every 30 seconds for quick testing
    }
}

enum class DrawShift(val displayName: String, val rangeText: String, val isStopped: Boolean) {
    MORNING("Morning Draw Shift 🌅", "05:00 AM - 09:00 AM", false),
    DAY("Day Draw Shift ☀️", "09:00 AM - 03:00 PM", false),
    EVENING("Evening Draw Shift 🌆", "03:00 PM - 06:00 PM", false),
    NIGHT_PAUSE("Night Pause (Relaxed) 🌙", "06:00 PM - 05:00 AM", false)
}
