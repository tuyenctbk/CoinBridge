package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import com.common.shake.ui.ShakeSensitivitySettingCard
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.example.R
import com.example.data.local.ConversionHistoryEntity
import com.example.data.local.FavoritePairEntity
import com.example.data.local.FavoriteUnitPairEntity
import com.example.data.local.UnitConversionHistoryEntity
import com.example.data.model.Currency
import com.example.data.model.PhysicalUnit
import com.example.ui.calculator.ExpressionEvaluator.toCleanString
import com.example.ui.donation.DonationManager
import com.example.ui.security.BiometricAuthManager
import com.example.ui.theme.Amber400
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.viewmodel.CoinBridgeViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FavoritesHistoryScreen(
    viewModel: CoinBridgeViewModel,
    onOpenDonationSheet: () -> Unit = {},
    onOpenSupportScreen: () -> Unit = {},
    onNavigateToConverter: () -> Unit = {},
    onNavigateToUnit: () -> Unit = {},
    onReplayOnboarding: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity

    val favoritePairs by viewModel.favoritePairs.collectAsState()
    val historyList by viewModel.conversionHistory.collectAsState()
    val favoriteUnits by viewModel.favoriteUnits.collectAsState()
    val unitHistoryList by viewModel.unitConversionHistory.collectAsState()
    val isOffline by viewModel.isOffline.collectAsState()
    val lastSync by viewModel.lastSyncTimestamp.collectAsState()
    val isBiometricLockEnabled by viewModel.isBiometricLockEnabled.collectAsState()
    val isHistoryProtectionEnabled by viewModel.isHistoryProtectionEnabled.collectAsState()
    val isFinancialHistoryUnlocked by viewModel.isFinancialHistoryUnlocked.collectAsState()
    val isSensitiveConversionAuthEnabled by viewModel.isSensitiveConversionAuthEnabled.collectAsState()
    val biometricStatus by viewModel.biometricStatus.collectAsState()
    val isShakeEnabled by viewModel.isShakeEnabled.collectAsState()
    val shakeThresholdGForce by viewModel.shakeThresholdGForce.collectAsState()

    val isSupporter by DonationManager.isSupporter.collectAsState()
    val supporterTier by DonationManager.supporterTier.collectAsState()

    var showClearConfirmDialog by remember { mutableStateOf(false) }

    val sdf = remember { SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()) }
    val lastSyncFormatted = if (lastSync > 0) sdf.format(Date(lastSync)) else stringResource(R.string.status_offline_cached)

    val isHistoryLocked = isHistoryProtectionEnabled && !isFinancialHistoryUnlocked

    fun requestUnlockHistory() {
        if (activity != null && biometricStatus.canAuthenticate) {
            BiometricAuthManager.promptBiometric(
                activity = activity,
                title = context.getString(R.string.biometric_history_locked_title),
                subtitle = context.getString(R.string.biometric_protect_history_desc),
                onSuccess = {
                    viewModel.unlockFinancialHistory()
                },
                onError = { err ->
                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                }
            )
        } else {
            viewModel.unlockFinancialHistory()
            Toast.makeText(context, context.getString(R.string.biometric_not_enrolled_session_toast), Toast.LENGTH_SHORT).show()
        }
    }

    fun requestClearHistory() {
        if (isBiometricLockEnabled && activity != null) {
            BiometricAuthManager.promptBiometric(
                activity = activity,
                title = context.getString(R.string.biometric_confirm_delete_title),
                subtitle = context.getString(R.string.biometric_confirm_delete_subtitle),
                description = context.getString(R.string.biometric_confirm_delete_desc),
                onSuccess = {
                    viewModel.clearHistory()
                    viewModel.clearUnitHistory()
                    Toast.makeText(context, context.getString(R.string.history_cleared_toast), Toast.LENGTH_SHORT).show()
                },
                onError = { err ->
                    Toast.makeText(context, context.getString(R.string.biometric_auth_error_toast, err), Toast.LENGTH_SHORT).show()
                }
            )
        } else {
            showClearConfirmDialog = true
        }
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            icon = { Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(stringResource(R.string.clear_history_dialog_title)) },
            text = { Text(stringResource(R.string.clear_history_dialog_msg)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearHistory()
                        viewModel.clearUnitHistory()
                        showClearConfirmDialog = false
                        Toast.makeText(context, context.getString(R.string.history_cleared_toast), Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("confirm_clear_history_btn")
                ) {
                    Text(stringResource(R.string.action_clear_all), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        val isWideScreen = maxWidth >= 640.dp

        if (isWideScreen) {
            // Tablet / Desktop 2-Column Responsive Layout
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Left Column: Status, Biometric Security, Support Section & Saved Pairs
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        SyncStatusCard(
                            isOffline = isOffline,
                            lastSyncFormatted = lastSyncFormatted,
                            onSync = { viewModel.refreshRates(isManual = true) }
                        )
                    }

                    item {
                        BiometricSecurityCard(
                            isBiometricEnabled = isBiometricLockEnabled,
                            isHistoryProtectionEnabled = isHistoryProtectionEnabled,
                            isSensitiveConversionAuthEnabled = isSensitiveConversionAuthEnabled,
                            biometricStatusDescription = biometricStatus.description,
                            canAuthenticate = biometricStatus.canAuthenticate,
                            hasBiometricEnrolled = biometricStatus.hasBiometricEnrolled,
                            onToggleAppLock = { enabled ->
                                if (!enabled) {
                                    viewModel.setBiometricLockEnabled(false)
                                } else if (activity != null && biometricStatus.canAuthenticate) {
                                    BiometricAuthManager.promptBiometric(
                                        activity = activity,
                                        title = context.getString(R.string.biometric_enable_quick_action),
                                        subtitle = context.getString(R.string.biometric_enable_subtitle),
                                        onSuccess = {
                                            viewModel.setBiometricLockEnabled(true)
                                            Toast.makeText(context, context.getString(R.string.biometric_enabled_toast), Toast.LENGTH_SHORT).show()
                                        },
                                        onError = { err ->
                                            Toast.makeText(context, context.getString(R.string.biometric_verify_error_toast, err), Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                } else {
                                    Toast.makeText(context, context.getString(R.string.biometric_open_settings_toast), Toast.LENGTH_SHORT).show()
                                }
                            },
                            onToggleHistoryProtection = { viewModel.setHistoryProtectionEnabled(it) },
                            onToggleSensitiveConversion = { viewModel.setSensitiveConversionAuthEnabled(it) },
                            onEnrollBiometrics = {
                                try {
                                    context.startActivity(BiometricAuthManager.createBiometricEnrollIntent())
                                } catch (_: Exception) {
                                    Toast.makeText(context, context.getString(R.string.biometric_open_settings_toast), Toast.LENGTH_SHORT).show()
                                }
                            },
                            onLockNow = { viewModel.lockApp() }
                        )
                    }

                    // Device Shake Sensitivity Controller
                    item {
                        ShakeSensitivitySettingCard(
                            isEnabled = isShakeEnabled,
                            thresholdGForce = shakeThresholdGForce,
                            onEnabledChanged = { viewModel.setShakeEnabled(it) },
                            onThresholdChanged = { viewModel.setShakeThresholdGForce(it) }
                        )
                    }

                    // Static Permanent Support Development Section
                    item {
                        SupportDevelopmentCard(
                            isSupporter = isSupporter,
                            supporterTier = supporterTier,
                            onOpenSupportScreen = onOpenSupportScreen,
                            onRateApp = { viewModel.triggerManualRating() },
                            onShareApp = { viewModel.triggerManualShare() },
                            onReplayOnboarding = onReplayOnboarding
                        )
                    }

                    item {
                        SectionHeader(icon = Icons.Default.Star, title = stringResource(R.string.saved_currency_pairs))
                    }

                    if (favoritePairs.isEmpty()) {
                        item { EmptyCard(text = stringResource(R.string.no_favorite_currencies)) }
                    } else {
                        items(favoritePairs, key = { it.id }) { fav ->
                            FavoritePairItem(
                                favorite = fav,
                                onSelect = {
                                    viewModel.setBaseCurrency(Currency.find(fav.fromCode))
                                    viewModel.addTargetCurrency(Currency.find(fav.toCode))
                                    onNavigateToConverter()
                                },
                                onDelete = { viewModel.toggleFavoritePair(fav.fromCode, fav.toCode) }
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        SectionHeader(icon = Icons.Default.Straighten, title = stringResource(R.string.saved_unit_pairs))
                    }

                    if (favoriteUnits.isEmpty()) {
                        item { EmptyCard(text = stringResource(R.string.no_favorite_units)) }
                    } else {
                        items(favoriteUnits, key = { it.id }) { fav ->
                            FavoriteUnitItem(
                                favorite = fav,
                                onSelect = {
                                    val f = PhysicalUnit.find(fav.fromUnitId)
                                    val t = PhysicalUnit.find(fav.toUnitId)
                                    viewModel.setUnitCategory(f.category)
                                    viewModel.setUnitFrom(f)
                                    viewModel.setUnitTo(t)
                                    onNavigateToUnit()
                                },
                                onDelete = { viewModel.toggleFavoriteUnit(fav.fromUnitId, fav.toUnitId) }
                            )
                        }
                    }
                }

                // Right Column: Conversion History Logs
                LazyColumn(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionHeader(icon = Icons.Default.History, title = stringResource(R.string.currency_history_logs))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isHistoryProtectionEnabled && !isHistoryLocked) {
                                    IconButton(
                                        onClick = { viewModel.lockFinancialHistory() },
                                        modifier = Modifier.testTag("lock_history_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = stringResource(R.string.biometric_lock_history_btn),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                if (!isHistoryLocked && (historyList.isNotEmpty() || unitHistoryList.isNotEmpty())) {
                                    IconButton(
                                        onClick = { requestClearHistory() },
                                        modifier = Modifier.testTag("clear_history_btn")
                                    ) {
                                        Icon(Icons.Default.DeleteSweep, contentDescription = stringResource(R.string.action_clear_all), tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }

                    if (isHistoryLocked) {
                        item {
                            BiometricHistoryGateCard(
                                recordCount = historyList.size,
                                canAuthenticate = biometricStatus.canAuthenticate,
                                onUnlock = { requestUnlockHistory() },
                                onOpenSettings = {
                                    try {
                                        context.startActivity(BiometricAuthManager.createBiometricEnrollIntent())
                                    } catch (_: Exception) {
                                        Unit
                                    }
                                }
                            )
                        }
                    } else if (historyList.isEmpty()) {
                        item { EmptyCard(text = stringResource(R.string.no_currency_history)) }
                    } else {
                        items(historyList, key = { it.id }) { item ->
                            HistoryRowItem(history = item, sdf = sdf)
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        SectionHeader(icon = Icons.Default.Straighten, title = stringResource(R.string.unit_history_logs))
                    }

                    if (unitHistoryList.isEmpty()) {
                        item { EmptyCard(text = stringResource(R.string.no_unit_history)) }
                    } else {
                        items(unitHistoryList, key = { it.id }) { item ->
                            UnitHistoryRowItem(history = item, sdf = sdf)
                        }
                    }
                }
            }
        } else {
            // Compact Phone Vertical Layout
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { Spacer(modifier = Modifier.height(4.dp)) }

                // 1. Sync & Cache Status
                item {
                    SyncStatusCard(
                        isOffline = isOffline,
                        lastSyncFormatted = lastSyncFormatted,
                        onSync = { viewModel.refreshRates(isManual = true) }
                    )
                }

                // 2. Biometric Security Privacy Card
                item {
                    BiometricSecurityCard(
                        isBiometricEnabled = isBiometricLockEnabled,
                        isHistoryProtectionEnabled = isHistoryProtectionEnabled,
                        isSensitiveConversionAuthEnabled = isSensitiveConversionAuthEnabled,
                        biometricStatusDescription = biometricStatus.description,
                        canAuthenticate = biometricStatus.canAuthenticate,
                        hasBiometricEnrolled = biometricStatus.hasBiometricEnrolled,
                        onToggleAppLock = { enabled ->
                            if (!enabled) {
                                viewModel.setBiometricLockEnabled(false)
                            } else if (activity != null && biometricStatus.canAuthenticate) {
                                BiometricAuthManager.promptBiometric(
                                    activity = activity,
                                    title = context.getString(R.string.biometric_enable_quick_action),
                                    subtitle = context.getString(R.string.biometric_enable_subtitle),
                                    onSuccess = {
                                        viewModel.setBiometricLockEnabled(true)
                                        Toast.makeText(context, context.getString(R.string.biometric_enabled_toast), Toast.LENGTH_SHORT).show()
                                    },
                                    onError = { err ->
                                        Toast.makeText(context, context.getString(R.string.biometric_verify_error_toast, err), Toast.LENGTH_SHORT).show()
                                    }
                                )
                            } else {
                                Toast.makeText(context, context.getString(R.string.biometric_open_settings_toast), Toast.LENGTH_SHORT).show()
                            }
                        },
                        onToggleHistoryProtection = { viewModel.setHistoryProtectionEnabled(it) },
                        onToggleSensitiveConversion = { viewModel.setSensitiveConversionAuthEnabled(it) },
                        onEnrollBiometrics = {
                            try {
                                context.startActivity(BiometricAuthManager.createBiometricEnrollIntent())
                            } catch (_: Exception) {
                                Toast.makeText(context, context.getString(R.string.biometric_open_settings_toast), Toast.LENGTH_SHORT).show()
                            }
                        },
                        onLockNow = { viewModel.lockApp() }
                    )
                }

                // 2b. Device Shake Gesture Control Card
                item {
                    ShakeSensitivitySettingCard(
                        isEnabled = isShakeEnabled,
                        thresholdGForce = shakeThresholdGForce,
                        onEnabledChanged = { viewModel.setShakeEnabled(it) },
                        onThresholdChanged = { viewModel.setShakeThresholdGForce(it) }
                    )
                }

                // 3. Static Permanent Support Development Section in Settings
                item {
                    SupportDevelopmentCard(
                        isSupporter = isSupporter,
                        supporterTier = supporterTier,
                        onOpenSupportScreen = onOpenSupportScreen,
                        onRateApp = { viewModel.triggerManualRating() },
                        onShareApp = { viewModel.triggerManualShare() },
                        onReplayOnboarding = onReplayOnboarding
                    )
                }

                // 4. Favorite Pairs Section
                item {
                    SectionHeader(icon = Icons.Default.Star, title = stringResource(R.string.saved_currency_pairs))
                }

                if (favoritePairs.isEmpty()) {
                    item { EmptyCard(text = stringResource(R.string.no_favorite_currencies)) }
                } else {
                    items(favoritePairs, key = { it.id }) { fav ->
                        FavoritePairItem(
                            favorite = fav,
                            onSelect = {
                                viewModel.setBaseCurrency(Currency.find(fav.fromCode))
                                viewModel.addTargetCurrency(Currency.find(fav.toCode))
                                onNavigateToConverter()
                            },
                            onDelete = { viewModel.toggleFavoritePair(fav.fromCode, fav.toCode) }
                        )
                    }
                }

                // 4b. Favorite Unit Pairs Section
                item {
                    SectionHeader(icon = Icons.Default.Straighten, title = stringResource(R.string.saved_unit_pairs))
                }

                if (favoriteUnits.isEmpty()) {
                    item { EmptyCard(text = stringResource(R.string.no_favorite_units)) }
                } else {
                    items(favoriteUnits, key = { it.id }) { fav ->
                        FavoriteUnitItem(
                            favorite = fav,
                            onSelect = {
                                val f = PhysicalUnit.find(fav.fromUnitId)
                                val t = PhysicalUnit.find(fav.toUnitId)
                                viewModel.setUnitCategory(f.category)
                                viewModel.setUnitFrom(f)
                                viewModel.setUnitTo(t)
                                onNavigateToUnit()
                            },
                            onDelete = { viewModel.toggleFavoriteUnit(fav.fromUnitId, fav.toUnitId) }
                        )
                    }
                }

                // 5. Conversion History Section
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(icon = Icons.Default.History, title = stringResource(R.string.currency_history_logs))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isHistoryProtectionEnabled && !isHistoryLocked) {
                                IconButton(
                                    onClick = { viewModel.lockFinancialHistory() },
                                    modifier = Modifier.testTag("lock_history_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = stringResource(R.string.biometric_lock_history_btn),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (!isHistoryLocked && (historyList.isNotEmpty() || unitHistoryList.isNotEmpty())) {
                                IconButton(
                                    onClick = { requestClearHistory() },
                                    modifier = Modifier.testTag("clear_history_btn")
                                ) {
                                    Icon(Icons.Default.DeleteSweep, contentDescription = stringResource(R.string.action_clear_all), tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                if (isHistoryLocked) {
                    item {
                        BiometricHistoryGateCard(
                            recordCount = historyList.size,
                            canAuthenticate = biometricStatus.canAuthenticate,
                            onUnlock = { requestUnlockHistory() },
                            onOpenSettings = {
                                try {
                                    context.startActivity(BiometricAuthManager.createBiometricEnrollIntent())
                                } catch (_: Exception) {
                                    Unit
                                }
                            }
                        )
                    }
                } else if (historyList.isEmpty()) {
                    item { EmptyCard(text = stringResource(R.string.no_currency_history)) }
                } else {
                    items(historyList, key = { it.id }) { item ->
                        HistoryRowItem(history = item, sdf = sdf)
                    }
                }

                // 5b. Unit Conversion History Section
                item {
                    SectionHeader(icon = Icons.Default.Straighten, title = stringResource(R.string.unit_history_logs))
                }

                if (unitHistoryList.isEmpty()) {
                    item { EmptyCard(text = stringResource(R.string.no_unit_history)) }
                } else {
                    items(unitHistoryList, key = { it.id }) { item ->
                        UnitHistoryRowItem(history = item, sdf = sdf)
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun SupportDevelopmentCard(
    isSupporter: Boolean,
    supporterTier: String,
    onOpenSupportScreen: () -> Unit,
    onRateApp: () -> Unit = {},
    onShareApp: () -> Unit = {},
    onReplayOnboarding: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("support_development_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSupporter) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSupporter) Amber400.copy(alpha = 0.2f) else Color(0xFFEF4444).copy(alpha = 0.15f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isSupporter) Icons.Default.Star else Icons.Default.Favorite,
                        contentDescription = null,
                        tint = if (isSupporter) Amber400 else Color(0xFFEF4444),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (isSupporter) stringResource(R.string.active_supporter_badge, supporterTier) else stringResource(R.string.support_coinbridge_header),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.privacy_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(if (isSupporter) R.string.support_card_supporter_desc else R.string.support_card_prompt_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onOpenSupportScreen,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSupporter) MaterialTheme.colorScheme.primary else Emerald500
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_support_dialog_btn")
            ) {
                Icon(
                    imageVector = if (isSupporter) Icons.Default.Star else Icons.Default.Favorite,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(if (isSupporter) R.string.support_card_cta_supporter else R.string.support_card_cta_tip),
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Community & Feedback Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRateApp,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("rate_app_settings_btn")
                ) {
                    Icon(Icons.Default.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.rate_app_btn), style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = onShareApp,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_app_settings_btn")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.share_app_btn), style = MaterialTheme.typography.labelMedium)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(
                onClick = onReplayOnboarding,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("replay_onboarding_btn")
            ) {
                Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.replay_onboarding_btn), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun SectionHeader(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun EmptyCard(text: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp)),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SyncStatusCard(
    isOffline: Boolean,
    lastSyncFormatted: String,
    onSync: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("offline_status_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isOffline) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isOffline) Icons.Default.WifiOff else Icons.Default.CloudDone,
                        contentDescription = stringResource(if (isOffline) R.string.status_offline else R.string.status_online),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(if (isOffline) R.string.status_offline_cached else R.string.status_live_rates),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.last_synced, lastSyncFormatted),
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = onSync,
                modifier = Modifier.testTag("force_sync_btn")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.action_sync), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.action_sync))
            }
        }
    }
}

@Composable
private fun BiometricHistoryGateCard(
    recordCount: Int,
    canAuthenticate: Boolean,
    onUnlock: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("biometric_history_gate_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Fingerprint,
                    contentDescription = stringResource(R.string.biometric_history_locked_title),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.biometric_history_locked_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.biometric_history_locked_desc, recordCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onUnlock,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("unlock_history_biometric_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.LockOpen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.biometric_unlock_history_btn),
                    fontWeight = FontWeight.Bold
                )
            }

            if (!canAuthenticate) {
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onOpenSettings) {
                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.biometric_enroll_settings_btn), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun BiometricSecurityCard(
    isBiometricEnabled: Boolean,
    isHistoryProtectionEnabled: Boolean,
    isSensitiveConversionAuthEnabled: Boolean,
    biometricStatusDescription: String,
    canAuthenticate: Boolean,
    hasBiometricEnrolled: Boolean,
    onToggleAppLock: (Boolean) -> Unit,
    onToggleHistoryProtection: (Boolean) -> Unit,
    onToggleSensitiveConversion: (Boolean) -> Unit,
    onEnrollBiometrics: () -> Unit,
    onLockNow: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("biometric_security_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // 1. App Lock Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = stringResource(R.string.privacy_biometric_lock),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.privacy_biometric_lock),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.secure_financial_logs),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Switch(
                    checked = isBiometricEnabled,
                    onCheckedChange = onToggleAppLock,
                    modifier = Modifier.testTag("biometric_toggle_switch")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(12.dp))

            // 2. Protect Personal Financial History Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = stringResource(R.string.biometric_protect_history_label),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.biometric_protect_history_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = isHistoryProtectionEnabled,
                    onCheckedChange = onToggleHistoryProtection,
                    modifier = Modifier.testTag("biometric_history_toggle_switch")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3. Protect Sensitive Conversions Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = stringResource(R.string.biometric_protect_sensitive_label),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.biometric_protect_sensitive_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = isSensitiveConversionAuthEnabled,
                    onCheckedChange = onToggleSensitiveConversion,
                    modifier = Modifier.testTag("biometric_sensitive_toggle_switch")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Hardware Status Pill
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (canAuthenticate) Icons.Default.CheckCircle else Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (canAuthenticate) Emerald500 else MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = biometricStatusDescription,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!hasBiometricEnrolled) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onEnrollBiometrics,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("enroll_biometrics_settings_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.biometric_enroll_settings_btn))
                }
            }

            if (isBiometricEnabled) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onLockNow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lock_app_now_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.lock_app_now))
                }
            }
        }
    }
}

@Composable
private fun FavoritePairItem(
    favorite: FavoritePairEntity,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    val fromCurr = Currency.find(favorite.fromCode)
    val toCurr = Currency.find(favorite.toCode)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onSelect() }
            .testTag("fav_item_${favorite.fromCode}_${favorite.toCode}"),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${fromCurr.flagOrIcon} ${fromCurr.code}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(" ➔ ", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text("${toCurr.flagOrIcon} ${toCurr.code}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Star, contentDescription = stringResource(R.string.action_unstar), tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun HistoryRowItem(
    history: ConversionHistoryEntity,
    sdf: SimpleDateFormat
) {
    val fromCurr = Currency.find(history.fromCode)
    val toCurr = Currency.find(history.toCode)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp)),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "${history.fromAmount.toCleanString()} ${fromCurr.code} ➔ ${history.toAmount.toCleanString()} ${toCurr.code}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = sdf.format(Date(history.timestamp)),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "${fromCurr.flagOrIcon} ➔ ${toCurr.flagOrIcon}",
                fontSize = 20.sp
            )
        }
    }
}

@Composable
private fun FavoriteUnitItem(
    favorite: FavoriteUnitPairEntity,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    val fromU = PhysicalUnit.find(favorite.fromUnitId)
    val toU = PhysicalUnit.find(favorite.toUnitId)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onSelect() }
            .testTag("fav_unit_${favorite.fromUnitId}_${favorite.toUnitId}"),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${fromU.icon} ${fromU.name} (${fromU.symbol})", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(" ➔ ", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text("${toU.icon} ${toU.name} (${toU.symbol})", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }

            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Star, contentDescription = stringResource(R.string.action_unstar), tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun UnitHistoryRowItem(
    history: UnitConversionHistoryEntity,
    sdf: SimpleDateFormat
) {
    val fromU = PhysicalUnit.find(history.fromUnitId)
    val toU = PhysicalUnit.find(history.toUnitId)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp)),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "${PhysicalUnit.formatUnitValue(history.fromValue)} ${fromU.symbol} ➔ ${PhysicalUnit.formatUnitValue(history.toValue)} ${toU.symbol}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${history.category} • ${sdf.format(Date(history.timestamp))}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "${fromU.icon} ➔ ${toU.icon}",
                fontSize = 20.sp
            )
        }
    }
}

