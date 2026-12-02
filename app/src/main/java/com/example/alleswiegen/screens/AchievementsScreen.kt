package com.example.alleswiegen.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alleswiegen.AchievementEntry
import com.example.alleswiegen.GameUiState
import com.example.alleswiegen.AchievementDefinition
import com.example.alleswiegen.Achievements
import com.example.alleswiegen.GameViewModel

enum class AchievementSortOption(val label: String) {
    ALPHABETICAL("Alphabetisch"),
    TIMES_ACHIEVED("Wie oft erreicht")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AchievementsScreen(viewModel: GameViewModel, uiState: GameUiState) {
    val allScores by viewModel.allScores.collectAsState(initial = emptyList())
    
    // Extrahieren aller eindeutigen Spielernamen aus der Datenbank und den vergangenen Spielern
    val allPlayerNames = remember(allScores, uiState.previousPlayers) {
        (allScores.map { it.name } + uiState.previousPlayers)
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }

    var selectedPlayerName by remember {
        mutableStateOf(allPlayerNames.firstOrNull() ?: "Spieler 1")
    }

    var selectedSortOption by remember {
        mutableStateOf(AchievementSortOption.ALPHABETICAL)
    }

    var dropdownExpanded by remember { mutableStateOf(false) }
    var sortDropdownExpanded by remember { mutableStateOf(false) }
    var showDeletePlayerAchievementsDialog by remember { mutableStateOf(false) }

    // Achievements für den ausgewählten Spieler laden
    val userAchievementsFlow = remember(selectedPlayerName) {
        viewModel.getAchievementsForPlayer(selectedPlayerName)
    }
    val userAchievements by userAchievementsFlow.collectAsState(initial = emptyList())

    // Sortierte Achievements basierend auf der Auswahl
    val sortedAchievements = remember(selectedSortOption, userAchievements) {
        when (selectedSortOption) {
            AchievementSortOption.ALPHABETICAL -> {
                Achievements.ALL.sortedBy { it.title }
            }
            AchievementSortOption.TIMES_ACHIEVED -> {
                Achievements.ALL.sortedWith(
                    compareByDescending<AchievementDefinition> { achievementDef ->
                        userAchievements.find { it.achievementId == achievementDef.id }?.progress ?: 0
                    }.thenBy { it.title }
                )
            }
        }
    }

    if (showDeletePlayerAchievementsDialog) {
        AlertDialog(
            onDismissRequest = { showDeletePlayerAchievementsDialog = false },
            title = { Text("Achievements zurücksetzen?") },
            text = { Text("Möchtest du wirklich alle Achievements für '$selectedPlayerName' löschen? Diese Aktion kann nicht rückgängig gemacht werden.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearAchievementsForPlayer(selectedPlayerName)
                        showDeletePlayerAchievementsDialog = false
                    }
                ) {
                    Text("Löschen", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeletePlayerAchievementsDialog = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Achievements & Erfolge",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // --- Spieler-Auswahl Dropdown mit Löschen-Button ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExposedDropdownMenuBox(
                expanded = dropdownExpanded,
                onExpandedChange = { dropdownExpanded = !dropdownExpanded },
                modifier = Modifier.weight(1f)
            ) {
                OutlinedTextField(
                    value = selectedPlayerName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Spieler auswählen") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                    colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )

                ExposedDropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false }
                ) {
                    if (allPlayerNames.isEmpty()) {
                        DropdownMenuItem(
                            text = { Text("Keine Spieler vorhanden") },
                            onClick = { dropdownExpanded = false }
                        )
                    } else {
                        allPlayerNames.forEach { name ->
                            DropdownMenuItem(
                                text = { Text(name) },
                                onClick = {
                                    selectedPlayerName = name
                                    dropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = { showDeletePlayerAchievementsDialog = true },
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Achievements für diesen Spieler löschen",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }

        // --- Sortierung / Filter Dropdown ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExposedDropdownMenuBox(
                expanded = sortDropdownExpanded,
                onExpandedChange = { sortDropdownExpanded = !sortDropdownExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedSortOption.label,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Sortierung") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sortDropdownExpanded) },
                    colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )

                ExposedDropdownMenu(
                    expanded = sortDropdownExpanded,
                    onDismissRequest = { sortDropdownExpanded = false }
                ) {
                    AchievementSortOption.entries.forEach { sortOption ->
                        DropdownMenuItem(
                            text = { Text(sortOption.label) },
                            onClick = {
                                selectedSortOption = sortOption
                                sortDropdownExpanded = false
                            }
                        )
                    }
                }
            }
        }

        // --- Achievement Liste ---
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(sortedAchievements) { achievementDef ->
                val userEntry = userAchievements.find { it.achievementId == achievementDef.id }
                AchievementCard(
                    definition = achievementDef,
                    entry = userEntry
                )
            }
        }
    }
}

@Composable
fun AchievementCard(
    definition: AchievementDefinition,
    entry: AchievementEntry?
) {
    val progress = entry?.progress ?: 0
    val tier = entry?.tier ?: 0

    // Farben für die Tiers
    val bronzeColor = Color(0xFFCD7F32)
    val silverColor = Color(0xFFC0C0C0)
    val goldColor = Color(0xFFFFD700)

    val (badgeText, badgeColor, borderColor, containerColor) = when (tier) {
        3 -> Quadruple("GOLD", goldColor, goldColor, goldColor.copy(alpha = 0.15f))
        2 -> Quadruple("SILBER", silverColor, silverColor, silverColor.copy(alpha = 0.15f))
        1 -> Quadruple("BRONZE", bronzeColor, bronzeColor, bronzeColor.copy(alpha = 0.15f))
        else -> Quadruple("GESPERRT", Color.Gray, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
    }

    val nextReq = when {
        progress < definition.bronzeReq -> definition.bronzeReq
        progress < definition.silverReq -> definition.silverReq
        progress < definition.goldReq -> definition.goldReq
        else -> definition.goldReq
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(if (tier > 0) 2.dp else 1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon / Image Container
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(if (tier > 0) badgeColor.copy(alpha = 0.3f) else Color.Gray.copy(alpha = 0.2f))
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
                        tint = if (tier > 0) badgeColor else Color.Gray,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Details Column
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = definition.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (tier > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )

                    Surface(
                        color = if (tier > 0) badgeColor else Color.Gray,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = badgeText,
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = definition.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Progress Bar
                if (tier < 3) {
                    val progressFraction = if (nextReq > 0) (progress.toFloat() / nextReq.toFloat()).coerceIn(0f, 1f) else 0f
                    Column {
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = if (tier > 0) badgeColor else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$progress / $nextReq mal geschafft",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp
                        )
                    }
                } else {
                    Text(
                        text = "★ Maximales Level erreicht! ($progress mal geschafft)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = goldColor
                    )
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
