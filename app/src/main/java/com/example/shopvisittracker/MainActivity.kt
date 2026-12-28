package com.example.shopvisittracker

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.shopvisittracker.data.Visit
import com.example.shopvisittracker.data.VisitDatabase
import com.example.shopvisittracker.data.VisitRepository
import com.example.shopvisittracker.sync.VisitSyncScheduler
import com.example.shopvisittracker.ui.theme.ShopVisitTrackerTheme
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShopVisitTrackerTheme {
                VisitTrackerApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VisitTrackerApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val repository = remember {
        VisitRepository(VisitDatabase.getInstance(context).visitDao())
    }
    val visits by repository.observeTodayVisits().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var showingAddVisit by remember { mutableStateOf(false) }

    // Also check for visits left pending if the app was closed before sync finished.
    androidx.compose.runtime.LaunchedEffect(Unit) {
        VisitSyncScheduler.enqueue(context)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (showingAddVisit) "Add visit" else "Today's visits") },
                navigationIcon = {
                    if (showingAddVisit) {
                        TextButton(onClick = { showingAddVisit = false }) { Text("Back") }
                    }
                },
                actions = {
                    if (!showingAddVisit) {
                        TextButton(onClick = { showingAddVisit = true }) { Text("Add visit") }
                    }
                }
            )
        }
    ) { padding ->
        if (showingAddVisit) {
            AddVisitScreen(
                modifier = Modifier.padding(padding),
                onSave = { shopName, outcome, note ->
                    scope.launch {
                        repository.addVisit(shopName, outcome, note)
                        VisitSyncScheduler.enqueue(context)
                        showingAddVisit = false
                    }
                }
            )
        } else {
            TodayVisitsScreen(visits = visits, modifier = Modifier.padding(padding))
        }
    }
}

@Composable
private fun TodayVisitsScreen(visits: List<Visit>, modifier: Modifier = Modifier) {
    if (visits.isEmpty()) {
        Column(modifier = modifier.fillMaxSize().padding(24.dp)) {
            Text("No visits recorded today.")
            Text("Add a visit when you meet with a shop.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }
            items(visits, key = { it.id }) { visit -> VisitCard(visit) }
            item { Spacer(Modifier.height(4.dp)) }
        }
    }
}

@Composable
private fun VisitCard(visit: Visit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(visit.shopName, style = MaterialTheme.typography.titleMedium)
                Text(
                    if (visit.isSynced) "Synced" else "Pending",
                    color = if (visit.isSynced) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                )
            }
            Text("Outcome: ${visit.outcome}")
            if (visit.note.isNotBlank()) Text(visit.note)
            Text(
                DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(visit.visitedAt)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AddVisitScreen(
    modifier: Modifier = Modifier,
    onSave: (shopName: String, outcome: String, note: String) -> Unit
) {
    var shopName by remember { mutableStateOf("") }
    var outcome by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val canSave = shopName.isNotBlank() && outcome.isNotBlank()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Record a shop visit", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = shopName,
            onValueChange = { shopName = it },
            label = { Text("Shop name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = outcome,
            onValueChange = { outcome = it },
            label = { Text("Outcome (for example, Order placed)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Note (optional)") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3
        )
        Button(
            onClick = { onSave(shopName, outcome, note) },
            enabled = canSave,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save visit")
        }
    }
}
