package dev.robin.flip_2_dnd.presentation.onboarding

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.filled.Accessibility
import dev.robin.flip_2_dnd.R
import dev.robin.flip_2_dnd.services.TurnScreenOffService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

fun isNotificationPolicyAccessGranted(context: Context): Boolean {
    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    return notificationManager.isNotificationPolicyAccessGranted
}

fun isBatteryOptimizationDisabled(context: Context): Boolean {
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return powerManager.isIgnoringBatteryOptimizations(context.packageName)
}

fun isNotificationPermissionGranted(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    onComplete: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Hoist state here to ensure button updates
    var dndGranted by remember { mutableStateOf(isNotificationPolicyAccessGranted(context)) }
    var batteryGranted by remember { mutableStateOf(isBatteryOptimizationDisabled(context)) }
    var accessibilityGranted by remember { mutableStateOf(TurnScreenOffService.isAccessibilityPermissionGranted(context)) }
    var notificationGranted by remember { mutableStateOf(isNotificationPermissionGranted(context)) }

    // Poll for updates (e.g. when user comes back from settings)
    LaunchedEffect(Unit) {
        while (true) {
            dndGranted = isNotificationPolicyAccessGranted(context)
            batteryGranted = isBatteryOptimizationDisabled(context)
            accessibilityGranted = TurnScreenOffService.isAccessibilityPermissionGranted(context)
            notificationGranted = isNotificationPermissionGranted(context)
            delay(500)
        }
    }

    val dndPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        // State updates via polling
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        // State updates via polling
    }

    val accessibilityPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        // State updates via polling
    }

    // Background color surface for the whole screen
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding() 
        ) {
            // Top section: Empty for now (Skip button removed)
            Spacer(modifier = Modifier.height(32.dp))

            // Middle section: Pager
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = false,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                when (page) {
                    0 -> OnboardingContentPage(
                        title = stringResource(id = R.string.onboarding_welcome_title),
                        description = stringResource(id = R.string.onboarding_welcome_desc),
                        iconRes = R.drawable.ic_launcher,
                        iconTint = Color.Unspecified
                    )
                    1 -> OnboardingContentPage(
                        title = stringResource(id = R.string.onboarding_simple_title),
                        description = stringResource(id = R.string.onboarding_simple_desc),
                        iconRes = R.drawable.ic_dnd_on,
                        iconTint = MaterialTheme.colorScheme.secondary
                    )
                    2 -> UnifiedPermissionsPage(
                        dndPermissionLauncher = dndPermissionLauncher,
                        notificationPermissionLauncher = notificationPermissionLauncher,
                        accessibilityPermissionLauncher = accessibilityPermissionLauncher,
                        dndGranted = dndGranted,
                        batteryGranted = batteryGranted,
                        accessibilityGranted = accessibilityGranted,
                        notificationGranted = notificationGranted
                    )
                    3 -> OnboardingContentPage(
                        title = stringResource(id = R.string.onboarding_all_set_title),
                        description = stringResource(id = R.string.onboarding_all_set_desc),
                        iconVector = Icons.Default.Check,
                        iconTint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Bottom section: Indicators and Navigation
            BottomNavigationSection(
                pagerState = pagerState,
                onNext = {
                    scope.launch {
                        if (pagerState.currentPage < 3) {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        } else {
                            onComplete()
                        }
                    }
                },
                onComplete = onComplete,
                dndGranted = dndGranted,
                batteryGranted = batteryGranted
            )
        }
    }
}

@Composable
fun BottomNavigationSection(
    pagerState: PagerState,
    onNext: () -> Unit,
    onComplete: () -> Unit,
    dndGranted: Boolean,
    batteryGranted: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Page Indicators
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(4) { index ->
                val isSelected = pagerState.currentPage == index
                val width = if (isSelected) 32.dp else 12.dp
                val color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh

                Box(
                    modifier = Modifier
                        .height(12.dp)
                        .width(width)
                        .clip(CircleShape)
                        .background(color)
                        .animateContentSize(animationSpec = spring<IntSize>(stiffness = Spring.StiffnessLow))
                )
            }
        }

        // Action Button
        val isLastPage = pagerState.currentPage == 3
        val canProceed = when(pagerState.currentPage) {
            2 -> dndGranted && batteryGranted
            else -> true
        }

        Button(
            onClick = {
                if (isLastPage) onComplete() else onNext()
            },
            enabled = if (isLastPage) true else canProceed,
            shape = RoundedCornerShape(28.dp),
            contentPadding = PaddingValues(horizontal = 32.dp, vertical = 16.dp),
            modifier = Modifier.height(56.dp)
        ) {
            Text(
                text = if (isLastPage) stringResource(id = R.string.onboarding_get_started) else stringResource(id = R.string.onboarding_next),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (!isLastPage) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null
                )
            }
        }
    }
}

