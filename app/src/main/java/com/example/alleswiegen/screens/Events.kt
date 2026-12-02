package com.example.alleswiegen.screens

import com.example.alleswiegen.GameMode
import android.content.res.Configuration
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Games
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.foundation.clickable
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.modifier.modifierLocalConsumer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.example.alleswiegen.GameUiState
import com.example.alleswiegen.GameViewModel
import com.example.alleswiegen.PlayerRank
import com.example.alleswiegen.PlayerScoreEntry
import com.example.alleswiegen.Screen
import com.example.alleswiegen.components.AdvancedPlayerChart
import com.example.alleswiegen.components.EventData
import com.example.alleswiegen.components.EventEditDialog
import com.example.alleswiegen.components.getFinalPlayerRanks
import com.example.alleswiegen.components.transformScoresToPlayerRanks
enum class Methoden(val displayName: String, val explanation: String,val yAxis: String) {
    KLASSISCH("Punkte-Wertung", "Berechnung basierend auf Platzierung und durchschnittlichem Fehler.","Punkte"),
    EXXEN("Punkte-Wertung ohne Bagel-Strafe", "Berechnung wie Punkte-Wertung, aber ohne den Fehler der Bagel-Strafe.","Punkte"),
    DURSCHNITTLICHER_FEHLER("Durchschnittlicher Fehler", "Der durchschnittliche Fehler über alle Spiele in Gramm (inklusive Bagel-Strafe).","g"),
    DURCHSCHNITT_OHNE_STRAFE("Durchschnittlicher Fehler ohne Bagel-Strafe", "Der durchschnittliche Fehler über alle Spiele in Gramm (exklusive Bagel-Strafe).","g"),
    BAGEL("Bagelquote", "Durchschnittliche Bagels (0g Fehler) pro Spiel.","Bagel pro Spiel"),
    BAGEL_GESAMT("Gesamte Bagels", "Aufsummierte Anzahl aller erreichten Bagels.","Bagel"),
    STRAFSCHLUCK_MAGNET("Strafschluck-Magnet", "Wer musste die meisten Straf-Bagels trinken?","Straf-Bagel"),
    EWIGER_SIEGER("Ewiger Sieger", "Wer ist am häufigsten Erster geworden?","Siege")
    ;


    // Hilfsfunktion, um eine Liste für das Dropdown zu bekommen
    companion object {
        fun getDisplayNames() = entries.map { it.displayName }
    }
}




