package com.aistudio.synvorix.kxmpzq.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.aistudio.synvorix.kxmpzq.model.AiAgent
import com.aistudio.synvorix.kxmpzq.model.FactoryAgentBlueprint
import com.aistudio.synvorix.kxmpzq.ui.components.GlassHudCard
import com.aistudio.synvorix.kxmpzq.ui.components.StatusPill
import com.aistudio.synvorix.kxmpzq.ui.components.formatInr
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import com.aistudio.synvorix.kxmpzq.ui.viewmodel.AiTaskState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiArmyScreen(
    agents: List<AiAgent>,
    factoryState: AiTaskState<FactoryAgentBlueprint>,
    agentTaskState: AiTaskState<Pair<String, String>>,
    onToggleAgent: (AiAgent, Boolean) -> Unit,
    onRunAgentTask: (AiAgent, String) -> Unit,
    onClearAgentTask: () -> Unit,
    onGenerateFactoryAgent: (String) -> Unit,
    onDeployFactoryAgent: (FactoryAgentBlueprint) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    var factoryNeedInput by remember { mutableStateOf("") }
    var selectedAgentForRun by remember { mutableStateOf<AiAgent?>(null) }
    var taskInput by remember { mutableStateOf("") }

    val triggerFactoryBuild = {
        if (factoryNeedInput.isNotBlank() && factoryState !is AiTaskState.Loading) {
            onGenerateFactoryAgent(factoryNeedInput)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            val armyContext = androidx.compose.ui.platform.LocalContext.current
            val armyScope = androidx.compose.runtime.rememberCoroutineScope()
            var armyAutoRunning by remember { mutableStateOf(false) }
            var armyRunNote by remember { mutableStateOf<String?>(null) }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MULTI-AI ARMY",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${agents.count { it.enabled }} active • ${agents.count { it.customFactory }} AI-Factory custom",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.glowPrimary
                        )
                    }
                    StatusPill(text = "SUPERVISED BY ManagerAI", color = palette.glowSecondary)
                }

                Button(
                    onClick = {
                        if (!armyAutoRunning) {
                            armyAutoRunning = true
                            armyRunNote = "⚡ सभी सक्रिय एजेंट्स व 20-Worker पाइपलाइन चल रही है..."
                            armyScope.launch {
                                val snap = com.aistudio.synvorix.kxmpzq.aiworker.AIWorkerNetworkEngine
                                    .getInstance(armyContext)
                                    .triggerAutoRunAll(armyContext)
                                armyAutoRunning = false
                                armyRunNote = "✅ Auto Run पूर्ण: ${snap.lastSummary}"
                            }
                        }
                    },
                    enabled = !armyAutoRunning,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("army_autorun_all_btn")
                ) {
                    Text(
                        text = if (armyAutoRunning) "⚡ Running Multi-AI Army..." else "⚡ Auto Run All Agents & 20-Worker Mesh",
                        fontWeight = FontWeight.Bold
                    )
                }

                armyRunNote?.let { note ->
                    Text(
                        text = note,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.successGreen
                    )
                }
            }
        }

        // AI-Factory Card
        item {
            GlassHudCard(borderColor = palette.glowSecondary.copy(alpha = 0.6f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Build,
                        contentDescription = "AI-Factory",
                        tint = palette.glowSecondary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "AI-FACTORY (नया AI खुद बनाएं)",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "6-Step Autonomous Pipeline: Detect → Design → Build → Deploy → Assign → Monitor",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.onCardMuted
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = factoryNeedInput,
                    onValueChange = { factoryNeedInput = it.replace("\n", "") },
                    label = { Text("Describe niche (e.g. Stock Video, Etsy Planner, WhatsApp Lead Bot)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { triggerFactoryBuild() }),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onPreviewKeyEvent { ev ->
                            if (ev.type == KeyEventType.KeyUp && (ev.key == Key.Enter || ev.key == Key.NumPadEnter)) {
                                triggerFactoryBuild()
                                true
                            } else false
                        }
                        .testTag("ai_factory_input")
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = triggerFactoryBuild,
                    enabled = factoryNeedInput.isNotBlank() && factoryState !is AiTaskState.Loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("build_factory_agent_button")
                ) {
                    if (factoryState is AiTaskState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Building New AI Agent...")
                    } else {
                        Text("Build & Design Custom AI Agent")
                    }
                }

                when (factoryState) {
                    is AiTaskState.Success -> {
                        val bp = factoryState.data
                        Spacer(Modifier.height(12.dp))
                        GlassHudCard(borderColor = palette.successGreen) {
                            Text(
                                text = "${bp.emoji} ${bp.name} (${bp.category})",
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.successGreen
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = bp.role,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(6.dp))
                            bp.workflowSteps.take(6).forEachIndexed { idx, step ->
                                Text(
                                    text = "${idx + 1}. $step",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.onCardMuted
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    onDeployFactoryAgent(bp)
                                    factoryNeedInput = ""
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("deploy_factory_agent_button")
                            ) {
                                Text("Deploy ${bp.name} to AI Army")
                            }
                        }
                    }
                    is AiTaskState.Error -> {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = factoryState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.dangerRed
                        )
                    }
                    else -> Unit
                }
            }
        }

        // Agents List
        items(agents, key = { it.id }) { agent ->
            GlassHudCard(
                borderColor = if (agent.customFactory) palette.glowSecondary.copy(alpha = 0.6f) else palette.cardBorder
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(text = agent.emoji, style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = agent.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                if (agent.customFactory) {
                                    Spacer(Modifier.width(6.dp))
                                    StatusPill(text = "FACTORY", color = palette.glowSecondary)
                                }
                            }
                            Text(
                                text = agent.role,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.onCardMuted
                            )
                        }
                    }
                    Switch(
                        checked = agent.enabled,
                        onCheckedChange = { onToggleAgent(agent, it) },
                        modifier = Modifier.testTag("switch_agent_${agent.id}")
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(text = "SCORE ${agent.performanceScore}%", color = palette.glowPrimary)
                        StatusPill(text = "TASKS ${agent.tasksCompleted}", color = palette.successGreen)
                        StatusPill(text = formatInr(agent.earningsInr), color = palette.earningGold)
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = {
                            onClearAgentTask()
                            selectedAgentForRun = agent
                            taskInput = "Generate a high-ROI execution output for ${agent.role}"
                        },
                        enabled = agent.enabled,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("run_agent_${agent.id}")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Run ${agent.name}", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Run")
                    }
                }
            }
        }
    }

    // Single Agent Execution Dialog
    selectedAgentForRun?.let { agent ->
        AlertDialog(
            onDismissRequest = {
                selectedAgentForRun = null
                onClearAgentTask()
            },
            title = {
                Text("${agent.emoji} Execute ${agent.name}")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = taskInput,
                        onValueChange = { taskInput = it },
                        label = { Text("Task Instruction") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    when (agentTaskState) {
                        is AiTaskState.Loading -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(10.dp))
                                Text("${agent.name} is working via Gemini AI...")
                            }
                        }
                        is AiTaskState.Success -> {
                            Text(
                                text = agentTaskState.data.second,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        is AiTaskState.Error -> {
                            Text(
                                text = agentTaskState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.dangerRed
                            )
                        }
                        else -> Unit
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onRunAgentTask(agent, taskInput) },
                    enabled = taskInput.isNotBlank() && agentTaskState !is AiTaskState.Loading
                ) {
                    Text("Execute")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        selectedAgentForRun = null
                        onClearAgentTask()
                    }
                ) {
                    Text("Close")
                }
            }
        )
    }
}
