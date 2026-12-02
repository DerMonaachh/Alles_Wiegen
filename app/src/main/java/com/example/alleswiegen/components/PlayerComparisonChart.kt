package com.example.alleswiegen.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp // WICHTIG für .sp
import com.example.alleswiegen.GameViewModel
import com.example.alleswiegen.PlayerRank
import com.example.alleswiegen.PlayerScoreEntry
import com.example.alleswiegen.screens.Methoden
import com.patrykandpatrick.vico.compose.axis.horizontal.rememberBottomAxis
import com.patrykandpatrick.vico.compose.axis.vertical.rememberStartAxis
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.line.lineChart
import com.patrykandpatrick.vico.compose.chart.line.lineSpec

import com.patrykandpatrick.vico.compose.component.shapeComponent
import com.patrykandpatrick.vico.compose.component.textComponent
import com.patrykandpatrick.vico.compose.dimensions.dimensionsOf
import com.patrykandpatrick.vico.compose.legend.horizontalLegend
import com.patrykandpatrick.vico.compose.legend.legendItem
import com.patrykandpatrick.vico.core.chart.DefaultPointConnector
import com.patrykandpatrick.vico.core.entry.ChartEntryModelProducer
import com.patrykandpatrick.vico.core.entry.entryOf
import com.patrykandpatrick.vico.core.component.shape.Shapes as VicoShapes