@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Events(
    viewModel: GameViewModel,
    uiState: GameUiState,
    onNewEvent: () -> Unit = {}
) {

    BackHandler {
        viewModel.navigateTo(Screen.SETUP)
    }

    // UI State for dropdowns and toggles
    var expandedEvent by remember { mutableStateOf(false) }


    var expandedRating by remember { mutableStateOf(false) }
    var expandedGameMode by remember { mutableStateOf(false) }
    var isGraphFullscreen by rememberSaveable { mutableStateOf(false) }
    var selectedRatingMethod by rememberSaveable { mutableStateOf(Methoden.KLASSISCH.displayName) }
    var selectedGameMode by rememberSaveable { mutableStateOf(GameMode.Normal.displayName)}
    var showDialog by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<EventData?>(null) }
    val allEvents by viewModel.allEvents.collectAsState(initial = emptyList())
    var selectedEvent by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    var scannedText by remember { mutableStateOf<String?>(null) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    var selectedPlayersList by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val selectedPlayers = selectedPlayersList.toSet()

    val scannerOptions = remember {
        com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(com.google.mlkit.vision.barcode.common.Barcode.FORMAT_QR_CODE)
            .enableAutoZoom()
            .build()
    }

    // 2. Logik für den Scanner-Aufruf
    fun startScanner() {
        try {
            val scanner = com.google.mlkit.vision.codescanner.GmsBarcodeScanning.getClient(context, scannerOptions)
            scanner.startScan()
                .addOnSuccessListener { barcode ->
                    val rawValue: String? = barcode.rawValue
                    if (rawValue != null) {
                        // Hier wird noch nichts verarbeitet, nur gespeichert
                        scannedText = rawValue
                        showConfirmDialog = true
                    }
                }
                .addOnFailureListener { e ->
                    if (e is com.google.android.gms.common.api.ApiException && e.statusCode == 17) {
                        // Canceled by User
                    } else {
                        Toast.makeText(context, "Fehler beim Scannen: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
                .addOnCompleteListener {
                    showQrDialog = false
                }
        } catch (e: Exception) {
            Toast.makeText(context, "QR-Scanner auf diesem Gerät nicht verfügbar: ${e.message}", Toast.LENGTH_SHORT).show()
            showQrDialog = false
        }
    }


    // Sobald allEvents geladen wurde, setzen wir den Default-Wert
    LaunchedEffect(allEvents) {
        if (selectedEvent.isEmpty() && allEvents.isNotEmpty()) {
            selectedEvent = allEvents.first().name
        }
    }

    val currentEvent = allEvents.find { it.name == selectedEvent }

    // Update Filter when Event changes
    LaunchedEffect(currentEvent) {
        viewModel.setTimeFilterwithDates(
            currentEvent?.startTimestamp ?: 0,
            currentEvent?.endTimestamp ?: Long.MAX_VALUE
        )
    }

    val graphList = transformScoresToPlayerRanks(viewModel, gameMode = selectedGameMode)//Berechent den Zeitlichen Verlauf aller Punkte
    val finalResult = getFinalPlayerRanks(graphList)//Nimmt jeweils nur den letzten WErt um den Endstand zu haben
    println(currentEvent)
    // State for Ranking vs Graph (0 = Ranking, 1 = Graph)
    var selectedViewIndex by rememberSaveable { mutableIntStateOf(0) }
    val viewOptions = listOf("Ranking", "Graph")
    
    val filteredGraphList = if (selectedPlayers.isEmpty()) {
        graphList
    } else {
        graphList.filter { it.name in selectedPlayers }
    }
    
    if (showDialog) {
        EventEditDialog(
            initialEvent = editingEvent ?: EventData(),
            onDismiss = {
                showDialog = false
                editingEvent = null
            },
            onConfirm = { updatedEvent ->
                val adjustedEvent = updatedEvent.copy(
                    endDate = updatedEvent.endDate?.let { millis ->
                        // Adds 23 hours, 59 minutes, 59 seconds and 999ms
                        millis + (24 * 60 * 60 * 1000) - 1
                    }
                )
                viewModel.saveEventWithLong(adjustedEvent)

                showDialog = false
                editingEvent = null
            }
        )
    }
    if (isLandscape){
   
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val methodObj = Methoden.entries.find { it.displayName == selectedRatingMethod }
                AdvancedPlayerChart(filteredGraphList, selectedRatingMethod, methodObj?.yAxis ?: selectedRatingMethod)
            }
   
        
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text("Events & Statistik") },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = {viewModel.navigateTo(Screen.SETUP)}) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                },
                actions = {
                    IconButton(onClick =
                        {

                        if (selectedEvent!="All Time"){
                            val currentEventObject = allEvents.find { it.name == selectedEvent }

                            editingEvent = EventData(
                                name = selectedEvent,
                                // Convert back from your relative Int storage to Long milliseconds for the picker
                                startDate = currentEventObject?.startTimestamp,
                                endDate = currentEventObject?.endTimestamp?.let { it - ((24 * 60 * 60 * 1000) - 1) }
                            )



                            showDialog=true
                        }
                        else{
                            Toast.makeText(context, "Dieses Event kann nicht bearbeitet werden.", Toast.LENGTH_SHORT).show()
                        }


                    })
                     {
                        Icon(Icons.Default.Edit, contentDescription = "Event Bearbeiten")
                    }
                }
            )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // --- Dropdown Selectors ---
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Event Selection
                ExposedDropdownMenuBox(
                    expanded = expandedEvent,
                    onExpandedChange = { expandedEvent = !expandedEvent },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedEvent,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Event") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedEvent) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, true).fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expandedEvent,
                        onDismissRequest = { expandedEvent = false }) {
                        allEvents.forEach { event ->
                            DropdownMenuItem(
                                text = { Text(event.name) },
                                onClick = {
                                    selectedEvent = event.name
                                    expandedEvent = false
                                }
                            )
                        }
                    }
                }
                //GameMode Selection
                ExposedDropdownMenuBox(
                    expanded = expandedGameMode,
                    onExpandedChange = { expandedGameMode = !expandedGameMode },
                    modifier = Modifier.fillMaxWidth()

                ) {
                    OutlinedTextField(
                        value = selectedGameMode,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("GameMode") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedGameMode) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, true).fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expandedGameMode,
                        onDismissRequest = { expandedGameMode = false }) {
                        GameMode.getDisplayNames().forEach { mode ->
                            DropdownMenuItem(
                                text = { Text(mode) },
                                onClick = {
                                    selectedGameMode = mode
                                    expandedGameMode= false
                                }
                            )
                        }
                    }
                }
            }
                // Rating Method Selection
                ExposedDropdownMenuBox(
                    expanded = expandedRating,
                    onExpandedChange = { expandedRating = !expandedRating },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedRatingMethod,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Bewertung") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedRating) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, true).fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expandedRating,
                        onDismissRequest = { expandedRating = false }) {
                        Methoden.getDisplayNames().forEach { method ->
                            DropdownMenuItem(
                                text = { Text(method) },
                                onClick = {
                                    selectedRatingMethod = method
                                    expandedRating = false
                                }
                            )
                        }
                    }
                }
                
                val currentMethod = Methoden.entries.find { it.displayName == selectedRatingMethod }
                if (currentMethod != null) {
                    Text(
                        text = currentMethod.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 8.dp)
                    )
                }


            // --- View Toggle (Ranking vs Graph) ---
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                viewOptions.forEachIndexed { index, label ->
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = viewOptions.size
                        ),
                        onClick = { selectedViewIndex = index },
                        selected = index == selectedViewIndex
                    ) {
                        Text(label)
                    }
                }
            }

            // --- Content Area ---
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(400.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium
            ) {
                if (selectedViewIndex == 0) {
                    // Ranking List
                    LazyColumn(
                        contentPadding = PaddingValues(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val sortedResult = when (selectedRatingMethod) {
                            Methoden.KLASSISCH.displayName -> finalResult.sortedByDescending { it.pointsByErrorClassic }
                            Methoden.EXXEN.displayName -> finalResult.sortedByDescending { it.pointsByErrorNoExxer }
                            Methoden.BAGEL.displayName -> finalResult.sortedByDescending { it.bagelRate }
                            Methoden.DURSCHNITTLICHER_FEHLER.displayName -> finalResult.sortedBy { it.averageError }
                            Methoden.BAGEL_GESAMT.displayName -> finalResult.sortedByDescending { it.bagels }
                            Methoden.STRAFSCHLUCK_MAGNET.displayName -> finalResult.sortedByDescending { it.strafschluecke }
                            Methoden.EWIGER_SIEGER.displayName -> finalResult.sortedByDescending { it.wins }
                            Methoden.DURCHSCHNITT_OHNE_STRAFE.displayName -> finalResult.sortedBy { it.averageErrorWithoutExer }
                            else -> finalResult.sortedByDescending { it.pointsByErrorClassic }
                        }
                        
                        itemsIndexed(sortedResult) { index, score ->
                            RankingItem(
                                rank = index + 1,
                                score = score,
                                method = selectedRatingMethod,
                                isSelected = selectedPlayers.contains(score.name),
                                onClick = {
                                    selectedPlayersList = if (selectedPlayersList.contains(score.name)) {
                                        selectedPlayersList - score.name
                                    } else {
                                        selectedPlayersList + score.name
                                    }
                                }
                            )
                        }
                    }
                } else {
                    // Graph Placeholder
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable { isGraphFullscreen = true },
                        contentAlignment = Alignment.Center
                    ) {
                        val methodObj = Methoden.entries.find { it.displayName == selectedRatingMethod }
                        AdvancedPlayerChart(filteredGraphList, selectedRatingMethod, methodObj?.yAxis ?: selectedRatingMethod)
                    }
                }
            }

            // --- Footer Buttons ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        editingEvent = null // New event
                        showDialog = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Neu", maxLines = 1)
                }
                Button(
                    onClick = {
                        showQrDialog = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Icon(Icons.Default.QrCode, contentDescription = "QR Code", modifier = Modifier.size(24.dp))
                }
                Button(
                    onClick = {
                        viewModel.navigateTo(Screen.ALL_EVENTS)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.Default.Games, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Spiele", maxLines = 1)
                }
            }

        }
    }
}
    if (isGraphFullscreen && !isLandscape) {
        Dialog(
            onDismissRequest = { isGraphFullscreen = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = true,
                dismissOnClickOutside = true
            )
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                color = MaterialTheme.colorScheme.background,
                shape = MaterialTheme.shapes.large
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = { isGraphFullscreen = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Schließen")
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f)
                            .padding(bottom = 16.dp, start = 8.dp, end = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val methodObj = Methoden.entries.find { it.displayName == selectedRatingMethod }
                        AdvancedPlayerChart(filteredGraphList, selectedRatingMethod, methodObj?.yAxis ?: selectedRatingMethod)
                    }
                }
            }
        }
    }

    if (showQrDialog) {
        LaunchedEffect(Unit) {
            startScanner()
        }
    }
    if (showConfirmDialog && scannedText != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {
                showConfirmDialog = false
                scannedText = null
            },
            title = { Text("QR-Code Inhalt prüfen") },
            text = {
                Column {
                    Text("Möchtest du folgende Daten importieren?")
                    Spacer(modifier = Modifier.height(8.dp))
                    // Zeigt den rohen Inhalt des QR-Codes an
                    Text(
                        text = scannedText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        // Erst hier wird die ViewModel-Logik aufgerufen
                        val qrResult = viewModel.importCsvData(scannedText!!)

                        // qrResult (String vom ViewModel) als Toast anzeigen
                        Toast.makeText(context, qrResult, Toast.LENGTH_LONG).show()


                        showConfirmDialog = false
                        scannedText = null
                    }
                ) {
                    Text("Ja, Importieren")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        showConfirmDialog = false
                        scannedText = null
                    }
                ) {
                    Text("Abbrechen")
                }
            }
        )
    }
}

