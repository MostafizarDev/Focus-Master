package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.UiLanguage
import com.example.ui.theme.LocalFocusPalette

private enum class TourVisualType {
    HOME,
    TASKS,
    FOCUS,
    SHIELD,
    ROUTINE,
    AI_COACH
}

private data class TourSlide(
    val type: TourVisualType,
    val badge: String,
    val title: String,
    val description: String,
    val tip: String,
    val icon: ImageVector
)

@Composable
fun AppWalkthroughTourDialog(
    uiLanguage: UiLanguage,
    onDismiss: () -> Unit
) {
    val palette = LocalFocusPalette.current
    val slides = remember(uiLanguage) { buildTourSlides(uiLanguage) }
    var currentIndex by remember { mutableIntStateOf(0) }
    val isLast = currentIndex == slides.lastIndex
    val isFirst = currentIndex == 0

    val skipLabel = when (uiLanguage) {
        UiLanguage.BANGLA -> "স্কিপ"
        UiLanguage.BANGLISH -> "Skip"
        UiLanguage.ENGLISH -> "Skip"
    }
    val backLabel = when (uiLanguage) {
        UiLanguage.BANGLA -> "পেছনে"
        UiLanguage.BANGLISH -> "Back"
        UiLanguage.ENGLISH -> "Back"
    }
    val nextLabel = when (uiLanguage) {
        UiLanguage.BANGLA -> "পরবর্তী"
        UiLanguage.BANGLISH -> "Next"
        UiLanguage.ENGLISH -> "Next"
    }
    val doneLabel = when (uiLanguage) {
        UiLanguage.BANGLA -> "শুরু করুন"
        UiLanguage.BANGLISH -> "Shuru Koro"
        UiLanguage.ENGLISH -> "Get Started"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = palette.card,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.65f)),
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("app_walkthrough_tour_dialog")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = "${currentIndex + 1} / ${slides.size}",
                        accent = palette.tealPrimary
                    )
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("tour_skip_btn")
                    ) {
                        Text(skipLabel, color = palette.textSecondary, fontWeight = FontWeight.SemiBold)
                    }
                }

                AnimatedContent(
                    targetState = currentIndex,
                    transitionSpec = {
                        if (targetState > initialState) {
                            (slideInHorizontally { it / 3 } + fadeIn(tween(260))) togetherWith
                                (slideOutHorizontally { -it / 3 } + fadeOut(tween(180)))
                        } else {
                            (slideInHorizontally { -it / 3 } + fadeIn(tween(260))) togetherWith
                                (slideOutHorizontally { it / 3 } + fadeOut(tween(180)))
                        }
                    },
                    label = "tour_slide_transition"
                ) { idx ->
                    val slide = slides[idx]
                    val accent = when (slide.type) {
                        TourVisualType.HOME -> palette.tealPrimary
                        TourVisualType.TASKS -> palette.blueSecondary
                        TourVisualType.FOCUS -> palette.emeraldSuccess
                        TourVisualType.SHIELD -> palette.crimsonError
                        TourVisualType.ROUTINE -> palette.amberWarning
                        TourVisualType.AI_COACH -> palette.tealPrimary
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AnimatedTourMockPreview(type = slide.type, accent = accent)

                        StatusPill(text = slide.badge, accent = accent, icon = slide.icon)

                        Text(
                            text = slide.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = slide.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center
                        )

                        Surface(
                            color = accent.copy(alpha = 0.11f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(0.75.dp, accent.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = slide.tip,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                // Animated page indicators
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    slides.indices.forEach { idx ->
                        val active = idx == currentIndex
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 22.dp else 7.dp,
                            animationSpec = tween(220),
                            label = "tour_dot_width_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .height(7.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(
                                    if (active) palette.tealPrimary else palette.outline.copy(alpha = 0.6f)
                                )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isFirst) {
                        TextButton(
                            onClick = { currentIndex = (currentIndex - 1).coerceAtLeast(0) },
                            modifier = Modifier.testTag("tour_back_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(backLabel)
                        }
                    } else {
                        Spacer(Modifier.width(8.dp))
                    }

                    Button(
                        onClick = {
                            if (isLast) onDismiss() else currentIndex += 1
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.tealPrimary,
                            contentColor = palette.onPrimaryAccent
                        ),
                        modifier = Modifier.testTag(if (isLast) "tour_done_btn" else "tour_next_btn")
                    ) {
                        Text(if (isLast) doneLabel else nextLabel, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = if (isLast) Icons.Default.Check else Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedTourMockPreview(type: TourVisualType, accent: Color) {
    val palette = LocalFocusPalette.current
    val pulseTransition = rememberInfiniteTransition(label = "tour_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
        label = "tour_pulse_scale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
        label = "tour_pulse_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(142.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        palette.canvas,
                        accent.copy(alpha = if (palette.isDark) 0.14f else 0.10f)
                    )
                )
            )
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        when (type) {
            TourVisualType.HOME -> Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Focus Master", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(palette.amberWarning.copy(alpha = 0.2f))
                                .border(2.5.dp, palette.amberWarning, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(palette.amberWarning)
                                    .border(1.5.dp, palette.canvas, CircleShape)
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    ModeDotChip("Normal", palette.tealPrimary)
                    ModeDotChip("Strict", palette.blueSecondary)
                    ModeDotChip("Hard", palette.amberWarning)
                    ModeDotChip("Lock", palette.crimsonError)
                }
                Surface(
                    color = palette.card,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                            Text("Daily Progress", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            LinearProgressIndicator(
                                progress = { 0.68f },
                                color = palette.tealPrimary,
                                trackColor = palette.outline.copy(alpha = 0.4f),
                                modifier = Modifier
                                    .fillMaxWidth(0.85f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                        }
                        Text("68%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.tealPrimary)
                    }
                }
            }

            TourVisualType.TASKS -> Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniTaskRow("Prepare Client Report", true, palette.emeraldSuccess)
                Box(modifier = Modifier.scale(pulseScale)) {
                    MiniTaskRow("Study Chapter 4 • 45m", false, palette.blueSecondary, highlighted = true)
                }
                MiniTaskRow("Upload Photo Proof", false, palette.amberWarning)
            }

            TourVisualType.FOCUS -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(palette.card)
                        .border(4.dp, palette.emeraldSuccess, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "24:59",
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = palette.emeraldSuccess
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = palette.emeraldSuccess, modifier = Modifier.size(16.dp))
                    Text("Deep Work • Auto-stops when task finishes", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
            }

            TourVisualType.SHIELD -> Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = palette.crimsonError.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.crimsonError.copy(alpha = pulseAlpha)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = palette.crimsonError, modifier = Modifier.size(22.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Distracting Apps Locked", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = palette.crimsonError)
                            Text("Social Limit • Per-App Cap • Ironclad", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModeDotChip("Apps", palette.crimsonError)
                    ModeDotChip("Rules", palette.amberWarning)
                    ModeDotChip("Rewards", palette.emeraldSuccess)
                }
            }

            TourVisualType.ROUTINE -> Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Alarm, contentDescription = null, tint = palette.amberWarning, modifier = Modifier.size(20.dp))
                    Text("06:30 AM — Morning Study", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("All", "M", "T", "W", "T", "F", "S").forEachIndexed { i, day ->
                        val active = i == 1 || i == 3 || i == 5
                        Box(
                            modifier = Modifier
                                .size(if (i == 0) 34.dp else 28.dp)
                                .alpha(if (active) pulseAlpha else 0.7f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) palette.tealPrimary else palette.card)
                                .border(1.dp, if (active) palette.tealPrimary else palette.outline.copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                day,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) palette.onPrimaryAccent else palette.textSecondary
                            )
                        }
                    }
                }
                Text("Tap Every Day again to unmark all days", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            }

            TourVisualType.AI_COACH -> Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = palette.card,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.tealPrimary)
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Coach", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = palette.onPrimaryAccent)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.blueSecondary.copy(alpha = 0.16f))
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Assistant", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = palette.blueSecondary)
                        }
                    }
                }
                Surface(
                    color = palette.card,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.9.dp, palette.tealPrimary.copy(alpha = pulseAlpha)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = palette.tealPrimary, modifier = Modifier.size(16.dp))
                        Text("Voice • Photo • YouTube • Apps • Tasks", style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeDotChip(label: String, color: Color) {
    val palette = LocalFocusPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(palette.card)
            .border(0.75.dp, color.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}

@Composable
private fun MiniTaskRow(title: String, done: Boolean, accent: Color, highlighted: Boolean = false) {
    val palette = LocalFocusPalette.current
    Surface(
        color = palette.card,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(if (highlighted) 1.2.dp else 0.6.dp, if (highlighted) accent else palette.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(if (done) accent else Color.Transparent)
                    .border(1.5.dp, accent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (done) Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
            }
            Text(title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
        }
    }
}

private fun buildTourSlides(lang: UiLanguage): List<TourSlide> = when (lang) {
    UiLanguage.BANGLA -> listOf(
        TourSlide(
            type = TourVisualType.HOME,
            badge = "হোম ট্যাব",
            title = "হোম ও প্রোফাইল মোড রিং",
            description = "হোম স্ক্রিনে আজকের অগ্রগতি, ফোকাস মিনিট ও রুটিন এক নজরে দেখুন। উপরের প্রোফাইল আইকনের গোল রঙ ও ডট দেখে বুঝবেন এখন কোন মোড চালু আছে।",
            tip = "টিল = Normal • নীল = Strict • কমলা = Hard • লাল = Ironclad",
            icon = Icons.Default.Dashboard
        ),
        TourSlide(
            type = TourVisualType.TASKS,
            badge = "টাস্ক ট্যাব",
            title = "কাজ ও প্রমাণসহ সম্পন্ন করুন",
            description = "সময়, প্রায়োরিটি ও সাবটাস্কসহ নতুন কাজ যোগ করুন। চাইলে ছবি বা স্ক্রিনশট প্রুফ চালু রাখলে কাজ শেষ করার আগে আসল প্রমাণ দিতে হবে।",
            tip = "টিপস: টাস্ক শেষ হলে লিংক থাকা ফোকাস সেশনও নিজে থেকেই শেষ হয়।",
            icon = Icons.Default.Checklist
        ),
        TourSlide(
            type = TourVisualType.FOCUS,
            badge = "ফোকাস ট্যাব",
            title = "ডিপ ওয়ার্ক ফোকাস টাইমার",
            description = "কাজের সময়মতো ফোকাস সেশন চালু করুন এবং ব্যাকগ্রাউন্ড অ্যাম্বিয়েন্ট সাউন্ড ব্যবহার করুন। সেশন শেষ হলে রিওয়ার্ড মিনিট জমা হবে।",
            tip = "টিপস: বিরতির সময় ফোকাস টাইমে যোগ হয় না — আসল মনোযোগই গোনা হয়।",
            icon = Icons.Default.Timer
        ),
        TourSlide(
            type = TourVisualType.SHIELD,
            badge = "শিল্ড ট্যাব",
            title = "অ্যাপ ব্লকার ও Ironclad লক",
            description = "বিরক্তিকর অ্যাপ ব্লক করুন, প্রতিদিনের সোশ্যাল লিমিট বসান, এবং Rules ট্যাব থেকে Normal, Strict, Hard বা Ironclad মোড বেছে নিন।",
            tip = "টিপস: Rewards ট্যাবে কাজের বিনিময়ে অর্জিত বিনোদন সময় দেখতে পাবেন।",
            icon = Icons.Default.Shield
        ),
        TourSlide(
            type = TourVisualType.ROUTINE,
            badge = "রুটিন ও অ্যালার্ম",
            title = "দৈনিক ও সাপ্তাহিক রুটিন",
            description = "ঘড়ির সময় দিয়ে প্রতিদিনের রুটিন ব্লক, অ্যালার্ম ও ভয়েস কলআউট সেট করুন। নির্দিষ্ট তারিখ অথবা সাপ্তাহিক দিন বেছে নিতে পারবেন।",
            tip = "টিপস: সব দিন সিলেক্ট থাকা অবস্থায় 'প্রতিদিন'-এ আবার ট্যাপ করলে সব আনমার্ক হবে।",
            icon = Icons.Default.Alarm
        ),
        TourSlide(
            type = TourVisualType.AI_COACH,
            badge = "AI কোচ ট্যাব",
            title = "কোচ ও পার্সোনাল অ্যাসিস্ট্যান্ট",
            description = "Coach মোড আপনাকে কড়া হেডমাস্টারের মতো ফোকাসে রাখে। Assistant মোড অ্যাপ খোলা, YouTube গান, অ্যালার্ম, ম্যাপস ও মেসেজ/ছবি পড়ার কাজ করে।",
            tip = "টিপস: ভয়েস বাটন দিয়ে কথা বলে বা ছবি যুক্ত করে দ্রুত কমান্ড দিন।",
            icon = Icons.Default.Psychology
        )
    )
    UiLanguage.BANGLISH -> listOf(
        TourSlide(
            type = TourVisualType.HOME,
            badge = "Home Tab",
            title = "Home & Profile Mode Ring",
            description = "Home screen-e ajker progress, focus minute ar routine ek nojore dekhun. Uporer profile icon-er round ring ar dot dekhei bujhte parben kon mode chalu ache.",
            tip = "Teal = Normal • Blue = Strict • Amber = Hard • Red = Ironclad",
            icon = Icons.Default.Dashboard
        ),
        TourSlide(
            type = TourVisualType.TASKS,
            badge = "Tasks Tab",
            title = "Kaj & Proof diye Complete",
            description = "Somoy, priority o subtask soho notun task jog korun. Photo ba screenshot proof chalu rakhle kaj shesh korte asol proman dite hobe.",
            tip = "Tip: Task complete korle linked Focus session o automatically shesh hoy.",
            icon = Icons.Default.Checklist
        ),
        TourSlide(
            type = TourVisualType.FOCUS,
            badge = "Focus Tab",
            title = "Deep Work Focus Timer",
            description = "Kajer jonno focus session chalu korun ar ambient sound shunun. Session shesh hole reward minute joma hobe.",
            tip = "Tip: Pause kora somoy kokhono actual focus time-e jog hoy na.",
            icon = Icons.Default.Timer
        ),
        TourSlide(
            type = TourVisualType.SHIELD,
            badge = "Shield Tab",
            title = "App Blocker & Ironclad Lock",
            description = "Distracting app block korun, daily social limit bosan, ar Rules tab theke Normal, Strict, Hard ba Ironclad mode select korun.",
            tip = "Tip: Rewards tab-e orjito entertainment time dekhte parben.",
            icon = Icons.Default.Shield
        ),
        TourSlide(
            type = TourVisualType.ROUTINE,
            badge = "Routine & Alarms",
            title = "Daily o Weekly Routine",
            description = "Clock picker diye routine block, alarm ar voice reminder set korun. Specific date ba weekly days duitai select kora jay.",
            tip = "Tip: Sob din selected thakle 'Every Day'-te abar tap korle sob unmark hobe.",
            icon = Icons.Default.Alarm
        ),
        TourSlide(
            type = TourVisualType.AI_COACH,
            badge = "AI Coach Tab",
            title = "Coach & Personal Assistant",
            description = "Coach mode kora headmaster-er moto focus-e rakhe. Assistant mode app khola, YouTube song, alarm, maps ar message/photo porar kaj kore.",
            tip = "Tip: Mic button ba photo attach kore druto command dite parben.",
            icon = Icons.Default.Psychology
        )
    )
    UiLanguage.ENGLISH -> listOf(
        TourSlide(
            type = TourVisualType.HOME,
            badge = "Home Tab",
            title = "Home & Profile Mode Ring",
            description = "Track daily progress, focus minutes, and your current routine at a glance. The profile avatar ring and dot color show your active Discipline Mode.",
            tip = "Teal = Normal • Blue = Strict • Amber = Hard • Red = Ironclad",
            icon = Icons.Default.Dashboard
        ),
        TourSlide(
            type = TourVisualType.TASKS,
            badge = "Tasks Tab",
            title = "Tasks, Subtasks & Proof",
            description = "Create timed tasks with priorities and subtasks. Enable photo or screenshot proof when you want strict verification before marking done.",
            tip = "Tip: Completing a linked task automatically finishes its running focus session.",
            icon = Icons.Default.Checklist
        ),
        TourSlide(
            type = TourVisualType.FOCUS,
            badge = "Focus Tab",
            title = "Deep Work Focus Timer",
            description = "Run distraction-free countdown sessions with optional ambient audio. Completed sessions unlock earned reward minutes.",
            tip = "Tip: Paused time is never counted toward your real focus total.",
            icon = Icons.Default.Timer
        ),
        TourSlide(
            type = TourVisualType.SHIELD,
            badge = "Shield Tab",
            title = "App Blocker & Ironclad Lock",
            description = "Block distracting apps, set daily social quotas, and switch between Normal, Strict, Hard, or Ironclad modes inside the Rules tab.",
            tip = "Tip: Check the Rewards tab to see earned break time.",
            icon = Icons.Default.Shield
        ),
        TourSlide(
            type = TourVisualType.ROUTINE,
            badge = "Routine & Alarms",
            title = "Daily & Weekly Routines",
            description = "Schedule time blocks with alarms and voice announcements using either weekly repeating days or a specific calendar date.",
            tip = "Tip: Tap Every Day again when all days are selected to unmark them all.",
            icon = Icons.Default.Alarm
        ),
        TourSlide(
            type = TourVisualType.AI_COACH,
            badge = "AI Coach Tab",
            title = "Coach & Personal Assistant",
            description = "Switch between Coach (strict focus headmaster) and Assistant (open apps, play YouTube songs, set alarms, search Maps, draft messages & read photos).",
            tip = "Tip: Use voice input or attach a screenshot for faster help.",
            icon = Icons.Default.Psychology
        )
    )
}
