package com.example.ui

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.common.engagement.PromptType
import com.common.engagement.ui.ShareAppDialog
import com.common.engagement.ui.TwoStepRatingDialog
import com.common.shake.UniversalShakeDetector
import com.example.ui.donation.DonationBottomSheet
import com.example.ui.donation.DonationManager
import com.example.ui.donation.MilestoneBottomSheet
import com.example.ui.donation.MilestoneTracker
import com.example.ui.screens.BillSplitterScreen
import com.example.ui.screens.BiometricLockScreen
import com.example.ui.screens.ConverterScreen
import com.example.ui.screens.FavoritesHistoryScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.SupportDevelopmentScreen
import com.example.ui.screens.TrendsScreen
import com.example.ui.screens.UnitConverterScreen
import androidx.fragment.app.FragmentActivity
import com.example.ui.security.BiometricAuthManager
import com.example.ui.theme.dpadFocusable
import com.example.ui.viewmodel.CoinBridgeViewModel

import androidx.compose.ui.res.stringResource
import com.example.R

enum class CoinBridgeTab(
    val titleRes: Int,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
) {
    CONVERTER(R.string.tab_currency, Icons.Filled.CurrencyExchange, Icons.Outlined.CurrencyExchange),
    UNIT(R.string.tab_unit, Icons.Filled.Straighten, Icons.Outlined.Straighten),
    BILL_SPLITTER(R.string.tab_bill_splitter, Icons.Filled.Restaurant, Icons.Outlined.Restaurant),
    TRENDS(R.string.tab_rate_trends, Icons.AutoMirrored.Filled.ShowChart, Icons.AutoMirrored.Outlined.ShowChart),
    SAVED(R.string.tab_saved, Icons.Filled.Star, Icons.Outlined.Star)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoinBridgeApp(
    viewModel: CoinBridgeViewModel,
    isDarkTheme: Boolean = false
) {
    var showSplash by remember { mutableStateOf(true) }
    var currentTab by remember { mutableStateOf(CoinBridgeTab.CONVERTER) }
    var showDonationSheet by remember { mutableStateOf(false) }
    var showSupportScreen by remember { mutableStateOf(false) }

    val isOffline by viewModel.isOffline.collectAsState()
    val isAppLocked by viewModel.isAppLocked.collectAsState()
    val isBiometricLockEnabled by viewModel.isBiometricLockEnabled.collectAsState()
    val biometricStatus by viewModel.biometricStatus.collectAsState()
    val hasCompletedOnboarding by viewModel.hasCompletedOnboarding.collectAsState()
    val isShakeEnabled by viewModel.isShakeEnabled.collectAsState()
    val shakeThreshold by viewModel.shakeThresholdGForce.collectAsState()
    val activeEngagementPrompt by viewModel.activeEngagementPrompt.collectAsState()
    val baseCurrency by viewModel.baseCurrency.collectAsState()
    val targetCurrencies by viewModel.targetCurrencies.collectAsState()
    val favoritePairs by viewModel.favoritePairs.collectAsState()
    val isSupporter by DonationManager.isSupporter.collectAsState()
    val activeMilestone by MilestoneTracker.activeMilestone.collectAsState()

    val primaryTargetCode = targetCurrencies.firstOrNull()?.code ?: "EUR"
    val isCurrentPairFavorite = favoritePairs.any {
        it.fromCode == baseCurrency.code && it.toCode == primaryTargetCode
    }

    androidx.compose.runtime.LaunchedEffect(
        currentTab, showSplash, hasCompletedOnboarding, showSupportScreen, showDonationSheet, activeMilestone, activeEngagementPrompt
    ) {
        viewModel.activeTab = currentTab.name
        viewModel.isOverlayActive = showSplash || !hasCompletedOnboarding || showSupportScreen || showDonationSheet ||
            activeMilestone != null || activeEngagementPrompt != PromptType.NONE
    }

    val context = LocalContext.current

    DisposableEffect(isShakeEnabled, shakeThreshold, isAppLocked) {
        if (!isShakeEnabled || isAppLocked) {
            return@DisposableEffect onDispose {}
        }

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val detector = UniversalShakeDetector {
            viewModel.onDeviceShaken()
            Toast.makeText(context, context.getString(R.string.shake_detected_toast), Toast.LENGTH_SHORT).show()
        }.apply {
            this.isEnabled = isShakeEnabled
            this.thresholdGForce = shakeThreshold
        }

        if (accelerometer != null) {
            sensorManager.registerListener(detector, accelerometer, SensorManager.SENSOR_DELAY_UI)
        }

        onDispose {
            sensorManager?.unregisterListener(detector)
        }
    }

    if (showSplash) {
        SplashScreen(onSplashFinished = { showSplash = false })
        return
    }

    if (!hasCompletedOnboarding) {
        OnboardingScreen(onFinish = { viewModel.completeOnboarding() })
        return
    }

    if (isAppLocked) {
        BiometricLockScreen(
            onUnlocked = { viewModel.unlockApp() },
            biometricStatus = biometricStatus
        )
        return
    }

    if (showSupportScreen) {
        SupportDevelopmentScreen(onBack = { showSupportScreen = false })
        return
    }

    if (currentTab != CoinBridgeTab.CONVERTER) {
        BackHandler {
            currentTab = CoinBridgeTab.CONVERTER
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.app_name),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(10.dp))

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isOffline) Color(0xFFF59E0B) else Color(0xFF10B981))
                                .padding(horizontal = 8.dp, vertical = 2.5.dp)
                        ) {
                            Text(
                                text = if (isOffline) stringResource(R.string.status_offline).uppercase() else stringResource(R.string.status_online).uppercase(),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                },
                actions = {
                    // Global Light / Dark Theme Toggle
                    IconButton(
                        onClick = { viewModel.toggleTheme(isDarkTheme) },
                        modifier = Modifier
                            .testTag("theme_toggle_topbar")
                            .dpadFocusable(shape = CircleShape)
                    ) {
                        AnimatedContent(
                            targetState = isDarkTheme,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "ThemeToggleIcon"
                        ) { dark ->
                            Icon(
                                imageVector = if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = stringResource(
                                    if (dark) R.string.toggle_light_mode else R.string.toggle_dark_mode
                                ),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Biometric Security Quick Lock / Enable Button
                    IconButton(
                        onClick = {
                            if (isBiometricLockEnabled) {
                                viewModel.lockApp()
                            } else {
                                val activity = context as? FragmentActivity
                                if (activity != null && BiometricAuthManager.checkBiometricStatus(context).canAuthenticate) {
                                    BiometricAuthManager.promptBiometric(
                                        activity = activity,
                                        title = context.getString(R.string.biometric_enable_quick_action),
                                        subtitle = context.getString(R.string.app_locked_subtitle),
                                        onSuccess = {
                                            viewModel.setBiometricLockEnabled(true)
                                            Toast.makeText(context, context.getString(R.string.biometric_enabled_toast), Toast.LENGTH_SHORT).show()
                                        },
                                        onError = { err ->
                                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                } else {
                                    currentTab = CoinBridgeTab.SAVED
                                    Toast.makeText(context, context.getString(R.string.biometric_configure_toast), Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier
                            .testTag("lock_app_topbar")
                            .dpadFocusable(shape = CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isBiometricLockEnabled) Icons.Default.Lock else Icons.Default.Fingerprint,
                            contentDescription = stringResource(
                                if (isBiometricLockEnabled) R.string.lock_app_now else R.string.biometric_enable_quick_action
                            ),
                            tint = if (isBiometricLockEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    // Quick Favorite Star Toggle
                    IconButton(
                        onClick = {
                            viewModel.toggleFavoritePair(baseCurrency.code, primaryTargetCode)
                            val msg = if (isCurrentPairFavorite) {
                                context.getString(R.string.favorite_removed_toast, baseCurrency.code, primaryTargetCode)
                            } else {
                                context.getString(R.string.favorite_saved_toast, baseCurrency.code, primaryTargetCode)
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .testTag("star_favorite_topbar")
                            .dpadFocusable(shape = CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isCurrentPairFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = stringResource(R.string.tab_favorites),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Refresh Button
                    IconButton(
                        onClick = { viewModel.refreshRates(isManual = true) },
                        modifier = Modifier
                            .testTag("refresh_rates_topbar")
                            .dpadFocusable(shape = CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.action_sync),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            NavigationBar(
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("bottom_navigation")
            ) {
                CoinBridgeTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = {
                            Icon(
                                imageVector = if (currentTab == tab) tab.activeIcon else tab.inactiveIcon,
                                contentDescription = stringResource(tab.titleRes)
                            )
                        },
                        label = { Text(stringResource(tab.titleRes)) },
                        modifier = Modifier
                            .testTag("tab_${tab.name.lowercase()}")
                            .dpadFocusable(shape = RoundedCornerShape(16.dp))
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 960.dp)
            ) {
                Crossfade(targetState = currentTab, label = "TabCrossfade") { tab ->
                    when (tab) {
                        CoinBridgeTab.CONVERTER -> ConverterScreen(
                            viewModel = viewModel,
                            onOpenDonationSheet = { showDonationSheet = true }
                        )
                        CoinBridgeTab.UNIT -> UnitConverterScreen(
                            viewModel = viewModel
                        )
                        CoinBridgeTab.BILL_SPLITTER -> BillSplitterScreen(viewModel = viewModel)
                        CoinBridgeTab.TRENDS -> TrendsScreen(viewModel = viewModel)
                        CoinBridgeTab.SAVED -> FavoritesHistoryScreen(
                            viewModel = viewModel,
                            onOpenDonationSheet = { showDonationSheet = true },
                            onOpenSupportScreen = { showSupportScreen = true },
                            onNavigateToConverter = { currentTab = CoinBridgeTab.CONVERTER },
                            onNavigateToUnit = { currentTab = CoinBridgeTab.UNIT },
                            onReplayOnboarding = { viewModel.replayOnboarding() }
                        )
                    }
                }
            }
        }
    }

    if (showDonationSheet) {
        DonationBottomSheet(
            onDismiss = { showDonationSheet = false }
        )
    }

    activeMilestone?.let { milestone ->
        MilestoneBottomSheet(
            milestone = milestone,
            onOpenDonationSheet = { showDonationSheet = true },
            onDismiss = { /* Handled inside MilestoneBottomSheet */ }
        )
    }

    // Engagement Traffic Controller Dialogs
    when (activeEngagementPrompt) {
        PromptType.RATE_APP -> {
            val appName = stringResource(R.string.app_name)
            TwoStepRatingDialog(
                appName = appName,
                onLaunchStoreReview = {
                    viewModel.markRatingCompleted()
                    val uri = Uri.parse("market://details?id=${context.packageName}")
                    val rateIntent = Intent(Intent.ACTION_VIEW, uri)
                    try {
                        context.startActivity(rateIntent)
                    } catch (e: Exception) {
                        try {
                            val webUri = Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")
                            context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
                        } catch (webEx: Exception) {
                            Toast.makeText(context, context.getString(R.string.rating_thanks_toast, appName), Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onRedirectInternalFeedback = {
                    viewModel.markRatingCompleted()
                    Toast.makeText(context, context.getString(R.string.rating_feedback_toast), Toast.LENGTH_SHORT).show()
                },
                onDismiss = { viewModel.dismissEngagementPrompt() }
            )
        }
        PromptType.SHARE_APP -> {
            val appName = stringResource(R.string.app_name)
            ShareAppDialog(
                appName = appName,
                onShare = {
                    viewModel.markShareCompleted()
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_intent_subject))
                        putExtra(Intent.EXTRA_TEXT, context.getString(R.string.share_intent_text))
                    }
                    context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.share_chooser_title)))
                },
                onDismiss = { viewModel.dismissEngagementPrompt() }
            )
        }
        else -> Unit
    }
}
