package com.winnr.app.feature.panic

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.winnr.app.core.database.PanicOutcome
import com.winnr.app.core.designsystem.WinnrLoadingScreen
import com.winnr.app.core.designsystem.WinnrText
import kotlinx.coroutines.launch

private data class ToolTab(val key: String, val title: String, val icon: ImageVector)

private val tools = listOf(
    ToolTab(PanicTool.BREATHING, "Breathe", Icons.Rounded.Air),
    ToolTab(PanicTool.SURF, "Urge surf", Icons.Rounded.Waves),
    ToolTab(PanicTool.TAPE, "Tape forward", Icons.Rounded.FastForward),
    ToolTab(PanicTool.FIDGET, "Fidget", Icons.Rounded.TouchApp),
    ToolTab(PanicTool.GROUNDING, "Ground", Icons.Rounded.Visibility),
    ToolTab(PanicTool.RESET, "Reset", Icons.Rounded.FitnessCenter),
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PanicModeScreen(onClose: () -> Unit, viewModel: PanicViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val onAction = viewModel::onAction
    val scope = rememberCoroutineScope()
    val motion = MaterialTheme.motionScheme

    if (state.loading) {
        WinnrLoadingScreen(message = "Breathe. I am setting things up.")
        return
    }

    val pagerState = rememberPagerState { tools.size }
    LaunchedEffect(pagerState.currentPage) { onAction(PanicAction.MarkTool(tools[pagerState.currentPage].key)) }

    var finishOutcome by remember { mutableStateOf<PanicOutcome?>(null) }
    var habitMenu by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Panic Mode") },
                navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = "Leave Panic Mode") } },
                actions = {
                    if (state.habits.size > 1) {
                        Box {
                            AssistChip(onClick = { habitMenu = true }, label = { Text(state.selected?.habit?.name ?: "Choose habit") })
                            DropdownMenu(expanded = habitMenu, onDismissRequest = { habitMenu = false }) {
                                state.habits.forEach { h ->
                                    DropdownMenuItem(
                                        text = { Text("${h.habit.iconSymbol} ${h.habit.name}") },
                                        onClick = { habitMenu = false; onAction(PanicAction.SelectHabit(h.habit.id)) },
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
                Row(
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = { finishOutcome = PanicOutcome.RELAPSED },
                        modifier = Modifier.weight(1f).height(52.dp),
                    ) { Text("I slipped") }
                    Button(
                        onClick = { finishOutcome = PanicOutcome.SURVIVED },
                        modifier = Modifier.weight(2f).height(52.dp),
                    ) { Text("I rode it out", style = MaterialTheme.typography.titleMedium) }
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Text(
                "This will pass. Urges peak and fade.",
                style = WinnrText.Editorial.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
            )
            PrimaryScrollableTabRow(
                selectedTabIndex = pagerState.currentPage,
                edgePadding = 12.dp,
                containerColor = MaterialTheme.colorScheme.background,
            ) {
                tools.forEachIndexed { index, tool ->
                    Tab(
                        selected = pagerState.currentPage == index,
                        onClick = { scope.launch { pagerState.animateScrollToPage(index, animationSpec = motion.defaultSpatialSpec()) } },
                        text = { Text(tool.title) },
                        icon = { Icon(tool.icon, contentDescription = null) },
                    )
                }
            }
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                beyondViewportPageCount = tools.size,
                userScrollEnabled = true,
            ) { page ->
                val current = pagerState.currentPage == page
                when (tools[page].key) {
                    PanicTool.BREATHING -> BreathingPacerCanvas(
                        isCurrentPage = current,
                        soundEnabled = state.soundEnabled,
                        onStarted = { onAction(PanicAction.MarkTool(PanicTool.BREATHING)) },
                        onSecondsBreathed = { onAction(PanicAction.AddBreathing(it)) },
                    )
                    PanicTool.SURF -> UrgeSurfWaveCanvas(
                        isCurrentPage = current,
                        onStarted = { onAction(PanicAction.MarkTool(PanicTool.SURF)) },
                        onUrgeStart = { onAction(PanicAction.SetUrgeStart(it)) },
                        onUrgeMid = { onAction(PanicAction.SetUrgeMid(it)) },
                        onUrgeEnd = { onAction(PanicAction.SetUrgeEnd(it)) },
                        onCompleted = { onAction(PanicAction.CompleteSurf) },
                    )
                    PanicTool.TAPE -> TapeForwardTool(
                        summary = state.selected, slips = state.slips, deck = state.deck,
                        onReframeShown = { onAction(PanicAction.ReframeShown(it)) },
                    )
                    PanicTool.FIDGET -> SensoryFidgetGrid(
                        onStarted = { onAction(PanicAction.MarkTool(PanicTool.FIDGET)) },
                        onPop = { onAction(PanicAction.BubblePopped) },
                    )
                    PanicTool.GROUNDING -> GroundingChecklist(onStarted = { onAction(PanicAction.MarkTool(PanicTool.GROUNDING)) })
                    else -> ResetAndLifelineTool(
                        summary = state.selected,
                        onStarted = { onAction(PanicAction.MarkTool(PanicTool.RESET)) },
                        onLifeline = { onAction(PanicAction.MarkTool(PanicTool.LIFELINE)) },
                    )
                }
            }
        }
    }

    finishOutcome?.let { outcome ->
        var trigger by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { finishOutcome = null },
            title = { Text(if (outcome == PanicOutcome.SURVIVED) "You rode it out" else "Thank you for being honest") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        if (outcome == PanicOutcome.SURVIVED) "What set this off? (optional)"
                        else "A slip is data, not a verdict. What set this off? (optional) You can log it fully from the dashboard.",
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        state.triggers.forEach { t ->
                            FilterChip(selected = trigger == t, onClick = { trigger = if (trigger == t) null else t }, label = { Text(t) })
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { onAction(PanicAction.Finish(outcome, trigger)); finishOutcome = null }) { Text("Done") } },
            dismissButton = { TextButton(onClick = { finishOutcome = null }) { Text("Keep going") } },
        )
    }

    state.summary?.let { s ->
        AlertDialog(
            onDismissRequest = onClose,
            title = { Text(if (s.outcome == PanicOutcome.SURVIVED) "Urge survived" else "Session saved") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This session lasted ${s.minutes.coerceAtLeast(1)} min.")
                    if (s.urgeStart != null && s.urgeEnd != null) Text("Urge intensity: ${s.urgeStart} \u2192 ${s.urgeEnd}")
                    if (s.outcome == PanicOutcome.RELAPSED) Text("Open the dashboard and tap \u201CI slipped\u201D to reset or use a shield. Your history stays safe either way.")
                }
            },
            confirmButton = { Button(onClick = onClose) { Text("Back to dashboard") } },
        )
    }
}