@Composable
fun OnboardingContentPage(
    title: String,
    description: String,
    iconRes: Int? = null,
    iconVector: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterVertically)
    ) {
        Card(
            modifier = Modifier
                .size(240.dp)
                .padding(16.dp),
            shape = RoundedCornerShape(64.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (iconRes != null) {
                    Image(
                        painter = painterResource(id = iconRes),
                        contentDescription = null,
                        modifier = Modifier.size(120.dp),
                        colorFilter = if (iconTint != Color.Unspecified) ColorFilter.tint(iconTint) else null
                    )
                } else if (iconVector != null) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = null,
                        modifier = Modifier.size(120.dp),
                        tint = iconTint
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

@Composable
fun UnifiedPermissionsPage(
    dndPermissionLauncher: ActivityResultLauncher<Intent>,
    notificationPermissionLauncher: ActivityResultLauncher<String>,
    accessibilityPermissionLauncher: ActivityResultLauncher<Intent>,
    dndGranted: Boolean,
    batteryGranted: Boolean,
    accessibilityGranted: Boolean,
    notificationGranted: Boolean,
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 8.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.Top)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(id = R.string.onboarding_setup_permissions_title),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            
            Text(
                 text = stringResource(id = R.string.onboarding_setup_permissions_desc),
                 style = MaterialTheme.typography.bodyLarge,
                 textAlign = TextAlign.Center,
                 color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Permission List
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            PermissionItem(
                title = stringResource(id = R.string.permission_dnd_title),
                description = stringResource(id = R.string.permission_dnd_desc),
                icon = Icons.Default.Settings,
                isGranted = dndGranted,
                isRequired = true,
                onClick = {
                    if (!dndGranted) {
                        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                        dndPermissionLauncher.launch(intent)
                    }
                }
            )

            PermissionItem(
                title = stringResource(id = R.string.permission_battery_title),
                description = stringResource(id = R.string.permission_battery_desc),
                icon = Icons.Default.BatteryAlert,
                isGranted = batteryGranted,
                isRequired = true,
                onClick = {
                    if (!batteryGranted) {
                        val intent = Intent().apply {
                            action = Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
                            data = Uri.parse("package:${context.packageName}")
                        }
                        context.startActivity(intent)
                    }
                }
            )

            if (TurnScreenOffService.isTurnScreenOffSupported()) {
                PermissionItem(
                    title = stringResource(id = R.string.accessibility_service_title),
                    description = stringResource(id = R.string.accessibility_service_description),
                    icon = Icons.Default.Accessibility,
                    isGranted = accessibilityGranted,
                    isRequired = false,
                    onClick = {
                        if (!accessibilityGranted) {
                            val intent =
                                TurnScreenOffService.getRequestAccessibilityPermissionIntent()
                            context.startActivity(intent)
                        }
                    }
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                PermissionItem(
                    title = stringResource(id = R.string.permission_notifications_title),
                    description = stringResource(id = R.string.permission_notifications_desc),
                    icon = Icons.Default.Notifications,
                    isGranted = notificationGranted,
                    isRequired = false,
                    onClick = {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                )
            }
        }
    }
}

@Composable
fun PermissionItem(
    title: String,
    description: String,
    icon: ImageVector,
    isGranted: Boolean,
    isRequired: Boolean,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isGranted)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            else
                MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = !isGranted, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (isRequired && !isGranted) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "*",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            if (isGranted) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = stringResource(id = R.string.permission_granted),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                    contentDescription = stringResource(id = R.string.permission_grant),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}