package com.winnr.app.feature.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.winnr.app.core.database.dao.AchievementDao
import com.winnr.app.core.database.dao.PresetDao
import com.winnr.app.core.datastore.AppSettings
import com.winnr.app.core.designsystem.LocalHaptics
import com.winnr.app.core.designsystem.RankCrests
import com.winnr.app.core.designsystem.WinnrPalette
import com.winnr.app.core.designsystem.WinnrText
import com.winnr.app.core.designsystem.amoledBorder
import com.winnr.app.core.designsystem.pressScale
import com.winnr.app.core.designsystem.rememberPressMorphShape
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

data class Phase1Counts(val presets: Int = 0, val achievements: Int = 0)

@HiltViewModel
class Phase1PreviewViewModel @Inject constructor(
    presetDao: PresetDao,
    achievementDao: AchievementDao,
) : ViewModel() {
    val counts = combine(presetDao.observePresetCount(), achievementDao.observeAll()) { p, a ->
        Phase1Counts(presets = p, achievements = a.size)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Phase1Counts())
}

/** Phase 1 smoke test of theme, tabular numerals, shapes, haptics and DB seeding. Replaced by the nav host in Phase 2. */
@Composable
fun Phase1PreviewScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    viewModel: Phase1PreviewViewModel = hiltViewModel(),
) {
    val counts by viewModel.counts.collectAsStateWithLifecycle()
    val haptics = LocalHaptics.current
    val sampleStart = remember { Instant.now().minus(Duration.ofDays(14).plusHours(6).plusMinutes(42)) }
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Instant.now()
            delay(1000L - (System.currentTimeMillis() % 1000L))
        }
    }
    val elapsed = Duration.between(sampleStart, now)
    val timer = "%dd %02dh %02dm %02ds".format(
        elapsed.toDays(), elapsed.toHours() % 24, elapsed.toMinutes() % 60, elapsed.seconds % 60,
    )

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyColumn(
            modifier = Modifier.windowInsetsPadding(WindowInsets.systemBars),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item {
                Text("Winnr", style = MaterialTheme.typography.displayMedium)
                Text(
                    "Phase 1 foundation check",
                    style = WinnrText.Editorial,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                val shape = RoundedCornerShape(32.dp)
                Column(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer, shape)
                        .amoledBorder(shape).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Live tabular timer", style = MaterialTheme.typography.labelLarge)
                    Text(timer, style = WinnrText.TimerHero, color = MaterialTheme.colorScheme.primary)
                    Text(
                        "Database seeded: ${counts.presets} presets, ${counts.achievements} achievements",
                        style = WinnrText.Countdown,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item {
                Text("Palette", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(WinnrPalette.entries) { p ->
                        FilterChip(
                            selected = settings.palette == p && !settings.useDynamicColor,
                            onClick = { onUpdateSettings { it.copy(palette = p, useDynamicColor = false) } },
                            label = { Text(p.label) },
                        )
                    }
                    item {
                        FilterChip(
                            selected = settings.useDynamicColor,
                            onClick = { onUpdateSettings { it.copy(useDynamicColor = !it.useDynamicColor) } },
                            label = { Text("Dynamic") },
                        )
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Pure Black AMOLED", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Switch(settings.pureBlack, { v -> onUpdateSettings { it.copy(pureBlack = v) } })
                }
            }
            item {
                Text("14 rank crests", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(RankCrests.polygons) { index, _ ->
                        Box(
                            Modifier.size(52.dp).background(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f + 0.05f * index),
                                RankCrests.shapeFor(index),
                            ),
                        )
                    }
                }
            }
            item {
                val source = remember { MutableInteractionSource() }
                val pressed by source.collectIsPressedAsState()
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { haptics?.pledgeRamp() },
                        shape = rememberPressMorphShape(pressed),
                        interactionSource = source,
                        modifier = Modifier.pressScale(source),
                    ) { Text("Pledge ramp") }
                    Button(onClick = { haptics?.pledgeConfirm() }) { Text("Confirm thud") }
                    Button(onClick = { haptics?.rankUnlock() }) { Text("Rank") }
                }
            }
        }
    }
}
