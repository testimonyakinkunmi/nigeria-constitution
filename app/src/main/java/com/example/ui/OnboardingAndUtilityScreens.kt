package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.constitutionng.core.ads.RewardPerk
import com.aistudio.constitutionng.core.designsystem.components.CivicSurfaceCard
import com.aistudio.constitutionng.core.designsystem.components.StatusPill
import com.aistudio.constitutionng.core.model.ReaderThemeMode
import com.example.BuildConfig
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun FirstLaunchDisclaimerDialog(
  onAccept: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = {},
    icon = {
      Icon(
        imageVector = Icons.Outlined.VerifiedUser,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
    },
    title = {
      Text(
        text = "Welcome to Constitution NG",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "• Independent civic utility: This app is not affiliated with or endorsed by the Federal Government of Nigeria.",
          style = MaterialTheme.typography.bodyMedium,
        )
        Text(
          text = "• Not legal advice: Plain-English 'Know Your Rights' cards explain constitutional provisions for civic awareness and study. Consult a qualified lawyer for legal representation.",
          style = MaterialTheme.typography.bodyMedium,
        )
        Text(
          text = "• Content cutoff: Text is verified through the 5th Alteration (2023). Sections impacted by the 6th Alteration (assented Dec 2026) show an inline gazette-pending banner.",
          style = MaterialTheme.typography.bodyMedium,
        )
        Text(
          text = "• Offline-first & free: All 335 sections and search work without mobile data. Optional online ads fund free access; personalized ads can be toggled off in Settings.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    confirmButton = {
      Button(
        onClick = onAccept,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("disclaimer_accept_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Text("I Understand · Start Reading")
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  onBack: () -> Unit,
  onOpenAbout: () -> Unit,
  modifier: Modifier = Modifier,
  viewModel: AppShellViewModel = hiltViewModel(),
) {
  val prefs by viewModel.preferences.collectAsStateWithLifecycle()
  val isConnected by viewModel.isConnected.collectAsStateWithLifecycle()
  val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val context = LocalContext.current
  val activity = context as? Activity

  var notificationDeniedBanner by remember { mutableStateOf(false) }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        notificationDeniedBanner = false
        viewModel.setWeeklyRightsReminder(true)
      } else {
        notificationDeniedBanner = true
        viewModel.setWeeklyRightsReminder(false)
      }
    }

  LaunchedEffect(Unit) {
    viewModel.refreshNetworkStatus()
  }

  LaunchedEffect(statusMessage) {
    val msg = statusMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearStatusMessage()
    }
  }

  val now = System.currentTimeMillis()
  val adFreeRemainingHrs =
    if (prefs.adFreeUntilEpochMs > now) max(1L, (prefs.adFreeUntilEpochMs - now) / 3_600_000L) else 0L
  val goldUnlocked = prefs.goldThemeUnlockedUntilEpochMs > now

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        title = { Text("Settings", style = MaterialTheme.typography.titleLarge) },
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier
          .widthIn(max = 720.dp)
          .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // 1. Reader Appearance (never gated behind ads except optional Gold cosmetic)
        item {
          CivicSurfaceCard {
            Text("Reader Appearance", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              "Light, Dark, and font sizing are always free and offline.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf(
                ReaderThemeMode.SYSTEM to "System",
                ReaderThemeMode.LIGHT to "Light",
                ReaderThemeMode.DARK to "Dark",
                ReaderThemeMode.GOLD to if (goldUnlocked) "Gold (Active)" else "Gold (24h Reward)",
              ).forEach { (mode, label) ->
                FilterChip(
                  selected = prefs.readerThemeMode == mode,
                  onClick = {
                    if (mode == ReaderThemeMode.GOLD && !goldUnlocked) {
                      if (activity != null) {
                        viewModel.triggerRewardedPerk(activity, RewardPerk.GOLD_THEME_24H)
                      }
                    } else {
                      viewModel.setThemeMode(mode)
                    }
                  },
                  modifier = Modifier.height(48.dp),
                  label = { Text(label) },
                )
              }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Text Size", style = MaterialTheme.typography.labelLarge)
              Text(
                "${(prefs.fontScale * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Slider(
              value = prefs.fontScale,
              onValueChange = viewModel::setFontScale,
              valueRange = 0.85f..1.50f,
              steps = 12,
              modifier = Modifier.testTag("settings_font_slider"),
            )
          }
        }

        // 2. Rewarded Ad-Free & Theme Perks
        item {
          CivicSurfaceCard {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Optional Rewards", style = MaterialTheme.typography.titleMedium)
              StatusPill(
                text = if (adFreeRemainingHrs > 0) "Ad-Free (${adFreeRemainingHrs}h left)" else "Free Tier",
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              "Watch one short optional video ad while online to pause all ads for 24 hours or unlock the parchment Gold theme.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
              onClick = {
                if (activity != null) {
                  viewModel.triggerRewardedPerk(activity, RewardPerk.AD_FREE_24H)
                }
              },
              enabled = isConnected,
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("settings_reward_ad_free_button"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Outlined.Block, contentDescription = null)
              Spacer(modifier = Modifier.padding(horizontal = 4.dp))
              Text(
                if (isConnected) "Go Ad-Free for 24h (Short Ad)"
                else "Connect to Internet for 24h Ad-Free",
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
              onClick = {
                if (activity != null) {
                  viewModel.triggerRewardedPerk(activity, RewardPerk.GOLD_THEME_24H)
                }
              },
              enabled = isConnected,
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("settings_reward_gold_button"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
              Spacer(modifier = Modifier.padding(horizontal = 4.dp))
              Text(
                if (isConnected) "Unlock Gold Reader Theme (24h)"
                else "Connect to Internet for Gold Theme",
              )
            }
          }
        }

        // 3. Local Study Notification Settings (100% on-device WorkManager)
        item {
          CivicSurfaceCard {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                Icons.Outlined.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Column(modifier = Modifier.weight(1f)) {
                Text("Weekly 'Know Your Right' Reminder", style = MaterialTheme.typography.titleSmall)
                Text(
                  "Local on-device notification once a week. No network, no server push, and no background content polling.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = prefs.weeklyRightsReminderEnabled,
                onCheckedChange = { wantEnable ->
                  if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted =
                      ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS,
                      ) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                      notificationDeniedBanner = false
                      viewModel.setWeeklyRightsReminder(true)
                    } else {
                      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                  } else {
                    notificationDeniedBanner = false
                    viewModel.setWeeklyRightsReminder(wantEnable)
                  }
                },
                modifier = Modifier.testTag("settings_weekly_reminder_switch"),
              )
            }
            if (notificationDeniedBanner) {
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "Notification permission was denied. Enable notifications in Android Settings if you want weekly offline study reminders.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
              )
            }
          }
        }

        // 4. Privacy & Mobile Data Controls
        item {
          CivicSurfaceCard {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                Icons.Outlined.PrivacyTip,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Text("Privacy & Data Saver", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Personalized Ads", style = MaterialTheme.typography.titleSmall)
                Text(
                  "When off, ad requests include non-personalized flag (npa=1).",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = prefs.personalizedAdsEnabled,
                onCheckedChange = viewModel::setPersonalizedAdsEnabled,
                modifier = Modifier.testTag("settings_personalized_ads_switch"),
              )
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Preload Ads on Mobile Data", style = MaterialTheme.typography.titleSmall)
                Text(
                  "Default off to protect your MBs. Automatic ads load on Wi-Fi unless enabled.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = prefs.preloadAdsOnMetered,
                onCheckedChange = viewModel::setPreloadAdsOnMetered,
                modifier = Modifier.testTag("settings_preload_metered_switch"),
              )
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
              onClick = onOpenAbout,
              modifier = Modifier.fillMaxWidth().height(48.dp),
              shape = RoundedCornerShape(12.dp),
            ) {
              Text("About, Sources & Legal Cutoff")
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
  onBack: () -> Unit,
  onOpenTimeline: () -> Unit,
  modifier: Modifier = Modifier,
  viewModel: AppShellViewModel = hiltViewModel(),
) {
  val isConnected by viewModel.isConnected.collectAsStateWithLifecycle()
  val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val context = LocalContext.current
  val activity = context as? Activity

  LaunchedEffect(Unit) {
    viewModel.refreshNetworkStatus()
  }

  LaunchedEffect(statusMessage) {
    val msg = statusMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearStatusMessage()
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("about_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        title = { Text("About Constitution NG", style = MaterialTheme.typography.titleLarge) },
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier
          .widthIn(max = 720.dp)
          .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item {
          CivicSurfaceCard {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Constitution NG", style = MaterialTheme.typography.headlineSmall)
              StatusPill(text = "v${BuildConfig.VERSION_NAME}")
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              "Offline-first civic utility for the Constitution of the Federal Republic of Nigeria 1999 (as altered). Built for law students, legal practitioners, journalists, and everyday citizens.",
              style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
              onClick = {
                val shareText =
                  "Read the complete 1999 Nigerian Constitution (as altered) 100% offline with Know Your Rights guides, FTS search, highlights, and WhatsApp citation cards — Constitution NG."
                val intent =
                  Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Constitution NG — Offline 1999 CFRN")
                    putExtra(Intent.EXTRA_TEXT, shareText)
                  }
                context.startActivity(Intent.createChooser(intent, "Share Constitution NG"))
              },
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("about_share_app_button"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Outlined.Share, contentDescription = null)
              Spacer(modifier = Modifier.padding(horizontal = 4.dp))
              Text("Share / Refer Constitution NG")
            }
          }
        }

        item {
          CivicSurfaceCard {
            Text(
              "Sources & Exact Legal Cutoff",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              "• Packaged Text: Complete CFRN 1999 (Chapters I–VIII, 328 non-schedule sections, 7 Schedules) verified verbatim through the 1st, 2nd, 3rd (2010), 4th (2017), and 5th (17 March 2023) Alteration Acts from Official Gazettes and the PLAC NG Compendium (placng.org).",
              style = MaterialTheme.typography.bodySmall,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              "• 6th Alteration Notice (Dec 2026): The State Police Alteration Act was assented on 8 December 2026, but its finalized Official Gazette PDF is pending publication. Rather than substitute unverified wording, affected sections display a clear warning banner.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
              onClick = onOpenTimeline,
              modifier = Modifier.fillMaxWidth().height(48.dp),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Outlined.History, contentDescription = null)
              Spacer(modifier = Modifier.padding(horizontal = 4.dp))
              Text("Open Amendment Timeline")
            }
          }
        }

        item {
          CivicSurfaceCard {
            Text("Support Independent Civic Access", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              "No sign-in, no tracking telemetry, and no paid paywalls on core reading or notes export. If you are online and want to help sustain ongoing updates, you can optionally watch one short ad.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
              onClick = {
                if (activity != null) {
                  viewModel.triggerRewardedPerk(activity, RewardPerk.SUPPORT_PROJECT)
                }
              },
              enabled = isConnected,
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("about_support_ad_button"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Outlined.FavoriteBorder, contentDescription = null)
              Spacer(modifier = Modifier.padding(horizontal = 4.dp))
              Text(
                if (isConnected) "Support the Project (Watch Short Ad)"
                else "Connect to Internet to Support via Ad",
              )
            }
          }
        }

        item {
          CivicSurfaceCard {
            Text("Disclaimers & Design Attribution", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              "• Constitution NG is an independent civic software project and does not represent any Nigerian government agency.\n" +
                "• Content updates ship strictly as signed app updates (Google Play & universal APK).\n" +
                "• Visual hierarchy borrows layered card concepts from Neser U's Task Management To-Do List App (Figma Community, CC BY 4.0).",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}
