package com.example.doga

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                MainScreen()
            }
        }
    }
}

@Composable
fun MainScreen() {
    val context = LocalContext.current
    val db = remember { ParkingDatabaseHelper(context.applicationContext) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var activeParkings by remember { mutableStateOf(db.getActiveParkings()) }
    var historyParkings by remember { mutableStateOf(db.getHistoryParkings()) }
    var totalRevenue by remember { mutableIntStateOf(db.getTotalRevenue()) }
    var currentHourlyRate by remember { mutableIntStateOf(FeePreferences.getHourlyRate(context)) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun refreshData() {
        activeParkings = db.getActiveParkings()
        historyParkings = db.getHistoryParkings()
        totalRevenue = db.getTotalRevenue()
        currentHourlyRate = FeePreferences.getHourlyRate(context)
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Parkoló") },
                    icon = { Icon(Icons.Default.DirectionsCar, contentDescription = "Parkoló") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = {
                        selectedTab = 1
                        refreshData()
                    },
                    text = { Text("Előzmények") },
                    icon = { Icon(Icons.Default.History, contentDescription = "Előzmények") }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Beállítások") },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Beállítások") }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            when (selectedTab) {
                0 -> ActiveParkingsTab(
                    db = db,
                    activeParkings = activeParkings,
                    onDataChanged = { refreshData() },
                    onShowSnackbar = { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                )
                1 -> HistoryTab(
                    historyParkings = historyParkings,
                    totalRevenue = totalRevenue,
                    onDeleteHistoryItem = { id ->
                        db.deleteHistoryItem(id)
                        refreshData()
                        scope.launch { snackbarHostState.showSnackbar("Bejegyzés törölve.") }
                    }
                )
                2 -> SettingsTab(
                    currentHourlyRate = currentHourlyRate,
                    onRateSaved = { newRate ->
                        FeePreferences.setHourlyRate(context, newRate)
                        refreshData()
                        scope.launch {
                            snackbarHostState.showSnackbar("Új óradíj elmentve: $newRate Ft/óra")
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun ActiveParkingsTab(
    db: ParkingDatabaseHelper,
    activeParkings: List<Parking>,
    onDataChanged: () -> Unit,
    onShowSnackbar: (String) -> Unit
) {
    val context = LocalContext.current
    var plateInput by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }

    val maxCapacity = 10
    val currentCount = activeParkings.size
    val isFull = currentCount >= maxCapacity

    val filteredParkings = remember(activeParkings, searchQuery) {
        if (searchQuery.isBlank()) {
            activeParkings
        } else {
            activeParkings.filter { it.plate.contains(searchQuery.trim(), ignoreCase = true) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (isFull) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Parkoló foglaltság",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isFull) "TELTHÁZ ($currentCount/$maxCapacity)" else "$currentCount / $maxCapacity autó",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isFull) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                LinearProgressIndicator(
                    progress = { currentCount / maxCapacity.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = if (isFull) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))


        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Autó beléptetése (Behajtás)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = plateInput,
                    onValueChange = { plateInput = it.uppercase() },
                    label = { Text("Autó rendszáma (pl. ABC-123)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        val trimmedPlate = plateInput.trim()
                        when {
                            trimmedPlate.isBlank() -> {
                                onShowSnackbar("Kérjük, adja meg a rendszámot!")
                            }
                            isFull -> {
                                onShowSnackbar("A parkoló megtelt! (Maximum 10 autó)")
                            }
                            db.isPlateCurrentlyParked(trimmedPlate) -> {
                                onShowSnackbar("Hiba: Ez a rendszám ($trimmedPlate) már parkol!")
                            }
                            else -> {
                                val now = System.currentTimeMillis()
                                db.addParking(trimmedPlate, now)
                                plateInput = ""
                                onDataChanged()
                                onShowSnackbar("Autó ($trimmedPlate) sikeresen beléptetve!")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Behajtás")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))


        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Keresés rendszám alapján...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Keresés") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Aktuálisan parkoló autók (${filteredParkings.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (filteredParkings.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Text(
                    text = if (searchQuery.isNotBlank()) "Nincs a keresésnek megfelelő aktív autó." else "Jelenleg nem parkol autó a parkolóházban.",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredParkings, key = { it.id }) { parking ->
                    ActiveParkingItem(
                        parking = parking,
                        onDepart = {
                            val departureTime = System.currentTimeMillis()
                            val hourlyRate = FeePreferences.getHourlyRate(context)
                            val durationMillis = (departureTime - parking.arrivalTime).coerceAtLeast(0)
                            val fee = TimeUtils.calculateFee(parking.arrivalTime, departureTime, hourlyRate)

                            db.departCar(parking.id, departureTime, fee)
                            onDataChanged()

                            val intent = Intent(context, ReceiptActivity::class.java).apply {
                                putExtra(ReceiptActivity.EXTRA_PLATE, parking.plate)
                                putExtra(ReceiptActivity.EXTRA_ARRIVAL_TIME, parking.arrivalTime)
                                putExtra(ReceiptActivity.EXTRA_DEPARTURE_TIME, departureTime)
                                putExtra(ReceiptActivity.EXTRA_FEE, fee)
                                putExtra(ReceiptActivity.EXTRA_DURATION_MILLIS, durationMillis)
                            }
                            context.startActivity(intent)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ActiveParkingItem(
    parking: Parking,
    onDepart: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = parking.plate,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Érkezés: ${TimeUtils.formatTimeHHmm(parking.arrivalTime)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = onDepart,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Távozás")
            }
        }
    }
}

@Composable
fun HistoryTab(
    historyParkings: List<Parking>,
    totalRevenue: Int,
    onDeleteHistoryItem: (Long) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Összes bevétel",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = "$totalRevenue Ft",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Távozott autók előzményei (${historyParkings.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (historyParkings.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Text(
                    text = "Még nincsenek korábbi parkolási előzmények.",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(historyParkings, key = { it.id }) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.plate,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Érkezett: ${TimeUtils.formatDateTime(item.arrivalTime)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "Távozott: ${item.departureTime?.let { TimeUtils.formatDateTime(it) } ?: "-"}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Fizetve: ${item.fee ?: 0} Ft",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }


                            IconButton(onClick = { onDeleteHistoryItem(item.id) }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Törlés",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsTab(
    currentHourlyRate: Int,
    onRateSaved: (Int) -> Unit
) {
    var rateInput by remember(currentHourlyRate) { mutableStateOf(currentHourlyRate.toString()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Parkolási óradíj beállítása",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Jelenlegi óradíj: $currentHourlyRate Ft/óra",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = rateInput,
                    onValueChange = {
                        rateInput = it
                        errorMessage = null
                    },
                    label = { Text("Új óradíj (Ft/óra)") },
                    singleLine = true,
                    isError = errorMessage != null,
                    supportingText = {
                        errorMessage?.let { msg ->
                            Text(text = msg, color = MaterialTheme.colorScheme.error)
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        val parsed = rateInput.toIntOrNull()
                        if (parsed == null || parsed <= 0) {
                            errorMessage = "Kérjük, pozitív egész számot adjon meg!"
                        } else {
                            onRateSaved(parsed)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Óradíj mentése")
                }
            }
        }
    }
}
