package com.orchardmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = OrchardDatabase.get(this).dao()
        setContent { MaterialTheme(colorScheme = lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF2E7D32))) {
            OrchardApp(dao)
        } }
    }
}

class OrchardViewModel(private val dao: OrchardDao) : ViewModel() {
    val trees = dao.trees().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val harvests = dao.harvests().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val losses = dao.losses().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun addTree(t: TreeRecord) = viewModelScope.launch {
        val rawBlock = t.blockName.trim()
        val digits = Regex("\\d+").find(rawBlock)?.value?.toIntOrNull()
        val blockCode = if (digits != null) "B%02d".format(digits) else
            rawBlock.uppercase().replace(Regex("[^A-Z0-9]"), "").ifBlank { "B01" }
        val blockLabel = if (digits != null) "Block %02d".format(digits) else rawBlock
        val nextNumber = dao.countTreesInBlock(blockLabel) + 1
        val generatedId = "$blockCode-T%03d".format(nextNumber)
        dao.addTree(t.copy(treeCode = generatedId, blockName = blockLabel))
    }
    fun addHarvest(h: HarvestRecord) = viewModelScope.launch { dao.addHarvest(h) }
    fun addLoss(l: LossRecord) = viewModelScope.launch { dao.addLoss(l) }
}
class OrchardVmFactory(private val dao: OrchardDao) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = OrchardViewModel(dao) as T
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrchardApp(dao: OrchardDao) {
    val vm: OrchardViewModel = viewModel(factory = OrchardVmFactory(dao))
    val trees by vm.trees.collectAsState()
    val harvests by vm.harvests.collectAsState()
    val losses by vm.losses.collectAsState()
    var tab by remember { mutableStateOf("Dashboard") }
    var showTree by remember { mutableStateOf(false) }
    var showHarvest by remember { mutableStateOf(false) }
    var showLoss by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Orchard Manager") }, actions = {
            Text("OFFLINE", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(end = 16.dp))
        }) },
        bottomBar = {
            NavigationBar {
                listOf("Dashboard", "Trees", "Harvest", "Losses").forEach { item ->
                    NavigationBarItem(selected = tab == item, onClick = { tab = item },
                        icon = { Icon(when(item) { "Trees" -> Icons.Default.Forest; "Harvest" -> Icons.Default.Agriculture; "Losses" -> Icons.Default.Warning; else -> Icons.Default.Dashboard }, contentDescription = item) },
                        label = { Text(item) })
                }
            }
        },
        floatingActionButton = {
            when(tab) {
                "Trees" -> FloatingActionButton(onClick = { showTree = true }) { Icon(Icons.Default.Add, "Add tree") }
                "Harvest" -> FloatingActionButton(onClick = { showHarvest = true }) { Icon(Icons.Default.Add, "Add harvest") }
                "Losses" -> FloatingActionButton(onClick = { showLoss = true }) { Icon(Icons.Default.Add, "Add loss") }
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad).padding(16.dp).fillMaxSize()) {
            when(tab) {
                "Dashboard" -> Dashboard(trees, harvests, losses)
                "Trees" -> TreeList(trees)
                "Harvest" -> RecordList("Harvest records", harvests.map { "${it.harvestDate} • ${it.treeCode} • ${it.quantityKg} kg • ${it.grade}" })
                "Losses" -> RecordList("Loss records", losses.map { "${it.lossDate} • ${it.treeCode} • ${it.quantityKg} kg • ${it.reason}" })
            }
        }
    }
    if(showTree) EntryDialog("Add tree", listOf("Block number or name (e.g. 1)","Species","Variety","Status (Healthy / Weak / Diseased / Dead / Missing / Replaced)","Planting year","Latitude","Longitude","Notes")) { v ->
        vm.addTree(TreeRecord(treeCode="", blockName=v[0], species=v[1], variety=v[2], status=v[3].ifBlank { "Healthy" },
            plantedYear=v[4].toIntOrNull(), latitude=v[5].toDoubleOrNull(), longitude=v[6].toDoubleOrNull(), notes=v[7]))
        showTree = false
    } { showTree = false }
    if(showHarvest) EntryDialog("Add harvest", listOf("Tree ID","Quantity kg","Grade","Price per kg","Notes")) { v ->
        vm.addHarvest(HarvestRecord(treeCode=v[0], harvestDate=LocalDate.now().toString(), quantityKg=v[1].toDoubleOrNull() ?: 0.0,
            grade=v[2], salePricePerKg=v[3].toDoubleOrNull() ?: 0.0, notes=v[4]))
        showHarvest = false
    } { showHarvest = false }
    if(showLoss) EntryDialog("Record loss", listOf("Tree ID","Quantity kg","Reason","Notes")) { v ->
        vm.addLoss(LossRecord(treeCode=v[0], lossDate=LocalDate.now().toString(), quantityKg=v[1].toDoubleOrNull() ?: 0.0,
            reason=v[2], notes=v[3]))
        showLoss = false
    } { showLoss = false }
}