@Composable
fun RankingItem(
    rank: Int, 
    score: PlayerRank,
    method: String,
    isSelected: Boolean = false,
    onClick: () -> Unit = {}
) {
    val cardColors = if (isSelected) {
        androidx.compose.material3.CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    } else {
        androidx.compose.material3.CardDefaults.elevatedCardColors()
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        colors = cardColors
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "$rank. ${score.name}", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.width(8.dp))
            val infoText = when (method){
                   Methoden.KLASSISCH.displayName -> "Klassische Punkte ${score.pointsByErrorClassic}"
                Methoden.EXXEN.displayName -> "Punkte ohne Fehler durch Bagel ${score.pointsByErrorNoExxer} "
                Methoden.BAGEL.displayName ->" ${"%.1f".format(score.bagelRate)} pro Spiel | Gesamt: ${score.bagels}"
                  Methoden.DURSCHNITTLICHER_FEHLER.displayName ->  "Fehler ${"%.1f".format(score.averageError)}g"
                  Methoden.BAGEL_GESAMT.displayName -> "Gesamte Bagels: ${score.bagels}"
                  Methoden.STRAFSCHLUCK_MAGNET.displayName -> "Straf-Bagel getrunken: ${score.strafschluecke}"
                  Methoden.EWIGER_SIEGER.displayName -> "Erster Platz: ${score.wins}x"
                  Methoden.DURCHSCHNITT_OHNE_STRAFE.displayName -> "Fehler (ohne Strafe): ${"%.1f".format(score.averageErrorWithoutExer)}g"
                else -> "Klassische Punkte ${score.pointsByErrorClassic}"
                }



            Text(
                text = infoText,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

