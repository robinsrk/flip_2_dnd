package dev.robin.flip_2_dnd.presentation.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.robin.flip_2_dnd.R
import dev.robin.flip_2_dnd.presentation.settings.SettingsContent
import dev.robin.flip_2_dnd.presentation.settings.SettingsViewModel
import dev.robin.flip_2_dnd.presentation.settings.UpgradeDialog
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    state: MainState,
    onDonateClick: () -> Unit,
    onToggleService: () -> Unit,
    onHistoryClick: () -> Unit,
) {
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val dynamicPeekHeight = screenHeight / 3

    var showUpgradeDialog by remember { mutableStateOf(false) }

    val sheetState =
        rememberStandardBottomSheetState(
            initialValue = SheetValue.PartiallyExpanded,
        )
    val scaffoldState =
        rememberBottomSheetScaffoldState(
            bottomSheetState = sheetState,
        )
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isCardPressed by interactionSource.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (isCardPressed) 0.95f else 1f,
        label = "toggle_scale",
    )

    var sheetOffsetPx by remember { mutableFloatStateOf(Float.NaN) }

    LaunchedEffect(sheetState) {
        snapshotFlow { sheetState.requireOffset() }
            .collect { offset ->
                sheetOffsetPx = offset
            }
    }

    val density = LocalDensity.current
    val sheetOffset =
        if (sheetOffsetPx.isNaN()) {
            screenHeight - dynamicPeekHeight
        } else {
            with(density) { sheetOffsetPx.toDp() }
        }
    val maxOffset = screenHeight - dynamicPeekHeight
    val animatedProgress = 1f - (sheetOffset / maxOffset).coerceIn(0f, 1f)

    val availableHeight = screenHeight - dynamicPeekHeight - 180.dp
    val maxCardSize = minOf(availableHeight * 0.8f, 280.dp)
    val minCardSize = 20.dp

    val cardSize = lerp(maxCardSize, minCardSize, animatedProgress)
    val iconFraction = lerp(0.55f, 0.35f, animatedProgress)
    val cardColor by animateColorAsState(
        targetValue =
            if (state.isServiceRunning) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
        label = "toggle_color",
    )
    val statusColor by animateColorAsState(
        targetValue =
            if (state.isServiceRunning) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        label = "status_color",
    )

    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        modifier = Modifier,
        sheetPeekHeight = dynamicPeekHeight,
        sheetContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        sheetTonalElevation = 8.dp,
        sheetSwipeEnabled = true,
        sheetDragHandle = {
            BottomSheetDefaults.DragHandle(
                modifier = Modifier.padding(top = 8.dp),
            )
        },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    val context = androidx.compose.ui.platform.LocalContext.current
                    // Show Pro button only if not Pro
                    if (!dev.robin.flip_2_dnd.core.ServiceLocator
                            .getFeatureManager(context)
                            .isPro()
                    ) {
                        IconButton(onClick = { showUpgradeDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = stringResource(id = R.string.upgrade_to_pro),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            scope.launch {
                                if (sheetState.currentValue == SheetValue.Expanded) {
                                    sheetState.partialExpand()
                                } else {
                                    sheetState.expand()
                                }
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(id = R.string.settings),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp),
                        )
                    }

                    IconButton(onClick = onHistoryClick) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_history),
                            contentDescription = stringResource(id = R.string.history),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
            )
        },
        sheetContent = {
            val settingsViewModel: SettingsViewModel = hiltViewModel()
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.7f)
                        .padding(bottom = 24.dp),
            ) {
                SettingsContent(
                    viewModel = settingsViewModel,
                    onDonateClick = onDonateClick,
                )
            }
        },
    ) { paddingValues ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Card(
                modifier =
                    Modifier
                        .size(cardSize)
                        .aspectRatio(1f)
                        .graphicsLayer {
                            scaleX = cardScale
                            scaleY = cardScale
                        },
                shape = CircleShape,
                colors = CardDefaults.cardColors(containerColor = cardColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                interactionSource = interactionSource,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleService()
                },
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ScreenRotation,
                        contentDescription =
                            if (state.isServiceRunning) {
                                stringResource(
                                    id = R.string.stop_service,
                                )
                            } else {
                                stringResource(id = R.string.start_service)
                            },
                        modifier = Modifier.fillMaxSize(iconFraction),
                        tint = if (state.isServiceRunning) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(lerp(24.dp, 12.dp, animatedProgress)))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(lerp(8.dp, 4.dp, animatedProgress)),
            ) {
                AnimatedContent(
                    targetState = state.isServiceRunning,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "status_text",
                ) { isRunning ->
                    Text(
                        text =
                            if (isRunning) {
                                stringResource(id = R.string.service_running).uppercase()
                            } else {
                                stringResource(id = R.string.service_not_running).uppercase()
                            },
                        style =
                            when {
                                animatedProgress > 0.7f -> MaterialTheme.typography.titleLarge
                                animatedProgress > 0.4f -> MaterialTheme.typography.headlineSmall
                                else -> MaterialTheme.typography.headlineMedium
                            },
                        fontWeight = FontWeight.ExtraBold,
                        color = statusColor,
                        textAlign = TextAlign.Center,
                    )
                }

                AnimatedVisibility(visible = state.isServiceRunning) {
                    Text(
                        text = stringResource(id = state.dndMode),
                        style =
                            when {
                                animatedProgress > 0.7f -> MaterialTheme.typography.bodyMedium
                                animatedProgress > 0.4f -> MaterialTheme.typography.bodyLarge
                                else -> MaterialTheme.typography.titleMedium
                            },
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }

    if (showUpgradeDialog) {
        UpgradeDialog(onDismiss = { showUpgradeDialog = false })
    }
}