@Composable
fun Dashboard(trees: List<TreeRecord>, harvests: List<HarvestRecord>, losses: List<LossRecord>) {
    val healthy = trees.count { it.status.equals("Healthy", true) }
    val weak = trees.count { it.status.contains("weak", true) || it.status.contains("disease", true) }
    val dead = trees.count { it.status.contains("dead", true) || it.status.contains("missing", true) }
    val produced = harvests.sumOf { it.quantityKg }
    val lost = losses.sumOf { it.quantityKg }
    Text("Your orchard at a glance", style = MaterialTheme.typography.titleLarge)
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Metric("Total trees", trees.size.toString(), Modifier.weight(1f))
        Metric("Healthy", healthy.toString(), Modifier.weight(1f))
    }
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Metric("Weak / diseased", weak.toString(), Modifier.weight(1f))
        Metric("Dead / missing", dead.toString(), Modifier.weight(1f))
    }
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Metric("Harvest", "%.1f kg".format(produced), Modifier.weight(1f))
        Metric("Recorded loss", "%.1f kg".format(lost), Modifier.weight(1f))
    }
    Spacer(Modifier.height(16.dp))
    Text("Quick start", style = MaterialTheme.typography.titleMedium)
    Text("1. Add orchard blocks and tree IDs in Trees.\n2. Record tree status during inspections.\n3. Add harvest quantities against each tree.\n4. Record fallen, damaged or rejected produce under Losses.", style = MaterialTheme.typography.bodyMedium)
    Spacer(Modifier.height(12.dp))
    Text("All records are stored locally on this device. Cloud sync and report export are not yet configured.", style = MaterialTheme.typography.bodySmall)
}
@Composable
fun Metric(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) { Column(Modifier.padding(14.dp)) { Text(value, style = MaterialTheme.typography.headlineSmall); Text(label, style = MaterialTheme.typography.labelMedium) } }
}
@Composable
fun TreeList(trees: List<TreeRecord>) {
    if(trees.isEmpty()) Text("No trees added yet. Tap + to add your first tree.")
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(trees) { t -> Card {
            Column(Modifier.padding(12.dp)) {
                Text("${t.treeCode} • ${t.species} ${t.variety}", style = MaterialTheme.typography.titleMedium)
                Text("Block: ${t.blockName} | Status: ${t.status}")
                Text("Permanent tree ID: ${t.treeCode}", style = MaterialTheme.typography.labelSmall)
                Text("GPS: ${t.latitude ?: "—"}, ${t.longitude ?: "—"}")
                if(t.notes.isNotBlank()) Text(t.notes)
            }
        } }
    }
}
@Composable
fun RecordList(title: String, rows: List<String>) {
    Text(title, style = MaterialTheme.typography.titleLarge)
    Spacer(Modifier.height(8.dp))
    if(rows.isEmpty()) Text("No records yet. Tap + to add one.")
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(rows) { row -> Card { Text(row, Modifier.padding(14.dp)) } }
    }
}
@Composable
fun EntryDialog(title: String, fields: List<String>, onSave: (List<String>) -> Unit, onDismiss: () -> Unit) {
    val values = remember(fields) { fields.map { mutableStateOf("") } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                fields.forEachIndexed { i, field ->
                    OutlinedTextField(value = values[i].value, onValueChange = { values[i].value = it },
                        label = { Text(field) }, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), singleLine = true)
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(values.map { it.value }) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
