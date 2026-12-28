package com.example.shopvisittracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.work.WorkManager
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.shopvisittracker.data.Visit
import com.example.shopvisittracker.data.VisitDatabase
import com.example.shopvisittracker.data.VisitRepository
import com.example.shopvisittracker.sync.VisitSyncScheduler
import com.example.shopvisittracker.sync.SYNCING_VISIT_ID
import com.example.shopvisittracker.ui.theme.ShopVisitTrackerTheme
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { ShopVisitTrackerTheme { VisitTrackerApp() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VisitTrackerApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val repository = remember { VisitRepository(VisitDatabase.getInstance(context).visitDao()) }
    val visits by repository.observeTodayVisits().collectAsState(initial = emptyList())
    val workInfos by WorkManager.getInstance(context)
        .getWorkInfosForUniqueWorkFlow("sync-shop-visits")
        .collectAsState(initial = emptyList())
    val syncingVisitId = workInfos.firstOrNull { it.state == androidx.work.WorkInfo.State.RUNNING }
        ?.progress?.getLong(SYNCING_VISIT_ID, -1L) ?: -1L
    val scope = rememberCoroutineScope()
    var showingAddVisit by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { VisitSyncScheduler.enqueue(context) }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandMark()
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("FieldNotes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("SHOP VISIT TRACKER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                navigationIcon = {
                    if (showingAddVisit) TextButton(onClick = { showingAddVisit = false }) { Text("‹  Back") }
                },
                actions = {
                    if (!showingAddVisit) TextButton(onClick = { showingAddVisit = true }) { Text("＋ Add") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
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
            TodayVisitsScreen(visits, syncingVisitId, Modifier.padding(padding), onAddVisit = { showingAddVisit = true })
        }
    }
}

@Composable
private fun BrandMark() {
    Box(
        modifier = Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) { Text("S", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold) }
}

@Composable
private fun TodayVisitsScreen(visits: List<Visit>, syncingVisitId: Long, modifier: Modifier = Modifier, onAddVisit: () -> Unit) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("TODAY", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text("Good work out there.", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Keep your shop visits organized and up to date.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Total visits", visits.size.toString(), "◉", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                StatCard("Synced", visits.count { it.isSynced }.toString(), "✓", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                StatCard("Pending", visits.count { !it.isSynced && it.id != syncingVisitId }.toString(), "↻", MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Today's route", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${visits.size} ${if (visits.size == 1) "visit" else "visits"} logged", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                    Text("LOCAL", modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (visits.isEmpty()) {
            item { EmptyVisitsCard(onAddVisit) }
        } else {
            items(visits, key = { it.id }) { visit -> VisitCard(visit, isSyncing = visit.id == syncingVisitId) }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, symbol: String, accent: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(accent.copy(alpha = 0.10f)), contentAlignment = Alignment.Center) {
                Text(symbol, color = accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun VisitCard(visit: Visit, isSyncing: Boolean) {
    val statusColor = if (visit.isSynced) MaterialTheme.colorScheme.primary else if (isSyncing) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                        Text("⌂", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.width(11.dp))
                    Column {
                        Text(visit.shopName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(visit.outcome, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Surface(shape = CircleShape, color = statusColor.copy(alpha = 0.10f)) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (visit.isSynced) "✓" else "↻", color = statusColor, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(5.dp))
                        Text(if (visit.isSynced) "Synced" else if (isSyncing) "Syncing" else "Pending", color = statusColor, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            if (visit.note.isNotBlank()) {
                Text(visit.note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("◷  ${DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(visit.visitedAt))}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EmptyVisitsCard(onAddVisit: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 30.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(58.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                Text("⌂", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.headlineSmall)
            }
            Text("A fresh day, a fresh route", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Your visits will appear here. Add your first shop visit to get started.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onAddVisit, shape = RoundedCornerShape(15.dp)) { Text("＋  Add your first visit") }
        }
    }
}

@Composable
private fun AddVisitScreen(modifier: Modifier = Modifier, onSave: (shopName: String, outcome: String, note: String) -> Unit) {
    var shopName by remember { mutableStateOf("") }
    var outcome by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val canSave = shopName.isNotBlank() && outcome.isNotBlank()

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(17.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("NEW VISIT", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text("Capture the details.", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("A quick note now makes follow-ups easier later.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        FormSection(title = "SHOP DETAILS", subtitle = "Where did you stop?") {
            ModernField(value = shopName, onValueChange = { shopName = it }, label = "Shop name", placeholder = "Enter shop or customer name", singleLine = true)
        }
        FormSection(title = "VISIT OUTCOME", subtitle = "What happened during the visit?") {
            ModernField(value = outcome, onValueChange = { outcome = it }, label = "Outcome", placeholder = "e.g. Order placed", singleLine = true)
        }
        FormSection(title = "FOLLOW-UP NOTES", subtitle = "Add useful context for later.") {
            ModernField(value = note, onValueChange = { note = it }, label = "Note (optional)", placeholder = "What should you remember?", singleLine = false)
        }
        Button(
            onClick = { onSave(shopName, outcome, note) },
            enabled = canSave,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(17.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) { Text("Save visit   →", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
        Text("Saved on this device first, then synced when online.", modifier = Modifier.align(Alignment.CenterHorizontally), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun FormSection(title: String, subtitle: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}

@Composable
private fun ModernField(value: String, onValueChange: (String) -> Unit, label: String, placeholder: String, singleLine: Boolean) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 4,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
        )
    )
}
