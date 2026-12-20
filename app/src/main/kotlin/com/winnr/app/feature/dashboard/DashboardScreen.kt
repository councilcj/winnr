package com.winnr.app.feature.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.*
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.winnr.app.core.database.HabitPresetEntity
import com.winnr.app.core.designsystem.LocalHaptics
import com.winnr.app.core.designsystem.WinnrText
import com.winnr.app.domain.repository.HabitSummary
import com.winnr.app.feature.habitdetail.RelapsePostMortemDialog
import kotlinx.coroutines.launch
import java.time.Instant

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DashboardScreen(onOpenPanic: () -> Unit, viewModel: DashboardViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val now by viewModel.now.collectAsStateWithLifecycle()
    val haptics = LocalHaptics.current
    val snackbar = remember { SnackbarHostState() }
    val onAction = viewModel::onAction

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is DashboardEvent.Message -> launch { snackbar.showSnackbar(event.text) }
                DashboardEvent.PledgeCommitted -> launch { snackbar.showSnackbar("Pledge made. You've got this.") }
                is DashboardEvent.RankUnlocked -> haptics?.rankUnlock()
            }
        }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Box(Modifier.fillMaxSize()) {
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LargeTopAppBar(
                title = { Text("Winnr") },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                actions = {
                    IconButton(onClick = { onAction(DashboardAction.ToggleFocusMode) }) {
                        Icon(
                            Icons.Rounded.CenterFocusStrong, contentDescription = "Focus mode",
                            tint = if (state.focusMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { onAction(DashboardAction.ToggleLayout) }) {
                        Icon(
                            if (state.layoutGrid) Icons.Rounded.ViewCarousel else Icons.Rounded.GridView,
                            contentDescription = if (state.layoutGrid) "Carousel view" else "Grid view",
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        when {
            state.loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                LoadingIndicator(Modifier.size(88.dp))
            }
            state.habits.isEmpty() -> EmptyState(
                presets = state.presets,
                onPreset = { onAction(DashboardAction.OpenEditor(null, it)) },
                modifier = Modifier.padding(padding),
            )
            state.layoutGrid -> GridContent(state, now, onAction, Modifier.padding(padding))
            else -> CarouselContent(state, now, onAction, Modifier.padding(padding))
        }
    }

    FloatingNav(
        onOpenPanic = onOpenPanic,
        onAddHabit = { onAction(DashboardAction.OpenEditor(null)) },
    )
    }

    state.editor?.let { editor ->
        HabitEditorSheet(
            editor = editor,
            existing = state.habits.firstOrNull { it.habit.id == editor.habitId }?.habit,
            presets = state.presets,
            onSave = { onAction(DashboardAction.SaveHabit(it)) },
            onDelete = { onAction(DashboardAction.DeleteHabit(it)) },
            onDismiss = { onAction(DashboardAction.DismissEditor) },
        )
    }
    state.slipHabitId?.let { id ->
        state.habits.firstOrNull { it.habit.id == id }?.let { summary ->
            RelapsePostMortemDialog(
                habit = summary.habit,
                presetTriggers = state.presets.firstOrNull { it.presetKey == summary.habit.presetKey }?.commonTriggers.orEmpty(),
                onDismiss = { onAction(DashboardAction.DismissSlip) },
                onConfirm = { resolution, postMortem -> onAction(DashboardAction.ConfirmSlip(id, resolution, postMortem)) },
            )
        }
    }
    state.reviewHabitId?.let { id ->
        state.habits.firstOrNull { it.habit.id == id }?.let { summary ->
            summary.awaitingReview?.let { pledge ->
                EveningReviewDialog(
                    habitName = summary.habit.name,
                    onDismiss = { onAction(DashboardAction.DismissReview) },
                    onSubmit = { difficulty, nearMisses, win ->
                        onAction(DashboardAction.SubmitReview(pledge.id, difficulty, nearMisses, win))
                    },
                )
            }
        }
    }
    state.rankUnlock?.let { RankUnlockDialog(it) { onAction(DashboardAction.DismissRankUnlock) } }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CarouselContent(state: DashboardUiState, now: Instant, onAction: (DashboardAction) -> Unit, modifier: Modifier) {
    val visible = state.visibleHabits
    val selected = state.selected
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ReviewBanners(visible, onAction, Modifier.padding(horizontal = 16.dp))
        if (visible.size == 1) {
            val only = visible.first()
            HeroGoalCard(
                summary = only, now = now, selected = true, compact = false,
                onClick = { onAction(DashboardAction.SelectHabit(only.habit.id)) },
                onTimerTap = { onAction(DashboardAction.CycleTimer(only.habit.id)) },
                modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
            )
        } else {
            val carouselState = rememberCarouselState { visible.size }
            HorizontalMultiBrowseCarousel(
                state = carouselState,
                preferredItemWidth = 320.dp,
                modifier = Modifier.fillMaxWidth().height(360.dp),
                itemSpacing = 12.dp,
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) { index ->
                val s = visible.getOrNull(index)
                if (s != null) {
                    HeroGoalCard(
                        summary = s, now = now, selected = s.habit.id == selected?.habit?.id, compact = false,
                        onClick = { onAction(DashboardAction.SelectHabit(s.habit.id)) },
                        onTimerTap = { onAction(DashboardAction.CycleTimer(s.habit.id)) },
                        modifier = Modifier.fillMaxSize().maskClip(MaterialTheme.shapes.extraLarge),
                    )
                }
            }
        }
        if (visible.size > 1) {
            Text(
                "Tap a card to select it, tap its timer to change the display.",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
        if (selected != null) ActionsPanel(state, selected, now, onAction)
    }
}

@Composable
private fun GridContent(state: DashboardUiState, now: Instant, onAction: (DashboardAction) -> Unit, modifier: Modifier) {
    val visible = state.visibleHabits
    val selected = state.selected
    LazyVerticalGrid(
        columns = GridCells.Adaptive(170.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) { ReviewBanners(visible, onAction, Modifier) }
        items(visible, key = { it.habit.id }) { s ->
            HeroGoalCard(
                summary = s, now = now, selected = s.habit.id == selected?.habit?.id, compact = true,
                onClick = { onAction(DashboardAction.SelectHabit(s.habit.id)) },
                onTimerTap = { onAction(DashboardAction.CycleTimer(s.habit.id)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (selected != null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                ActionsPanel(state, selected, now, onAction, Modifier.padding(top = 8.dp), horizontalPadding = 0)
            }
        }
    }
}

@Composable
private fun ReviewBanners(habits: List<HabitSummary>, onAction: (DashboardAction) -> Unit, modifier: Modifier) {
    val waiting = habits.filter { it.awaitingReview != null }
    if (waiting.isEmpty()) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        waiting.forEach { s ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Pledge finished", style = MaterialTheme.typography.titleSmall)
                        Text(s.habit.name, style = MaterialTheme.typography.bodyMedium)
                    }
                    FilledTonalButton(onClick = { onAction(DashboardAction.OpenReview(s.habit.id)) }) { Text("Review") }
                }
            }
        }
    }
}

@Composable
private fun ActionsPanel(
    state: DashboardUiState,
    summary: HabitSummary,
    now: Instant,
    onAction: (DashboardAction) -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Int = 16,
) {
    Column(modifier.padding(horizontal = horizontalPadding.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(summary.habit.name, style = MaterialTheme.typography.titleLarge)
        HoldToPledgeSplitButton(
            duration = state.pledgeDuration,
            onDurationChange = { onAction(DashboardAction.SetPledgeDuration(it)) },
            activePledge = summary.activePledge,
            now = now,
            onCommit = { onAction(DashboardAction.CommitPledge(summary.habit.id)) },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { onAction(DashboardAction.OpenSlip(summary.habit.id)) }, modifier = Modifier.weight(1f)) {
                Text("I slipped")
            }
            OutlinedButton(onClick = { onAction(DashboardAction.OpenEditor(summary.habit.id)) }, modifier = Modifier.weight(1f)) {
                Text("Edit")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyState(presets: List<HabitPresetEntity>, onPreset: (String) -> Unit, modifier: Modifier) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(Icons.Rounded.Spa, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
        Text("What are you leaving behind?", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Text(
            "Pick a template to start. Everything stays on this phone.",
            style = WinnrText.Editorial, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            presets.forEach { p ->
                AssistChip(onClick = { onPreset(p.presetKey) }, label = { Text("${p.iconSymbol} ${p.name}") })
            }
        }
    }
}

/** M3E floating toolbar: Home, a high-contrast Panic button, and New habit. */
@Composable
private fun BoxScope.FloatingNav(onOpenPanic: () -> Unit, onAddHabit: () -> Unit) {
    HorizontalFloatingToolbar(
        expanded = true,
        modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp),
        leadingContent = {
            IconButton(onClick = { }) { Icon(Icons.Rounded.Home, contentDescription = "Home", tint = MaterialTheme.colorScheme.primary) }
        },
        trailingContent = {
            FilledTonalIconButton(onClick = onAddHabit) { Icon(Icons.Rounded.Add, contentDescription = "New habit") }
        },
        content = {
            FilledIconButton(
                onClick = onOpenPanic,
                modifier = Modifier.width(76.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) { Icon(Icons.Rounded.Warning, contentDescription = "Panic Mode") }
        },
    )
}
