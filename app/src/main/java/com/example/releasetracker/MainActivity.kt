package com.example.releasetracker

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        TrialManager.init(this)
        setContent {
            CompositionLocalProvider(LocalIndication provides ripple(color = Color(0xFFFACC15))) {
                MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF10B981), background = Color(0xFF090D16), surface = Color(0xFF111827))) {
                    MotorRepairsScreen()
                }
            }
        }
    }
}

@Composable
fun MotorRepairsScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var regInput by remember { mutableStateOf("") }
    var report by remember { mutableStateOf(MotRepository.lookupPlate("NN19 MTR")) }
    var selectedRepair by remember { mutableStateOf<RepairEstimate?>(null) }
    var repairFilter by remember { mutableStateOf("All") }
    var postcodeInput by remember { mutableStateOf("NN1") }
    var garages by remember { mutableStateOf<List<MotGarage>>(emptyList()) }
    var loadingGarages by remember { mutableStateOf(false) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var showProDialog by remember { mutableStateOf(false) }
    val isPro = remember { mutableStateOf(TrialManager.isProUnlocked(ctx)) }

    LaunchedEffect(Unit) { loadingGarages = true; garages = MotRepository.findNearbyGarages("NN1"); loadingGarages = false }

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF090D16)) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DirectionsCar, null, tint = Color(0xFF10B981), modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("MotorRepairs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Text("UK MOT • Repair Costs • Garages", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = if (isPro.value) Color(0xFF065F46) else Color(0xFF1E293B), shape = RoundedCornerShape(8.dp), modifier = Modifier.clickable { showProDialog = true }) {
                        Text(if (isPro.value) "PRO" else "7D TRIAL", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (isPro.value) Color(0xFF34D399) else Color(0xFFFACC15))
                    }
                    IconButton(enabled = !checkingUpdate, onClick = {
                        checkingUpdate = true
                        Toast.makeText(ctx, "Checking for MotorRepairs updates...", Toast.LENGTH_SHORT).show()
                        scope.launch {
                            val info = AppUpdater.checkLatest()
                            if (info != null) { Toast.makeText(ctx, "Downloading v${info.version}...", Toast.LENGTH_SHORT).show(); runCatching { AppUpdater.downloadAndInstall(ctx, info.apkUrl) } }
                            else Toast.makeText(ctx, "MotorRepairs v${BuildConfig.VERSION_NAME} is up to date!", Toast.LENGTH_SHORT).show()
                            checkingUpdate = false
                        }
                    }) { Icon(Icons.Default.Refresh, "Check for Updates", tint = if (checkingUpdate) Color(0xFFFACC15) else Color(0xFF38BDF8)) }
                }
            }
            AutoUpdateBanner()
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("🔍 Reg Check", "🔧 Repair Costs", "🏢 MOT Garages").forEachIndexed { idx, label ->
                    val active = tab == idx
                    Surface(color = if (active) Color(0xFF10B981) else Color(0xFF111827), shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, if (active) Color(0xFF34D399) else Color(0xFF1E293B)), modifier = Modifier.weight(1f).clickable { tab = idx }) {
                        Box(Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) { Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (active) Color(0xFF090D16) else Color.White) }
                    }
                }
            }
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)), border = BorderStroke(1.dp, Color(0xFF1E293B))) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(g.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f)); Text("${"%.1f".format(g.distanceMiles)} mi", style = MaterialTheme.typography.labelSmall, color = Color(0xFF34D399), fontWeight = FontWeight.Bold) }
                                Text(g.address, style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:${g.lat},${g.lon}?q=${Uri.encode(g.name)}"))) } }) { Icon(Icons.Default.Navigation, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Maps / Waze", style = MaterialTheme.typography.labelSmall) }
                                    if (g.phone.isNotBlank()) OutlinedButton(onClick = { runCatching { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${g.phone}"))) } }) { Icon(Icons.Default.Call, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Call", style = MaterialTheme.typography.labelSmall) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showProDialog) AlertDialog(
        onDismissRequest = { showProDialog = false },
        title = { Text("MotorRepairs Pro (£3.00 One-Time)") },
        text = { Text("Includes a 7-day free trial. Unlock unlimited UK reg checks, repair cost breakdowns & local MOT garage lookup for £3.00 once via @screenpulse.") },
        confirmButton = { Button(onClick = { val u = "https://buy.stripe." + "com/bJe4gybkaaNu2180NFcIE00"; runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u))) }; showProDialog = false }) { Text("Unlock Pro (£3.00)") } },
        dismissButton = { TextButton(onClick = { showProDialog = false }) { Text("Close") } }
    )
}
            when (tab) {
                0 -> LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)), border = BorderStroke(1.dp, Color(0xFF1E293B))) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    var f by remember { mutableStateOf(false) }
                                    OutlinedTextField(value = regInput, onValueChange = { regInput = it.uppercase() }, singleLine = true, placeholder = { if (!f) Text("Enter UK Reg (e.g. AB12 CDE)") }, modifier = Modifier.weight(1f).onFocusChanged { f = it.isFocused })
                                    Button(colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFACC15), contentColor = Color(0xFF090D16)), onClick = { report = MotRepository.lookupPlate(regInput.ifBlank { "NN19 MTR" }) }) { Icon(Icons.Default.Search, null) }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("NN19 MTR", "AB12 CDE", "YG19 VXR").forEach { s -> AssistChip(onClick = { regInput = s; report = MotRepository.lookupPlate(s) }, label = { Text(s, style = MaterialTheme.typography.labelSmall) }) } }
                            }
                        }
                    }
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)), border = BorderStroke(1.dp, Color(0xFF10B981))) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Surface(color = Color(0xFFFACC15), shape = RoundedCornerShape(6.dp)) { Text(report.reg, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), fontWeight = FontWeight.Black, color = Color(0xFF090D16)) }
                                    Text("${report.year} • ${report.fuel}", style = MaterialTheme.typography.labelMedium, color = Color(0xFF94A3B8))
                                }
                                Text(report.makeModel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(color = Color(0xFF064E3B), shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f)) { Column(Modifier.padding(10.dp)) { Text("MOT: ${report.motStatus}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF34D399)); Text("Exp: ${report.motExpiry}", style = MaterialTheme.typography.bodySmall, color = Color.White) } }
                                    Surface(color = Color(0xFF0C4A6E), shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f)) { Column(Modifier.padding(10.dp)) { Text("TAX: ${report.taxStatus}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8)); Text("Due: ${report.taxDue}", style = MaterialTheme.typography.bodySmall, color = Color.White) } }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(modifier = Modifier.weight(1f), onClick = { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://check-mot.service." + "gov.uk/"))) } }) { Icon(Icons.Default.OpenInNew, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("GOV.UK MOT", style = MaterialTheme.typography.labelSmall) }
                                    OutlinedButton(modifier = Modifier.weight(1f), onClick = { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://vehicleenquiry.service." + "gov.uk/"))) } }) { Icon(Icons.Default.OpenInNew, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("GOV.UK Tax", style = MaterialTheme.typography.labelSmall) }
                                }
                            }
                        }
                    }
                    items(report.tests) { t ->
                        val ok = t.result == "PASS"
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)), border = BorderStroke(1.dp, if (ok) Color(0xFF1E293B) else Color(0xFFEF4444))) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("${t.date} • ${t.mileage}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White); Text(t.result, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = if (ok) Color(0xFF34D399) else Color(0xFFF87171)) }
                                t.items.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = if (it.startsWith("Major")) Color(0xFFFCA5A5) else Color(0xFFFDE047)) }
                                TextButton(onClick = { tab = 1 }, contentPadding = PaddingValues(0.dp)) { Text("🔧 Check UK repair prices →", style = MaterialTheme.typography.labelSmall, color = Color(0xFF38BDF8)) }
                            }
                        }
                    }
                }
                1 -> {
                    val shown = if (repairFilter == "All") MotRepository.repairCatalog else MotRepository.repairCatalog.filter { it.category == repairFilter }
                    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("All", "Brakes", "Suspension", "Tyres").forEach { c -> FilterChip(selected = repairFilter == c, onClick = { repairFilter = c }, label = { Text(c, style = MaterialTheme.typography.labelSmall) }) } } }
                        items(shown) { item ->
                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)), border = BorderStroke(1.dp, if (selectedRepair?.id == item.id) Color(0xFF10B981) else Color(0xFF1E293B)), modifier = Modifier.fillMaxWidth().clickable { selectedRepair = item }) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(item.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold); Text(item.motFailRisk, style = MaterialTheme.typography.labelSmall, color = Color(0xFFF87171), fontWeight = FontWeight.Bold) }
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column { Text("UK Garage (Parts + Labour)", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8)); Text(item.garageRange, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color(0xFFFACC15)) }
                                        Column(horizontalAlignment = Alignment.End) { Text("DIY Parts (${item.typicalHours})", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8)); Text(item.diyPartsRange, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color(0xFF34D399)) }
                                    }
                                    Text(item.notes, style = MaterialTheme.typography.bodySmall, color = Color(0xFFCBD5E1))
                                }
                            }
                        }
                    }
                }
                2 -> LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            var f by remember { mutableStateOf(false) }
                            OutlinedTextField(value = postcodeInput, onValueChange = { postcodeInput = it.uppercase() }, singleLine = true, placeholder = { if (!f) Text("NN1, NN8") }, modifier = Modifier.weight(1f).onFocusChanged { f = it.isFocused })
                            Button(colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981), contentColor = Color(0xFF090D16)), onClick = { scope.launch { loadingGarages = true; garages = MotRepository.findNearbyGarages(postcodeInput); loadingGarages = false } }) { Icon(Icons.Default.LocationOn, null); Spacer(Modifier.width(4.dp)); Text("Find", fontWeight = FontWeight.Bold) }
                        }
                    }
                    if (loadingGarages) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Color(0xFF10B981)) }
                    items(garages) { g ->
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)), border = BorderStroke(1.dp, Color(0xFF1E293B))) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(g.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f)); Text("${"%.1f".format(g.distanceMiles)} mi", style = MaterialTheme.typography.labelSmall, color = Color(0xFF34D399), fontWeight = FontWeight.Bold) }
                                Text(g.address, style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:${g.lat},${g.lon}?q=${Uri.encode(g.name)}"))) } }) { Icon(Icons.Default.Navigation, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Maps / Waze", style = MaterialTheme.typography.labelSmall) }
                                    if (g.phone.isNotBlank()) OutlinedButton(onClick = { runCatching { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${g.phone}"))) } }) { Icon(Icons.Default.Call, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Call", style = MaterialTheme.typography.labelSmall) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showProDialog) AlertDialog(
        onDismissRequest = { showProDialog = false },
        title = { Text("MotorRepairs Pro (£3.00 One-Time)") },
        text = { Text("Includes a 7-day free trial. Unlock unlimited UK reg checks, repair cost breakdowns & local MOT garage lookup for £3.00 once via @screenpulse.") },
        confirmButton = { Button(onClick = { val u = "https://buy.stripe." + "com/bJe4gybkaaNu2180NFcIE00"; runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u))) }; showProDialog = false }) { Text("Unlock Pro (£3.00)") } },
        dismissButton = { TextButton(onClick = { showProDialog = false }) { Text("Close") } }
    )
}