@Composable
fun AdvancedPlayerChart(playerRanks: List<PlayerRank>, method: String, yAxisLabel: String = method) {
    val playerNames = playerRanks.map { it.name }.distinct()
    val playerColors = listOf(
        Color(0xFF2196F3), Color(0xFFF44336), Color(0xFF4CAF50),
        Color(0xFFFFEB3B), Color(0xFF9C27B0), Color(0xFF00BCD4),
        Color(0xFFFF9800), Color(0xFF795548), Color(0xFF9E9E9E),
        Color(0xFF607D8B), Color(0xFFE91E63), Color(0xFF3F51B5)
    )

    val textColor = MaterialTheme.colorScheme.onSurface

    // --- LEGENDE ---
    val legend = horizontalLegend(
        items = playerNames.mapIndexed { index, name ->
            val color = playerColors[index % playerColors.size]
            legendItem(
                icon = shapeComponent(shape = VicoShapes.pillShape, color = color),
                label = textComponent(
                    color = textColor,
                    textSize = 12.sp
                ),
                labelText = name
            )
        },
        iconSize = 8.dp,
        iconPadding = 4.dp,
        spacing = 12.dp,
        padding = dimensionsOf(top = 16.dp)
    )

    Chart(
        chart = lineChart(
            lines = playerColors.map { color ->
                lineSpec(
                    lineColor = color,
                    lineThickness = 2.dp,
                    lineBackgroundShader = null,
                    // Fix: Wir verwenden direkt das shapeComponent als point
                    point = shapeComponent(
                        shape = VicoShapes.pillShape,
                        color = color,
                        strokeWidth = 1.dp,
                        strokeColor = Color.White
                    ),
                    pointSize = 6.dp, // Hier wird die Größe definiert
                    pointConnector = DefaultPointConnector(cubicStrength = 0f)
                )
            }
        ),
        chartModelProducer = remember(playerRanks, method) {
            ChartEntryModelProducer(
                playerNames.map { name ->
                    playerRanks.filter { it.name == name }
                        .sortedBy { it.number }
                        .map { rank ->
                            // Hier wird der Y-Wert dynamisch basierend auf 'method' gewählt
                            val yValue = when (method) {
                                Methoden.KLASSISCH.displayName -> rank.pointsByErrorClassic.toFloat()
                                Methoden.EXXEN.displayName -> rank.pointsByErrorNoExxer.toFloat()
                                Methoden.DURSCHNITTLICHER_FEHLER.displayName -> rank.averageError.toFloat()
                                Methoden.BAGEL.displayName -> rank.bagelRate.toFloat()
                                Methoden.BAGEL_GESAMT.displayName -> rank.bagels.toFloat()
                                Methoden.STRAFSCHLUCK_MAGNET.displayName -> rank.strafschluecke.toFloat()
                                Methoden.EWIGER_SIEGER.displayName -> rank.wins.toFloat()
                                Methoden.DURCHSCHNITT_OHNE_STRAFE.displayName -> rank.averageErrorWithoutExer.toFloat()
                                else -> rank.pointsByErrorClassic.toFloat()
                            }
                            entryOf(rank.number.toFloat(), yValue)
                        }
                }
            )
        },
        legend = legend,
        startAxis = rememberStartAxis(
            label = textComponent(color = textColor),
            titleComponent = textComponent(
                color = textColor,
                textSize = 12.sp,
                padding = dimensionsOf(start = 4.dp, end = 4.dp)
            ),
            title = yAxisLabel,
            valueFormatter = { value, _ ->
                if (method == Methoden.KLASSISCH.displayName || method == Methoden.EXXEN.displayName || method == Methoden.BAGEL_GESAMT.displayName || method == Methoden.STRAFSCHLUCK_MAGNET.displayName || method == Methoden.EWIGER_SIEGER.displayName) {
                    // Only show integers (0, 1, 2, etc. and hide 0.5, 1.2, etc.)
                    if (value % 1 == 0f) value.toInt().toString() else ""
                } else if (method == Methoden.BAGEL.displayName || method == Methoden.DURSCHNITTLICHER_FEHLER.displayName || method == Methoden.DURCHSCHNITT_OHNE_STRAFE.displayName) {
                    // Only show multiples of 0.5 (0, 0.5, 1.0, 1.5 etc. and hide 0.25, 0.75, etc.)
                    if ((value * 2) % 1 == 0f) value.toString() else ""
                } else {
                    value.toString()
                }
            }
        ),
        bottomAxis = rememberBottomAxis(
            label = textComponent(color = textColor),
            titleComponent = textComponent(
                color = textColor,
                textSize = 12.sp,
                padding = dimensionsOf(top = 4.dp)
            ),
            title = "Spiel",
            valueFormatter = { value, _ -> "${value.toInt() + 1}" }
        )
    )
}
@Composable
fun transformScoresToPlayerRanks(viewModel: GameViewModel, gameMode: String = "Normal"): List<PlayerRank> {
    // 1. Die Scores aus dem ViewModel beobachten
    val selectedScores by viewModel.filteredScores.collectAsState(initial = emptyList())

    // Filter by gameMode (extensible mapping)
    val modeInt = when (gameMode) {
        "Normal" -> 0
        "Items" -> 1
        else -> 0 // Default to Normal if mode is unknown
    }

    val scoresFilteredByMode = selectedScores.filter { it.gameMode == modeInt }

    // 2. Alle existierenden "Zeit-Indizes" (Int) finden und sortieren.
    // Das stellt sicher, dass wenn Spiel A (Int 10) und Spiel B (Int 25) existieren,
    // diese auf Index 0 und 1 gemappt werden.
    val distinctTime = scoresFilteredByMode
        .map { it.timestamp } // Das ist dein Int-Wert aus der DB
        .distinct()
        .sorted()

    // 3. Mapping: Zeit-Int -> Chart-X-Achse (0, 1, 2...)
    val timeToXAxisMap = distinctTime.withIndex()
        .associate { it.value to it.index.toLong() }

    // 4. Gruppieren nach Spielername
    return scoresFilteredByMode.groupBy { it.name }
        .flatMap { (playerName, scores) ->
            // Innerhalb des Spielers chronologisch sortieren
            val playerSortedScores = scores.sortedBy { it.timestamp }

            var runningBagelCount = 0
            var runningGameCount=0
            var runningSipCount=0
            var runningTotalError=0
            var runningClassicPoints=0
            var runningExxerPoints=0
            var runningStrafschluecke = 0
            var runningWins = 0
            var runningTotalErrorWithoutExer = 0
            var runningSipCountWithoutExer = 0


            playerSortedScores.map { score ->
                // Bagels addieren
                runningBagelCount += score.bagelCount
                runningGameCount+=1

                val newPoints=calculateGenericPoints(score)
                println(score.name)
                println(newPoints)
                runningClassicPoints+=newPoints.first
                runningExxerPoints+=newPoints.second

                runningTotalError += score.totalErrorClassic
                runningSipCount += score.sipCount
                
                runningStrafschluecke += (score.sipCount - score.sipCountWithoutExer)
                if (score.classicPosition == 1) runningWins += 1
                runningTotalErrorWithoutExer += score.totalErrorWithoutExer
                runningSipCountWithoutExer += score.sipCountWithoutExer

                val average = if (runningSipCount > 0) {
                    runningTotalError.toDouble() / runningSipCount.toDouble()
                } else 0.0
                
                val averageWithoutExer = if (runningSipCountWithoutExer > 0) {
                    runningTotalErrorWithoutExer.toDouble() / runningSipCountWithoutExer.toDouble()
                } else 0.0

                val bagelRate = if (runningGameCount > 0) {
                    runningBagelCount.toDouble() / runningGameCount.toDouble()
                } else 0.0

                // Den globalen X-Achsen Index bestimmen
                val xAxisValue = timeToXAxisMap[score.timestamp] ?: 0L

                PlayerRank(
                    name = playerName,
                    number= xAxisValue, // Der gemappte Index (0, 1, 2...)

                    averageError = average,
                    bagelRate = bagelRate,
                    bagels = runningBagelCount,
                    // Deine generische Punkte-Logik
                    pointsByErrorClassic = runningClassicPoints,
                    pointsByErrorNoExxer = runningExxerPoints,
                    time = score.timestamp,
                    strafschluecke = runningStrafschluecke,
                    wins = runningWins,
                    averageErrorWithoutExer = averageWithoutExer,
                )
            }
        }
        .sortedBy { it.time }
}
@Composable
fun getFinalPlayerRanks(allRanks :List<PlayerRank>): List<PlayerRank> {


    return allRanks
        .groupBy { it.name }
        .map { (_, ranks) ->
            // Da die Liste in transformScoresToPlayerRanks bereits nach Zeit sortiert wird,
            // ist der letzte Eintrag pro Gruppe der aktuellste.
            ranks.last()
        }
        .sortedByDescending { it.pointsByErrorClassic } // Optional: Direkt nach Punkten sortieren
}
// Deine Platzhalter-Funktion
fun calculateGenericPoints(score: PlayerScoreEntry): Pair<Int,Int> {
    val actualAverage = if (score.sipCount > 0) score.totalErrorClassic.toDouble() / score.sipCount else 0.0
    val errorpoints = when {
        actualAverage <4.0 -> 3
        actualAverage <=6.0 -> 2
        actualAverage <=10.0 -> 1
        actualAverage <=20.0 -> 0
        actualAverage <=30.0 -> -1
        else -> -2
    }

    val actualAverageWithoutExer = if (score.sipCountWithoutExer > 0) score.totalErrorWithoutExer.toDouble() / score.sipCountWithoutExer else 0.0
    val errorpointsWithoutExer = when {
        actualAverageWithoutExer <4.0 -> 3
        actualAverageWithoutExer <=6.0 -> 2
        actualAverageWithoutExer <=10.0 -> 1
        actualAverageWithoutExer <=20.0 -> 0
        actualAverageWithoutExer <=30.0 -> -1
        else -> -2
    }

    val classicPoints=(score.playerCount-score.classicPosition)-(score.playerCount/2)+1+errorpoints
    val exxerPoints=(score.playerCount-score.withoutExerPosition)-(score.playerCount/2)+1+errorpointsWithoutExer
    return Pair(classicPoints,exxerPoints)
}

