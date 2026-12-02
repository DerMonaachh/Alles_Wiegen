package com.example.alleswiegen.screens

import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

import androidx.compose.material.icons.Icons
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import com.example.alleswiegen.GameUiState
import com.example.alleswiegen.GameViewModel
import com.example.alleswiegen.PlayerScoreEntry
import com.example.alleswiegen.UnlockedAchievementNotice
import com.example.alleswiegen.components.EvaluationGraphDialog
import com.example.alleswiegen.getRankOf
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import androidx.core.graphics.set
import androidx.core.graphics.createBitmap
import com.example.alleswiegen.components.QrCodeDialog

// Enum für die verschiedenen Ranking-Modi
enum class RankingMode(val title: String) {
    Gesamt("Klassisch"),
    OhneExxer("Ohne Bagel"),
    OhneWorst("Ohne max. Fehler"),
    Profi("Ohne Bagel ohne max. Fehler")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RankingScreen(viewModel: GameViewModel, uiState: GameUiState) {
    var selectedMode by remember { mutableStateOf(RankingMode.Gesamt) }
    val context = LocalContext.current
    var showQrDialog by remember { mutableStateOf(false) }
    var showUnlockedAchievementsDialog by remember { mutableStateOf(false) }
    var isResultExpanded by remember { mutableStateOf(false) }
    var showEvaluationGraph by remember { mutableStateOf(false) }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    // Berechnungen der verschiedenen Listen
    val displayList = when (selectedMode) {
        RankingMode.Gesamt -> {
            uiState.players.sortedBy { it.totalError }.map { Triple(it, it.totalError, "") }
        }

        RankingMode.OhneWorst -> {
            uiState.players.map { player ->
                val worstSip = player.sipsErrors.maxOfOrNull { it.amount } ?: 0
                val detailText = if (worstSip > 0) " (Ignoriert: ${worstSip}g max. Fehler)" else ""
                Triple(player, (player.totalError - worstSip).coerceAtLeast(0), detailText)
            }.sortedBy { it.second }
        }

        RankingMode.OhneExxer -> {
            uiState.players.map { player ->
                val regularErrors = player.sipsErrors.filter { !it.exxer }.sumOf { it.amount }
                val bagelErrors = player.sipsErrors.filter { it.exxer }.sumOf { it.amount }
                val detailText = if (bagelErrors > 0) " (Ignoriert: ${bagelErrors}g Bagel)" else ""
                Triple(player, regularErrors, detailText)
            }.sortedBy { it.second }
        }

        RankingMode.Profi -> {
            uiState.players.map { player ->
                val regularSips = player.sipsErrors.filter { !it.exxer }
                val sum = regularSips.sumOf { it.amount }
                val worst = regularSips.maxOfOrNull { it.amount } ?: 0
                val bagelErrors = player.sipsErrors.filter { it.exxer }.sumOf { it.amount }
                val parts = mutableListOf<String>()
                if (bagelErrors > 0) parts.add("${bagelErrors}g Bagel")
                if (worst > 0) parts.add("${worst}g max. Fehler")
                val detailText = if (parts.isNotEmpty()) " (Ignoriert: ${parts.joinToString(", ")})" else ""
                Triple(player, (sum - worst).coerceAtLeast(0), detailText)
            }.sortedBy { it.second }
        }
    }


    Column(modifier = Modifier.fillMaxSize()) {
        // Tab-Leiste oben
        PrimaryTabRow(selectedTabIndex = selectedMode.ordinal) {
            RankingMode.entries.forEach { mode ->
                Tab(
                    selected = selectedMode == mode,
                    onClick = { selectedMode = mode },
                    text = { Text(mode.title, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Column(modifier = Modifier
            .padding(16.dp)
            .weight(1f)) {
            // Header-Info
            Text(
                text = when (selectedMode) {
                    RankingMode.Gesamt -> "Klassische Wertung aller Schlucke"
                    RankingMode.OhneExxer -> "Fehler durch Bagel werden ignoriert"
                    RankingMode.OhneWorst -> "Der schlechteste Schluck wird abgezogen (kann auch von Bagel sein)"
                    RankingMode.Profi -> "Fehler durch Bagel werden ignoriert & schlechtester regulärer Schluck ignoriert."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )

            Spacer(Modifier.height(12.dp))

            // Haupt-Aktions-Button: Bewertung starten
            Button(
                onClick = { showEvaluationGraph = true },
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(12.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ShowChart,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Bewertung starten",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(Modifier.height(8.dp))

            // Expandable Header für die Platzierungsergebnisse
            OutlinedCard(
                onClick = { isResultExpanded = !isResultExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isResultExpanded) "Ergebnisse einklappen" else "Ergebnisse anzeigen / ausklappen",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = if (isResultExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            if (isResultExpanded) {
                if (isLandscape){
                    LazyVerticalGrid(
                        columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(3),
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(displayList.withIndex().toList()) {  (index, data) ->
                            val (player, score, detailText) = data
                            ListItem(
                                headlineContent = { Text("${index + 1}. ${player.name}") },
                                supportingContent = {
                                    Text("Fehler: ${score}g$detailText")
                                },
                                trailingContent = {
                                    if (index == 0) Text(
                                        "🏆",
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                },
                                colors = ListItemDefaults.colors(
                                    containerColor = if (index == 0) MaterialTheme.colorScheme.primaryContainer.copy(
                                        alpha = 0.3f
                                    ) else MaterialTheme.colorScheme.surface
                                )
                            )
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }
                else {
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(displayList.withIndex().toList()) { (index, data) ->
                            val (player, score, detailText) = data
                            ListItem(
                                headlineContent = { Text("${index + 1}. ${player.name}") },
                                supportingContent = {
                                    Text("Fehler: ${score}g$detailText")
                                },
                                trailingContent = {
                                    if (index == 0) Text(
                                        "🏆",
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                },
                                colors = ListItemDefaults.colors(
                                    containerColor = if (index == 0) MaterialTheme.colorScheme.primaryContainer.copy(
                                        alpha = 0.3f
                                    ) else MaterialTheme.colorScheme.surface
                                )
                            )
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Ergebnis ist eingeklappt.\nStarte oben die Bewertung oder klappe die Liste aus.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }

        // Button unten fixiert
        Box(modifier = Modifier.padding(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val unlockedCount = uiState.unlockedAchievementsInCurrentGame.size
                val hasUnlocked = unlockedCount > 0

                Button(
                    onClick = { showUnlockedAchievementsDialog = true },
                    enabled = hasUnlocked,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (hasUnlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = "Achievements",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (hasUnlocked) "Erreichte Achievements ($unlockedCount)" else "Keine neuen Achievements"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.resetGame(context) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Hauptmenü")
                    }
                    OutlinedButton(
                        onClick = { showQrDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("QR Code")
                    }
                }
            }
        }
    }
    if (showQrDialog) {
        QrCodeDialog(csvData = viewModel.generateCsvForQr(), onDismiss = { showQrDialog = false })
    }
    if (showEvaluationGraph) {
        EvaluationGraphDialog(
            players = uiState.players,
            onDismiss = {
                showEvaluationGraph = false
                isResultExpanded = true
            }
        )
    }
    if (showUnlockedAchievementsDialog) {
        UnlockedAchievementsDialog(
            notices = uiState.unlockedAchievementsInCurrentGame,
            onDismiss = { showUnlockedAchievementsDialog = false }
        )
    }
}

@Composable
fun UnlockedAchievementsDialog(
    notices: List<UnlockedAchievementNotice>,
    onDismiss: () -> Unit
) {
    var currentIndex by remember { mutableIntStateOf(0) }

    if (notices.isEmpty()) {
        onDismiss()
        return
    }

    val currentNotice = notices.getOrNull(currentIndex) ?: notices.first()
    val definition = currentNotice.achievement
    val tier = currentNotice.tier

    val bronzeColor = Color(0xFFCD7F32)
    val silverColor = Color(0xFFC0C0C0)
    val goldColor = Color(0xFFFFD700)

    val (badgeText, badgeColor) = when (tier) {
        3 -> "GOLD" to goldColor
        2 -> "SILBER" to silverColor
        1 -> "BRONZE" to bronzeColor
        else -> "FREIGESCHALTET" to MaterialTheme.colorScheme.primary
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "🎉 Achievement Freigeschaltet!",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Erreicht von ${currentNotice.playerName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(badgeColor.copy(alpha = 0.25f))
                ) {
                    if (definition.imageResId != null) {
                        Image(
                            painter = painterResource(id = definition.imageResId),
                            contentDescription = definition.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else {
                        Icon(
                            imageVector = definition.icon,
                            contentDescription = definition.title,
                            tint = badgeColor,
                            modifier = Modifier.size(56.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    color = badgeColor,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = definition.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = definition.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Achievement ${currentIndex + 1} von ${notices.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (currentIndex < notices.size - 1) {
                        currentIndex++
                    } else {
                        onDismiss()
                    }
                }
            ) {
                Text(if (currentIndex < notices.size - 1) "Nächstes" else "Schließen")
            }
        }
    )
}

