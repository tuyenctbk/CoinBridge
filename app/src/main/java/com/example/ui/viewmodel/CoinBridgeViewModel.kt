package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.common.engagement.EngagementTrafficController
import com.common.engagement.PromptType
import com.common.engagement.UserEngagementManager
import com.example.data.local.ConversionHistoryEntity
import com.example.data.local.FavoritePairEntity
import com.example.data.local.FavoriteUnitPairEntity
import com.example.data.local.UnitConversionHistoryEntity
import com.example.data.model.BillSplitResult
import com.example.data.model.Currency
import com.example.data.model.HistoricalRatePoint
import com.example.data.model.PhysicalUnit
import com.example.data.model.UnitCategory
import com.example.data.repository.CurrencyRepository
import com.example.ui.calculator.ExpressionEvaluator
import com.example.ui.calculator.ExpressionEvaluator.toCleanString
import com.example.ui.screens.OnboardingPreferenceManager
import com.example.ui.security.BiometricAuthManager
import com.example.ui.security.BiometricStatus
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.ThemePreferenceManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CoinBridgeViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CurrencyRepository(application)

    // Base & Targets
    private val _baseCurrency = MutableStateFlow(Currency.DEFAULT_BASE)
    val baseCurrency: StateFlow<Currency> = _baseCurrency.asStateFlow()

    private val _targetCurrencies = MutableStateFlow(Currency.DEFAULT_TARGETS)
    val targetCurrencies: StateFlow<List<Currency>> = _targetCurrencies.asStateFlow()

    // Calculator Expression & Amount
    private val _expressionInput = MutableStateFlow("100")
    val expressionInput: StateFlow<String> = _expressionInput.asStateFlow()

    private val _evaluatedAmount = MutableStateFlow(100.0)
    val evaluatedAmount: StateFlow<Double> = _evaluatedAmount.asStateFlow()

    // Rates State
    private val _currentRates = MutableStateFlow<Map<String, Double>>(emptyMap())
    val currentRates: StateFlow<Map<String, Double>> = _currentRates.asStateFlow()

    private val _convertedValues = MutableStateFlow<Map<String, Double>>(emptyMap())
    val convertedValues: StateFlow<Map<String, Double>> = _convertedValues.asStateFlow()

    private val _isOffline = MutableStateFlow(false)
    val isOffline: StateFlow<Boolean> = _isOffline.asStateFlow()

    private val _lastSyncTimestamp = MutableStateFlow(0L)
    val lastSyncTimestamp: StateFlow<Long> = _lastSyncTimestamp.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // Theme Mode & Onboarding State
    private val _themeMode = MutableStateFlow(ThemePreferenceManager.getThemeMode(application))
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _hasCompletedOnboarding = MutableStateFlow(OnboardingPreferenceManager.hasCompletedOnboarding(application))
    val hasCompletedOnboarding: StateFlow<Boolean> = _hasCompletedOnboarding.asStateFlow()

    // Biometric Security State
    private val _isBiometricLockEnabled = MutableStateFlow(BiometricAuthManager.isBiometricLockEnabled(application))
    val isBiometricLockEnabled: StateFlow<Boolean> = _isBiometricLockEnabled.asStateFlow()

    private val _isHistoryProtectionEnabled = MutableStateFlow(BiometricAuthManager.isHistoryProtectionEnabled(application))
    val isHistoryProtectionEnabled: StateFlow<Boolean> = _isHistoryProtectionEnabled.asStateFlow()

    private val _isSensitiveConversionAuthEnabled = MutableStateFlow(BiometricAuthManager.isSensitiveConversionAuthEnabled(application))
    val isSensitiveConversionAuthEnabled: StateFlow<Boolean> = _isSensitiveConversionAuthEnabled.asStateFlow()

    private val _isAppLocked = MutableStateFlow(_isBiometricLockEnabled.value)
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

    private val _isFinancialHistoryUnlocked = MutableStateFlow(false)
    val isFinancialHistoryUnlocked: StateFlow<Boolean> = _isFinancialHistoryUnlocked.asStateFlow()

    private val _isSensitiveSessionVerified = MutableStateFlow(false)
    val isSensitiveSessionVerified: StateFlow<Boolean> = _isSensitiveSessionVerified.asStateFlow()

    private val _biometricStatus = MutableStateFlow(BiometricAuthManager.checkBiometricStatus(application))
    val biometricStatus: StateFlow<BiometricStatus> = _biometricStatus.asStateFlow()

    private var lastBackgroundTimestamp: Long = 0L
    private var lastSensitiveAuthTimestamp: Long = 0L

    // Bill Splitter State
    private val _billAmountInput = MutableStateFlow("")
    val billAmountInput: StateFlow<String> = _billAmountInput.asStateFlow()

    private val _billTipPercentage = MutableStateFlow(15f)
    val billTipPercentage: StateFlow<Float> = _billTipPercentage.asStateFlow()

    private val _billSplitCount = MutableStateFlow(2)
    val billSplitCount: StateFlow<Int> = _billSplitCount.asStateFlow()

    private val _billForeignCurrency = MutableStateFlow(Currency.ALL_CURRENCIES.find { it.code == "EUR" } ?: Currency.DEFAULT_BASE)
    val billForeignCurrency: StateFlow<Currency> = _billForeignCurrency.asStateFlow()

    private val _billHomeCurrency = MutableStateFlow(Currency.DEFAULT_BASE)
    val billHomeCurrency: StateFlow<Currency> = _billHomeCurrency.asStateFlow()

    private val _billSplitResult = MutableStateFlow<BillSplitResult?>(null)
    val billSplitResult: StateFlow<BillSplitResult?> = _billSplitResult.asStateFlow()

    // Trends Chart State
    private val _trendFromCurrency = MutableStateFlow(Currency.DEFAULT_BASE)
    val trendFromCurrency: StateFlow<Currency> = _trendFromCurrency.asStateFlow()

    private val _trendToCurrency = MutableStateFlow(Currency.ALL_CURRENCIES.find { it.code == "EUR" } ?: Currency.DEFAULT_BASE)
    val trendToCurrency: StateFlow<Currency> = _trendToCurrency.asStateFlow()

    private val _trendDaysRange = MutableStateFlow(30)
    val trendDaysRange: StateFlow<Int> = _trendDaysRange.asStateFlow()

    private val _trendPoints = MutableStateFlow<List<HistoricalRatePoint>>(emptyList())
    val trendPoints: StateFlow<List<HistoricalRatePoint>> = _trendPoints.asStateFlow()

    private val _trendIsLoading = MutableStateFlow(false)
    val trendIsLoading: StateFlow<Boolean> = _trendIsLoading.asStateFlow()

    // 24-Hour Crypto-to-Fiat Mini Chart State
    private val _selectedCryptoCode = MutableStateFlow<String?>(null)
    private val _crypto24hPair = MutableStateFlow(Pair(Currency.find("BTC"), Currency.DEFAULT_BASE))
    val crypto24hPair: StateFlow<Pair<Currency, Currency>> = _crypto24hPair.asStateFlow()

    private val _crypto24hPoints = MutableStateFlow<List<HistoricalRatePoint>>(emptyList())
    val crypto24hPoints: StateFlow<List<HistoricalRatePoint>> = _crypto24hPoints.asStateFlow()

    private val _crypto24hIsLoading = MutableStateFlow(false)
    val crypto24hIsLoading: StateFlow<Boolean> = _crypto24hIsLoading.asStateFlow()

    // Unit Converter State
    private val _unitCategory = MutableStateFlow(UnitCategory.WEIGHT)
    val unitCategory: StateFlow<UnitCategory> = _unitCategory.asStateFlow()

    private val _unitFrom = MutableStateFlow(PhysicalUnit.DEFAULT_WEIGHT_FROM)
    val unitFrom: StateFlow<PhysicalUnit> = _unitFrom.asStateFlow()

    private val _unitTo = MutableStateFlow(PhysicalUnit.DEFAULT_WEIGHT_TO)
    val unitTo: StateFlow<PhysicalUnit> = _unitTo.asStateFlow()

    private val _unitExpressionInput = MutableStateFlow("1")
    val unitExpressionInput: StateFlow<String> = _unitExpressionInput.asStateFlow()

    private val _unitEvaluatedAmount = MutableStateFlow(1.0)
    val unitEvaluatedAmount: StateFlow<Double> = _unitEvaluatedAmount.asStateFlow()

    private val _unitConvertedValue = MutableStateFlow(PhysicalUnit.convert(1.0, PhysicalUnit.DEFAULT_WEIGHT_FROM, PhysicalUnit.DEFAULT_WEIGHT_TO))
    val unitConvertedValue: StateFlow<Double> = _unitConvertedValue.asStateFlow()

    private val _unitEquivalents = MutableStateFlow<Map<String, Double>>(emptyMap())
    val unitEquivalents: StateFlow<Map<String, Double>> = _unitEquivalents.asStateFlow()

    // Shake Gesture State
    private val shakePrefs = application.getSharedPreferences("coinbridge_shake_prefs", Context.MODE_PRIVATE)
    private val _isShakeEnabled = MutableStateFlow(shakePrefs.getBoolean("shake_enabled", true))
    val isShakeEnabled: StateFlow<Boolean> = _isShakeEnabled.asStateFlow()

    private val _shakeThresholdGForce = MutableStateFlow(shakePrefs.getFloat("shake_threshold_g", 2.5f))
    val shakeThresholdGForce: StateFlow<Float> = _shakeThresholdGForce.asStateFlow()

    // Engagement Traffic Controller & Manager
    val trafficController = EngagementTrafficController(application)
    val userEngagementManager = UserEngagementManager.getInstance(application)
    private val _activeEngagementPrompt = MutableStateFlow(PromptType.NONE)
    val activeEngagementPrompt: StateFlow<PromptType> = _activeEngagementPrompt.asStateFlow()

    // Database Flows
    val favoritePairs: StateFlow<List<FavoritePairEntity>> = repository.getFavoritePairs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val conversionHistory: StateFlow<List<ConversionHistoryEntity>> = repository.getConversionHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unitConversionHistory: StateFlow<List<UnitConversionHistoryEntity>> = repository.getUnitHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteUnits: StateFlow<List<FavoriteUnitPairEntity>> = repository.getFavoriteUnits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var refreshJob: Job? = null
    private var trendsJob: Job? = null
    private var crypto24hJob: Job? = null

    init {
        refreshRates()
        recalculateBill()
        loadTrends()
        recalculateUnitConversions()
        refreshBiometricStatus()
        trafficController.recordAppLaunch()
        userEngagementManager.recordAppLaunch()
        com.example.ui.donation.DonationManager.init(application)
        com.example.ui.donation.MilestoneTracker.init(application)
        com.example.ui.donation.MilestoneTracker.recordAppLaunch(application)
    }

    // Theme & Onboarding Actions
    fun setThemeMode(mode: AppThemeMode) {
        ThemePreferenceManager.setThemeMode(getApplication(), mode)
        _themeMode.value = mode
    }

    fun toggleTheme(currentlyDark: Boolean) {
        val nextMode = if (currentlyDark) AppThemeMode.LIGHT else AppThemeMode.DARK
        setThemeMode(nextMode)
    }

    fun completeOnboarding() {
        OnboardingPreferenceManager.setOnboardingCompleted(getApplication(), true)
        _hasCompletedOnboarding.value = true
    }

    fun replayOnboarding() {
        _hasCompletedOnboarding.value = false
    }

    // Biometric Security Actions
    fun setBiometricLockEnabled(enabled: Boolean) {
        BiometricAuthManager.setBiometricLockEnabled(getApplication(), enabled)
        _isBiometricLockEnabled.value = enabled
        if (!enabled) {
            _isAppLocked.value = false
        }
    }

    fun setHistoryProtectionEnabled(enabled: Boolean) {
        BiometricAuthManager.setHistoryProtectionEnabled(getApplication(), enabled)
        _isHistoryProtectionEnabled.value = enabled
        if (!enabled) {
            _isFinancialHistoryUnlocked.value = true
        } else {
            _isFinancialHistoryUnlocked.value = false
        }
    }

    fun setSensitiveConversionAuthEnabled(enabled: Boolean) {
        BiometricAuthManager.setSensitiveConversionAuthEnabled(getApplication(), enabled)
        _isSensitiveConversionAuthEnabled.value = enabled
        if (!enabled) {
            _isSensitiveSessionVerified.value = true
        } else {
            _isSensitiveSessionVerified.value = false
            lastSensitiveAuthTimestamp = 0L
        }
    }

    fun lockApp() {
        _isFinancialHistoryUnlocked.value = false
        _isSensitiveSessionVerified.value = false
        lastSensitiveAuthTimestamp = 0L
        if (_isBiometricLockEnabled.value) {
            _isAppLocked.value = true
        }
    }

    fun unlockApp() {
        _isAppLocked.value = false
        markSensitiveSessionVerified()
    }

    fun unlockFinancialHistory() {
        _isFinancialHistoryUnlocked.value = true
        markSensitiveSessionVerified()
    }

    fun lockFinancialHistory() {
        _isFinancialHistoryUnlocked.value = false
    }

    fun markSensitiveSessionVerified(now: Long = System.currentTimeMillis()) {
        lastSensitiveAuthTimestamp = now
        _isSensitiveSessionVerified.value = true
    }

    fun isSensitiveSessionValid(now: Long = System.currentTimeMillis()): Boolean {
        val gracePeriodMs = 120_000L // 2 minutes verified session window
        val valid = lastSensitiveAuthTimestamp > 0L && (now - lastSensitiveAuthTimestamp) <= gracePeriodMs
        if (!valid && _isSensitiveSessionVerified.value) {
            _isSensitiveSessionVerified.value = false
        }
        return valid
    }

    fun requiresBiometricForCurrentConversion(now: Long = System.currentTimeMillis()): Boolean {
        if (!_isSensitiveConversionAuthEnabled.value) return false
        if (!_biometricStatus.value.canAuthenticate) return false
        val isSensitive = BiometricAuthManager.isSensitiveConversion(
            amount = _evaluatedAmount.value,
            isBaseCrypto = _baseCurrency.value.isCrypto
        )
        return isSensitive && !isSensitiveSessionValid(now)
    }

    fun onAppBackgrounded(now: Long = System.currentTimeMillis()) {
        lastBackgroundTimestamp = now
    }

    fun onAppForegrounded(now: Long = System.currentTimeMillis()) {
        val backgroundLockDelayMs = 15_000L
        if (lastBackgroundTimestamp > 0L && (now - lastBackgroundTimestamp) >= backgroundLockDelayMs) {
            _isFinancialHistoryUnlocked.value = false
            _isSensitiveSessionVerified.value = false
            lastSensitiveAuthTimestamp = 0L
            if (_isBiometricLockEnabled.value) {
                _isAppLocked.value = true
            }
        }
        lastBackgroundTimestamp = 0L
    }

    fun refreshBiometricStatus() {
        _biometricStatus.value = BiometricAuthManager.checkBiometricStatus(getApplication())
    }

    fun refreshRates(isManual: Boolean = false) {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _isLoading.value = true
            val (rates, offline) = repository.fetchLatestRates(_baseCurrency.value.code)
            _currentRates.value = rates
            _isOffline.value = offline
            _lastSyncTimestamp.value = repository.lastSyncTimestamp
            _isLoading.value = false

            recalculateConversions()
            recalculateBill()
            loadCrypto24hTrend()
            if (isManual) {
                userEngagementManager.recordManualRefresh()
                evaluateEngagementPrompt(isCriticalFlowActive = false)
            }
        }
    }

    fun onKeyInput(key: String) {
        val updated = ExpressionEvaluator.onKeyPress(_expressionInput.value, key)
        _expressionInput.value = updated
        _evaluatedAmount.value = ExpressionEvaluator.evaluate(updated)
        recalculateConversions(logToHistory = key == "=")
        if (key == "=") {
            // MilestoneTracker.recordConversionSuccess internally notifies DonationManager
            com.example.ui.donation.MilestoneTracker.recordConversionSuccess(getApplication())
            trafficController.recordSuccessfulTask()
            userEngagementManager.recordSuccessfulOperation()
            evaluateEngagementPrompt(isCriticalFlowActive = false)
        }
    }

    fun setBaseCurrency(currency: Currency) {
        val oldBase = _baseCurrency.value
        if (oldBase.code == currency.code) return
        _baseCurrency.value = currency

        // If target list contains the new base, remove it; guarantee at least 1 target remains
        val filteredTargets = _targetCurrencies.value.filter { it.code != currency.code }
        _targetCurrencies.value = if (filteredTargets.isEmpty()) listOf(oldBase) else filteredTargets

        refreshRates()
    }

    fun getUnitRate(fromCode: String, toCode: String): Double {
        val fromUpper = fromCode.uppercase()
        val toUpper = toCode.uppercase()
        if (fromUpper == toUpper) return 1.0
        val rates = _currentRates.value
        val fromRate = rates[fromUpper]
        val toRate = rates[toUpper]
        if (fromRate != null && fromRate > 0.0 && toRate != null && toRate > 0.0) {
            return toRate / fromRate
        }
        val converted = _convertedValues.value[toUpper]
        val amount = _evaluatedAmount.value
        return if (converted != null && amount > 0.0) converted / amount else 1.0
    }

    fun addTargetCurrency(currency: Currency) {
        if (_targetCurrencies.value.any { it.code == currency.code } || currency.code == _baseCurrency.value.code) return
        _targetCurrencies.value = _targetCurrencies.value + currency
        if (currency.isCrypto && !_baseCurrency.value.isCrypto) {
            _selectedCryptoCode.value = currency.code
        }
        recalculateConversions()
        loadCrypto24hTrend()
    }

    fun removeTargetCurrency(currency: Currency) {
        if (_targetCurrencies.value.size <= 1) return // Keep at least 1 target
        _targetCurrencies.value = _targetCurrencies.value.filter { it.code != currency.code }
        if (_selectedCryptoCode.value == currency.code) {
            _selectedCryptoCode.value = null
        }
        recalculateConversions()
        loadCrypto24hTrend()
    }

    fun swapBaseWithTarget(target: Currency) {
        val oldBase = _baseCurrency.value
        _baseCurrency.value = target
        _targetCurrencies.value = _targetCurrencies.value.map {
            if (it.code == target.code) oldBase else it
        }
        refreshRates()
    }

    fun selectCryptoFor24hChart(crypto: Currency) {
        if (!crypto.isCrypto) return
        _selectedCryptoCode.value = crypto.code
        loadCrypto24hTrend()
    }

    private fun resolveActiveCryptoFiatPair(): Pair<Currency, Currency> {
        val base = _baseCurrency.value
        val targets = _targetCurrencies.value
        return if (base.isCrypto) {
            val fiat = targets.firstOrNull { !it.isCrypto } ?: Currency.DEFAULT_BASE
            Pair(base, fiat)
        } else {
            val targetCryptos = targets.filter { it.isCrypto }
            val chosenCode = _selectedCryptoCode.value
            val crypto = chosenCode?.let { code ->
                targetCryptos.find { it.code == code }
                    ?: Currency.ALL_CURRENCIES.find { it.code == code && it.isCrypto }
            } ?: targetCryptos.firstOrNull() ?: Currency.find("BTC")
            Pair(crypto, base)
        }
    }

    fun loadCrypto24hTrend() {
        val pair = resolveActiveCryptoFiatPair()
        _crypto24hPair.value = pair
        crypto24hJob?.cancel()
        crypto24hJob = viewModelScope.launch {
            _crypto24hIsLoading.value = true
            val points = repository.getCrypto24hTrend(
                cryptoCode = pair.first.code,
                fiatCode = pair.second.code,
                currentRates = _currentRates.value
            )
            _crypto24hPoints.value = points
            _crypto24hIsLoading.value = false
        }
    }

    private fun recalculateConversions(logToHistory: Boolean = false) {
        viewModelScope.launch {
            val amount = _evaluatedAmount.value
            val rates = _currentRates.value
            val fromCode = _baseCurrency.value.code

            val map = mutableMapOf<String, Double>()
            _targetCurrencies.value.forEach { target ->
                val converted = repository.convertAmount(amount, fromCode, target.code, rates)
                map[target.code] = converted
            }
            _convertedValues.value = map

            // Log conversion only when explicitly confirmed with '=' to avoid keystroke DB flooding
            if (logToHistory && amount > 0.0 && _targetCurrencies.value.isNotEmpty()) {
                val firstTarget = _targetCurrencies.value.first()
                val converted = map[firstTarget.code] ?: 0.0
                repository.logConversion(fromCode, firstTarget.code, amount, converted)
            }
        }
    }

    // Bill Splitter Functions
    fun setBillAmount(input: String) {
        // Allow only valid decimal characters with at most one decimal point
        val filtered = buildString {
            var hasDot = false
            for (c in input) {
                if (c.isDigit()) {
                    append(c)
                } else if (c == '.' && !hasDot) {
                    hasDot = true
                    append(c)
                }
            }
        }
        _billAmountInput.value = filtered
        recalculateBill()
    }

    fun setBillTipPercentage(percentage: Float) {
        _billTipPercentage.value = percentage
        recalculateBill()
    }

    fun setBillSplitCount(count: Int) {
        _billSplitCount.value = count.coerceIn(1, 20)
        recalculateBill()
    }

    fun setBillForeignCurrency(currency: Currency) {
        _billForeignCurrency.value = currency
        recalculateBill()
    }

    fun setBillHomeCurrency(currency: Currency) {
        _billHomeCurrency.value = currency
        recalculateBill()
    }

    fun swapBillCurrencies() {
        val prevForeign = _billForeignCurrency.value
        _billForeignCurrency.value = _billHomeCurrency.value
        _billHomeCurrency.value = prevForeign
        recalculateBill()
    }

    private fun recalculateBill() {
        viewModelScope.launch {
            val raw = _billAmountInput.value.toDoubleOrNull() ?: 0.0
            val tipPct = _billTipPercentage.value
            val count = _billSplitCount.value
            val foreign = _billForeignCurrency.value
            val home = _billHomeCurrency.value

            val tipAmount = raw * (tipPct / 100.0)
            val totalBill = raw + tipAmount
            val perPersonRaw = if (count > 0) totalBill / count else totalBill

            // Convert per person to home currency
            val rate = repository.convertAmount(1.0, foreign.code, home.code, _currentRates.value)
            val perPersonConverted = perPersonRaw * rate

            _billSplitResult.value = BillSplitResult(
                rawAmount = raw,
                tipPercentage = tipPct,
                tipAmount = tipAmount,
                totalBillAmount = totalBill,
                splitCount = count,
                perPersonOriginal = perPersonRaw,
                perPersonConverted = perPersonConverted,
                fromCurrency = foreign,
                toCurrency = home,
                conversionRate = rate
            )
        }
    }

    // Trends Chart Functions
    fun setTrendPair(from: Currency, to: Currency) {
        _trendFromCurrency.value = from
        _trendToCurrency.value = to
        loadTrends()
    }

    fun setTrendDaysRange(days: Int) {
        _trendDaysRange.value = days
        loadTrends()
    }

    fun loadTrends() {
        trendsJob?.cancel()
        trendsJob = viewModelScope.launch {
            _trendIsLoading.value = true
            val points = repository.getHistoricalTrends(
                fromCode = _trendFromCurrency.value.code,
                toCode = _trendToCurrency.value.code,
                days = _trendDaysRange.value
            )
            _trendPoints.value = points
            _trendIsLoading.value = false
        }
    }

    // Favorites Management
    fun toggleFavoritePair(fromCode: String, toCode: String) {
        viewModelScope.launch {
            val isFav = favoritePairs.value.any { it.fromCode == fromCode && it.toCode == toCode }
            if (isFav) {
                repository.removeFavorite(fromCode, toCode)
            } else {
                repository.addFavorite(fromCode, toCode)
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    // Unit Conversion Functions
    fun setUnitCategory(category: UnitCategory) {
        if (_unitCategory.value == category) return
        _unitCategory.value = category
        when (category) {
            UnitCategory.WEIGHT -> {
                _unitFrom.value = PhysicalUnit.DEFAULT_WEIGHT_FROM
                _unitTo.value = PhysicalUnit.DEFAULT_WEIGHT_TO
            }
            UnitCategory.LENGTH -> {
                _unitFrom.value = PhysicalUnit.DEFAULT_LENGTH_FROM
                _unitTo.value = PhysicalUnit.DEFAULT_LENGTH_TO
            }
        }
        recalculateUnitConversions()
    }

    fun setUnitFrom(unit: PhysicalUnit) {
        _unitFrom.value = unit
        recalculateUnitConversions()
    }

    fun setUnitTo(unit: PhysicalUnit) {
        _unitTo.value = unit
        recalculateUnitConversions()
    }

    fun swapUnits() {
        val temp = _unitFrom.value
        _unitFrom.value = _unitTo.value
        _unitTo.value = temp
        recalculateUnitConversions()
    }

    fun restoreUnitFromHistory(from: PhysicalUnit, to: PhysicalUnit, value: Double) {
        _unitCategory.value = from.category
        _unitFrom.value = from
        _unitTo.value = to
        val formatted = PhysicalUnit.formatUnitValue(value)
        _unitExpressionInput.value = formatted
        _unitEvaluatedAmount.value = value
        recalculateUnitConversions()
    }

    fun onUnitKeyInput(key: String) {
        val updated = ExpressionEvaluator.onKeyPress(_unitExpressionInput.value, key)
        _unitExpressionInput.value = updated
        _unitEvaluatedAmount.value = ExpressionEvaluator.evaluate(updated)
        recalculateUnitConversions()
        if (key == "=") {
            // MilestoneTracker.recordConversionSuccess internally notifies DonationManager
            com.example.ui.donation.MilestoneTracker.recordConversionSuccess(getApplication())
            logUnitConversion()
        }
    }

    var activeTab: String = "CONVERTER"
    var isOverlayActive: Boolean = false

    fun isHardwareCalcInputAllowed(): Boolean {
        return !_isAppLocked.value && !isOverlayActive && (activeTab == "CONVERTER" || activeTab == "UNIT")
    }

    fun onHardwareKeyInput(key: String) {
        when (activeTab) {
            "CONVERTER" -> onKeyInput(key)
            "UNIT" -> onUnitKeyInput(key)
            else -> Unit
        }
    }

    fun recalculateUnitConversions() {
        val amount = _unitEvaluatedAmount.value
        val from = _unitFrom.value
        val to = _unitTo.value
        _unitConvertedValue.value = PhysicalUnit.convert(amount, from, to)

        val categoryUnits = PhysicalUnit.getUnitsForCategory(_unitCategory.value)
        val matrix = mutableMapOf<String, Double>()
        categoryUnits.forEach { unit ->
            matrix[unit.id] = PhysicalUnit.convert(amount, from, unit)
        }
        _unitEquivalents.value = matrix
    }

    fun logUnitConversion() {
        viewModelScope.launch {
            val amount = _unitEvaluatedAmount.value
            if (amount > 0.0) {
                repository.logUnitConversion(
                    category = _unitCategory.value.name,
                    fromUnitId = _unitFrom.value.id,
                    toUnitId = _unitTo.value.id,
                    fromValue = amount,
                    toValue = _unitConvertedValue.value
                )
                userEngagementManager.recordSuccessfulConversion()
                trafficController.recordSuccessfulTask()
                evaluateEngagementPrompt(isCriticalFlowActive = false)
            }
        }
    }

    fun toggleFavoriteUnit(fromUnitId: String, toUnitId: String) {
        viewModelScope.launch {
            val isFav = favoriteUnits.value.any { it.fromUnitId == fromUnitId && it.toUnitId == toUnitId }
            if (isFav) {
                repository.removeFavoriteUnit(fromUnitId, toUnitId)
            } else {
                repository.toggleFavoriteUnit(_unitCategory.value.name, fromUnitId, toUnitId)
            }
        }
    }

    fun clearUnitHistory() {
        viewModelScope.launch {
            repository.clearUnitHistory()
        }
    }

    // Shake Gesture Handlers
    fun setShakeEnabled(enabled: Boolean) {
        shakePrefs.edit().putBoolean("shake_enabled", enabled).apply()
        _isShakeEnabled.value = enabled
    }

    fun setShakeThresholdGForce(threshold: Float) {
        shakePrefs.edit().putFloat("shake_threshold_g", threshold).apply()
        _shakeThresholdGForce.value = threshold
    }

    fun onDeviceShaken() {
        val firstTarget = _targetCurrencies.value.firstOrNull()
        if (firstTarget != null) {
            swapBaseWithTarget(firstTarget)
        }
    }

    // Engagement Traffic Controller Actions
    fun evaluateEngagementPrompt(isCriticalFlowActive: Boolean = false) {
        val prompt = userEngagementManager.checkPromptEligibility(isCriticalFlowActive = isCriticalFlowActive)
            .let { if (it == PromptType.NONE) trafficController.evaluateNextEligiblePrompt(isCriticalFlowActive = isCriticalFlowActive) else it }
        if (prompt != PromptType.NONE) {
            _activeEngagementPrompt.value = prompt
            userEngagementManager.recordPromptShown(prompt)
            trafficController.recordPromptShown(prompt)
        }
    }

    fun triggerManualRating() {
        _activeEngagementPrompt.value = PromptType.RATE_APP
    }

    fun triggerManualShare() {
        _activeEngagementPrompt.value = PromptType.SHARE_APP
    }

    fun dismissEngagementPrompt() {
        _activeEngagementPrompt.value = PromptType.NONE
    }

    fun markRatingCompleted() {
        userEngagementManager.markRatingCompleted()
        trafficController.markRatingCompleted()
        _activeEngagementPrompt.value = PromptType.NONE
    }

    fun markShareCompleted() {
        userEngagementManager.markShareCompleted()
        trafficController.markShareCompleted()
        _activeEngagementPrompt.value = PromptType.NONE
    }
}
