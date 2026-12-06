package com.example.ui.overlays

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.InstalledApp
import com.example.ui.components.AppIconImage
import com.example.ui.components.rememberConsoleFocusInteraction
import com.example.ui.theme.ConsoleElectricBlue
import com.example.ui.theme.ConsoleIceCyan
import com.example.ui.theme.ConsoleObsidian
import com.example.ui.theme.ConsoleSurfaceElevated
import com.example.ui.theme.ConsoleTextPrimary
import com.example.ui.theme.ConsoleTextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ConsoleWelcomeSetupOverlay(
    sampleApps: List<InstalledApp>,
    isDefaultLauncher: Boolean,
    isCompactHeight: Boolean,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onPlayStepConfirm: () -> Unit,
    onOpenDefaultLauncher: () -> Unit,
    onCompleteSetup: () -> Unit
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var step2FocusIndex by remember { mutableIntStateOf(0) }

    val nextFocusRequester = remember { FocusRequester() }
    val defaultFocusRequester = remember { FocusRequester() }
    val skipFocusRequester = remember { FocusRequester() }

    val titleAlpha = remember { Animatable(0f) }
    val buttonAlpha = remember { Animatable(0f) }

    val showcaseApps = remember(sampleApps) { sampleApps.take(6) }

    LaunchedEffect(step, isDefaultLauncher) {
        if (step == 0) {
            titleAlpha.animateTo(1f, tween(140, easing = FastOutSlowInEasing))
            buttonAlpha.animateTo(1f, tween(140, easing = FastOutSlowInEasing))
            runCatching { nextFocusRequester.requestFocus() }
        } else if (isDefaultLauncher) {
            onCompleteSetup()
        } else {
            delay(80L)
            runCatching { defaultFocusRequester.requestFocus() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (step) {
                    0 -> {
                        if (event.key == Key.ButtonA ||
                            event.key == Key.Enter ||
                            event.key == Key.NumPadEnter ||
                            event.key == Key.DirectionCenter
                        ) {
                            onPlayStepConfirm()
                            step = 1
                            true
                        } else {
                            false
                        }
                    }

                    else -> {
                        when (event.key) {
                            Key.ButtonB -> {
                                step = 0
                                true
                            }
                            Key.DirectionLeft -> {
                                step2FocusIndex = 0
                                runCatching { defaultFocusRequester.requestFocus() }
                                true
                            }
                            Key.DirectionRight -> {
                                step2FocusIndex = 1
                                runCatching { skipFocusRequester.requestFocus() }
                                true
                            }
                            Key.ButtonA, Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> {
                                if (step2FocusIndex == 0) {
                                    if (isDefaultLauncher) {
                                        onCompleteSetup()
                                    } else {
                                        onOpenDefaultLauncher()
                                    }
                                } else {
                                    onCompleteSetup()
                                }
                                true
                            }
                            else -> false
                        }
                    }
                }
            }
            .padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                fadeIn(tween(140, easing = FastOutSlowInEasing)) togetherWith
                    fadeOut(tween(110, easing = FastOutSlowInEasing))
            },
            label = "welcomeSetupSteps"
        ) { currentStep ->
            if (currentStep == 0) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 580.dp)
                        .graphicsLayer {
                            alpha = titleAlpha.value
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isCompactHeight) 52.dp else 64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.16f),
                                        Color(0xBA111216)
                                    )
                                )
                            )
                            .border(1.5.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = null,
                            tint = ConsoleIceCyan,
                            modifier = Modifier.size(if (isCompactHeight) 28.dp else 34.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(if (isCompactHeight) 10.dp else 14.dp))

                    Text(
                        text = stringResource(R.string.setup_step1_title),
                        style = if (isCompactHeight) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = ConsoleTextPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = stringResource(R.string.setup_step1_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ConsoleTextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 440.dp)
                    )

                    if (showcaseApps.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(if (isCompactHeight) 14.dp else 22.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(if (isCompactHeight) 8.dp else 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            showcaseApps.forEachIndexed { index, app ->
                                val itemAlpha = remember(app.packageName) { Animatable(0f) }
                                val itemScale = remember(app.packageName) { Animatable(0.64f) }
                                val itemSlideX = remember(app.packageName) { Animatable(24f) }

                                LaunchedEffect(app.packageName) {
                                    delay(80L + index * 55L)
                                    launch { itemAlpha.animateTo(1f, tween(220, easing = FastOutSlowInEasing)) }
                                    launch { itemScale.animateTo(1f, tween(240, easing = FastOutSlowInEasing)) }
                                    launch { itemSlideX.animateTo(0f, tween(240, easing = FastOutSlowInEasing)) }
                                }

                                val isLead = index == 0
                                val cardSize = if (isLead) {
                                    if (isCompactHeight) 58.dp else 68.dp
                                } else {
                                    if (isCompactHeight) 42.dp else 48.dp
                                }

                                Box(
                                    modifier = Modifier
                                        .graphicsLayer {
                                            alpha = itemAlpha.value
                                            val s = itemScale.value
                                            scaleX = s
                                            scaleY = s
                                            translationX = itemSlideX.value
                                        }
                                        .size(cardSize)
                                        .clip(RoundedCornerShape(if (isLead) 16.dp else 12.dp))
                                        .then(
                                            if (isLead) {
                                                Modifier
                                                    .border(2.dp, Color.White, RoundedCornerShape(16.dp))
                                                    .padding(3.dp)
                                                    .clip(RoundedCornerShape(13.dp))
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .background(
                                            Brush.linearGradient(
                                                colors = if (isLead) {
                                                    listOf(Color.White.copy(alpha = 0.16f), Color(0xB8111216))
                                                } else {
                                                    listOf(Color.White.copy(alpha = 0.08f), Color(0x96090A0D))
                                                }
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AppIconImage(
                                        packageName = app.packageName,
                                        contentDescription = app.label,
                                        getCachedIcon = getCachedIcon,
                                        loadIcon = loadIcon,
                                        iconSize = cardSize * (if (isLead) 0.70f else 0.62f)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(if (isCompactHeight) 18.dp else 26.dp))

                    val (btnFocusSource, btnFocused) = rememberConsoleFocusInteraction()
                    Box(
                        modifier = Modifier
                            .graphicsLayer { alpha = buttonAlpha.value }
                            .minimumInteractiveComponentSize()
                            .widthIn(min = 188.dp)
                            .height(44.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (btnFocused) Color.White else Color.White.copy(alpha = 0.92f))
                            .then(
                                if (btnFocused) Modifier.border(2.dp, ConsoleIceCyan, RoundedCornerShape(50))
                                else Modifier
                            )
                            .focusRequester(nextFocusRequester)
                            .clickable(
                                interactionSource = btnFocusSource,
                                indication = LocalIndication.current
                            ) {
                                onPlayStepConfirm()
                                step = 1
                            }
                            .padding(horizontal = 28.dp)
                            .testTag("setup_next_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.setup_next_button),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = ConsoleObsidian
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.widthIn(max = 540.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isCompactHeight) 54.dp else 66.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.16f),
                                        Color(0xBA111216)
                                    )
                                )
                            )
                            .border(1.5.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = null,
                            tint = ConsoleIceCyan,
                            modifier = Modifier.size(if (isCompactHeight) 28.dp else 34.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(if (isCompactHeight) 12.dp else 18.dp))

                    Text(
                        text = stringResource(R.string.setup_step2_title),
                        style = if (isCompactHeight) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = ConsoleTextPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = stringResource(R.string.setup_step2_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ConsoleTextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 440.dp)
                    )

                    Spacer(modifier = Modifier.height(if (isCompactHeight) 20.dp else 28.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val (defaultFocusSource, defaultFocused) = rememberConsoleFocusInteraction()
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .widthIn(min = 176.dp)
                                .height(44.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (defaultFocused || step2FocusIndex == 0) Color.White
                                    else Color.White.copy(alpha = 0.90f)
                                )
                                .then(
                                    if (defaultFocused) Modifier.border(2.dp, ConsoleIceCyan, RoundedCornerShape(50))
                                    else Modifier
                                )
                                .focusRequester(defaultFocusRequester)
                                .clickable(
                                    interactionSource = defaultFocusSource,
                                    indication = LocalIndication.current
                                ) {
                                    if (isDefaultLauncher) {
                                        onCompleteSetup()
                                    } else {
                                        onOpenDefaultLauncher()
                                    }
                                }
                                .padding(horizontal = 24.dp)
                                .testTag("setup_default_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.setup_set_default_button),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = ConsoleObsidian
                            )
                        }

                        val (skipFocusSource, skipFocused) = rememberConsoleFocusInteraction()
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .widthIn(min = 112.dp)
                                .height(44.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (skipFocused) Color.White.copy(alpha = 0.28f)
                                    else Color.White.copy(alpha = 0.14f)
                                )
                                .border(
                                    width = if (skipFocused) 2.dp else 1.dp,
                                    color = if (skipFocused) Color.White else Color.White.copy(alpha = 0.34f),
                                    shape = RoundedCornerShape(50)
                                )
                                .focusRequester(skipFocusRequester)
                                .clickable(
                                    interactionSource = skipFocusSource,
                                    indication = LocalIndication.current,
                                    onClick = onCompleteSetup
                                )
                                .padding(horizontal = 22.dp)
                                .testTag("setup_skip_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.setup_skip_button),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = ConsoleTextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
