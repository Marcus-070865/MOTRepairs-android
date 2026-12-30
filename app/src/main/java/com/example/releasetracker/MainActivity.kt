package com.example.releasetracker

import android.content.*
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
        GarageStore.checkAndNotify(this)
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
    var vehicles by remember { mutableStateOf(GarageStore.load(ctx)) }
    var showAddCar by remember { mutableStateOf(false) }
    var regInput by remember { mutableStateOf("") }
    var report by remember { mutableStateOf(MotRepository.lookupPlate("NN19 MTR")) }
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
                        Text("MOT • Tax • Insurance • Repairs", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = if (isPro.value) Color(0xFF065F46) else Color(0xFF1E293B), shape = RoundedCornerShape(8.dp), modifier = Modifier.clickable { showProDialog = true }) {
                        Text(if (isPro.value) "PRO" else "7D TRIAL", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (isPro.value) Color(0xFF34D399) else Color(0xFFFACC15))
                    }
                    IconButton(enabled = !checkingUpdate, onClick = {
                        checkingUpdate = true
                        Toast.makeText(ctx, "Checking for updates...", Toast.LENGTH_SHORT).show()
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
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("🚗 Garage", "🔍 Reg", "🔧 Repairs", "🏢 Garages").forEachIndexed { idx, label ->
                    val active = tab == idx
                    Surface(color = if (active) Color(0xFF10B981) else Color(0xFF111827), shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, if (active) Color(0xFF34D399) else Color(0xFF1E293B)), modifier = Modifier.weight(1f).clickable { tab = idx }) {
                        Box(Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) { Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (active) Color(0xFF090D16) else Color.White) }
                    }
                }
            }
            when (tab) {
                0 -> LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Button(modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981), contentColor = Color(0xFF090D16)), onClick = { showAddCar = true }) {
                            Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("Add Vehicle (MOT, Tax & Insurance Tracker)", fontWeight = FontWeight.Bold)
                        }
                    }
                    items(vehicles) { v ->
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)), border = BorderStroke(1.dp, Color(0xFF1E293B))) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Surface(color = Color(0xFFFACC15), shape = RoundedCornerShape(6.dp)) { Text(v.reg, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), fontWeight = FontWeight.Black, color = Color(0xFF090D16)) }
                                    Text("${v.label} • ${v.insurer}", style = MaterialTheme.typography.labelMedium, color = Color(0xFF94A3B8))
                                    IconButton(onClick = { val upd = vehicles.filterNot { it.reg == v.reg }; vehicles = upd; GarageStore.save(ctx, upd) }) { Icon(Icons.Default.Delete, null, tint = Color(0xFFF87171)) }
                                }
                                listOf("MOT Expiry" to v.motExpiry, "Road Tax Due" to v.taxExpiry, "Car Insurance" to v.insuranceExpiry).forEach { (title, dt) ->
                                    val d = GarageStore.daysLeft(dt)
                                    val badge = when { d == null -> dt; d < 0 -> "OVERDUE (${-d}d)"; d <= 30 -> "$d days left ($dt)"; else -> "$d days left ($dt)" }
                                    val col = when { d == null -> Color.White; d < 0 -> Color(0xFFF87171); d <= 30 -> Color(0xFFFACC15); else -> Color(0xFF34D399) }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(title, style = MaterialTheme.typography.bodySmall, color = Color(0xFFCBD5E1))
                                        Text(badge, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = col)
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Surface(color = Color(0xFFFACC15), shape = RoundedCornerShape(6.dp)) { Text(report.reg, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), fontWeight = FontWeight.Black, color = Color(0xFF090D16)) }
                                    Text("${report.year} • ${report.fuel}", style = MaterialTheme.typography.labelMedium, color = Color(0xFF94A3B8))
                                }
                                Text(report.makeModel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(color = Color(0xFF064E3B), shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f)) { Column(Modifier.padding(10.dp)) { Text("MOT: ${report.motStatus}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF34D399)); Text("Exp: ${report.motExpiry}", style = MaterialTheme.typography.bodySmall, color = Color.White) } }
                                    Surface(color = Color(0xFF0C4A6E), shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f)) { Column(Modifier.padding(10.dp)) { Text("TAX: ${report.taxStatus}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8)); Text("Due: ${report.taxDue}", style = MaterialTheme.typography.bodySmall, color = Color.White) } }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(modifier = Modifier.weight(1f), onClick = { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://check-mot.service." + "gov.uk/"))) } }) { Text("GOV.UK MOT", style = MaterialTheme.typography.labelSmall) }
                                    OutlinedButton(modifier = Modifier.weight(1f), onClick = { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://vehicleenquiry.service." + "gov.uk/"))) } }) { Text("GOV.UK Tax", style = MaterialTheme.typography.labelSmall) }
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
                            }
                        }
                    }
                }
                2 -> {
                    val shown = if (repairFilter == "All") MotRepository.repairCatalog else MotRepository.repairCatalog.filter { it.category == repairFilter }
                    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("All", "Brakes", "Suspension", "Tyres").forEach { c -> FilterChip(selected = repairFilter == c, onClick = { repairFilter = c }, label = { Text(c, style = MaterialTheme.typography.labelSmall) }) } } }
                        items(shown) { item ->
                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)), border = BorderStroke(1.dp, Color(0xFF1E293B))) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(item.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold); Text(item.motFailRisk, style = MaterialTheme.typography.labelSmall, color = Color(0xFFF87171), fontWeight = FontWeight.Bold) }
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column { Text("UK Garage", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8)); Text(item.garageRange, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color(0xFFFACC15)) }
                                        Column(horizontalAlignment = Alignment.End) { Text("DIY Parts (${item.typicalHours})", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8)); Text(item.diyPartsRange, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color(0xFF34D399)) }
                                    }
                                    Text(item.notes, style = MaterialTheme.typography.bodySmall, color = Color(0xFFCBD5E1))
                                }
                            }
                        }
                    }
                }
                3 -> LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            var f by remember { mutableStateOf(false) }
                            OutlinedTextField(value = postcodeInput, onValueChange = { postcodeInput = it.uppercase() }, singleLine = true, placeholder = { if (!f) Text("NN1, NN8") }, modifier = Modifier.weight(1f).onFocusChanged { f = it.isFocused })
                            Button(colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981), contentColor = Color(0xFF090D16)), onClick = { scope.launch { loadingGarages = true; garages = MotRepository.findNearbyGarages(postcodeInput); loadingGarages = false } }) { Text("Find", fontWeight = FontWeight.Bold) }
                        }
                    }
                    if (loadingGarages) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Color(0xFF10B981)) }
                    items(garages) { g ->
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)), border = BorderStroke(1.dp, Color(0xFF1E293B))) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(g.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f)); Text("${"%.1f".format(g.distanceMiles)} mi", style = MaterialTheme.typography.labelSmall, color = Color(0xFF34D399), fontWeight = FontWeight.Bold) }
                                Text(g.address, style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))

cd ~/motrepairs-android && cat << 'EOF' > app/src/main/java/com/example/releasetracker/MainActivity.kt
package com.example.releasetracker

import android.content.*; import android.net.Uri; import android.os.Bundle; import android.widget.Toast
import androidx.activity.ComponentActivity; import androidx.activity.compose.setContent
import androidx.compose.foundation.*; import androidx.compose.foundation.layout.*; import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape; import androidx.compose.material.icons.Icons; import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*; import androidx.compose.runtime.*; import androidx.compose.ui.*; import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color; import androidx.compose.ui.platform.LocalContext; import androidx.compose.ui.text.font.FontWeight; import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState); TrialManager.init(this); GarageStore.checkAndNotify(this)
        setContent { CompositionLocalProvider(LocalIndication provides ripple(color = Color(0xFFFACC15))) { MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF10B981), background = Color(0xFF090D16), surface = Color(0xFF111827))) { AppScreen() } } }
    }
}
@Composable
fun AppScreen() {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope(); var tab by remember { mutableIntStateOf(0) }
    var cars by remember { mutableStateOf(GarageStore.load(ctx)) }; var addCar by remember { mutableStateOf(false) }
    var reg by remember { mutableStateOf("") }; var rep by remember { mutableStateOf(MotRepository.lookupPlate("NN19 MTR")) }
    var filt by remember { mutableStateOf("All") }; var pc by remember { mutableStateOf("NN1") }
    var garages by remember { mutableStateOf<List<MotGarage>>(emptyList()) }; var loadG by remember { mutableStateOf(false) }
    var chk by remember { mutableStateOf(false) }; var proDlg by remember { mutableStateOf(false) }
    val isPro = remember { mutableStateOf(TrialManager.isProUnlocked(ctx)) }
    LaunchedEffect(Unit) { loadG = true; garages = MotRepository.findNearbyGarages("NN1"); loadG = false }
    Surface(Modifier.fillMaxSize(), color = Color(0xFF090D16)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DirectionsCar, null, tint = Color(0xFF10B981), modifier = Modifier.size(26.dp)); Spacer(Modifier.width(8.dp))
                    Column { Text("MotorRepairs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White); Text("MOT • Tax • Insurance • Repairs", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8)) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = if (isPro.value) Color(0xFF065F46) else Color(0xFF1E293B), shape = RoundedCornerShape(8.dp), modifier = Modifier.clickable { proDlg = true }) { Text(if (isPro.value) "PRO" else "7D TRIAL", modifier = Modifier.padding(8.dp, 4.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (isPro.value) Color(0xFF34D399) else Color(0xFFFACC15)) }
                    IconButton(enabled = !chk, onClick = { chk = true; Toast.makeText(ctx, "Checking updates...", Toast.LENGTH_SHORT).show(); scope.launch { val i = AppUpdater.checkLatest(); if (i != null) runCatching { AppUpdater.downloadAndInstall(ctx, i.apkUrl) } else Toast.makeText(ctx, "Up to date (v${BuildConfig.VERSION_NAME})", Toast.LENGTH_SHORT).show(); chk = false } }) { Icon(Icons.Default.Refresh, "Update", tint = Color(0xFF38BDF8)) }
                }
            }
            AutoUpdateBanner()
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("🚗 Garage", "🔍 Reg", "🔧 Repairs", "🏢 Garages").forEachIndexed { idx, lbl -> val act = tab == idx; Surface(color = if (act) Color(0xFF10B981) else Color(0xFF111827), shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).clickable { tab = idx }) { Box(Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) { Text(lbl, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (act) Color(0xFF090D16) else Color.White) } } }
            }
            when (tab) {
                0 -> LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item { Button(Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981), contentColor = Color(0xFF090D16)), onClick = { addCar = true }) { Text("+ Add Vehicle (MOT, Tax & Insurance)", fontWeight = FontWeight.Bold) } }
                    items(cars) { v -> Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111827))) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Surface(color = Color(0xFFFACC15), shape = RoundedCornerShape(6.dp)) { Text(v.reg, modifier = Modifier.padding(8.dp, 3.dp), fontWeight = FontWeight.Black, color = Color(0xFF090D16)) }; Text("${v.label} • ${v.insurer}", style = MaterialTheme.typography.labelMedium, color = Color(0xFF94A3B8)); IconButton(onClick = { val u = cars.filterNot { it.reg == v.reg }; cars = u; GarageStore.save(ctx, u) }) { Icon(Icons.Default.Delete, null, tint = Color(0xFFF87171)) } }
                        listOf("MOT Expiry" to v.motExpiry, "Road Tax Due" to v.taxExpiry, "Car Insurance" to v.insuranceExpiry).forEach { (k, dt) -> val d = GarageStore.daysLeft(dt); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(k, style = MaterialTheme.typography.bodySmall, color = Color(0xFFCBD5E1)); Text(if (d == null) dt else if (d < 0) "OVERDUE (${-d}d)" else "$d days left ($dt)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (d != null && d < 0) Color(0xFFF87171) else if (d != null && d <= 30) Color(0xFFFACC15) else Color(0xFF34D399)) } }
                    } } }
                }
                1 -> LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedTextField(value = reg, onValueChange = { reg = it.uppercase() }, singleLine = true, placeholder = { Text("AB12 CDE") }, modifier = Modifier.weight(1f)); Button(onClick = { rep = MotRepository.lookupPlate(reg.ifBlank { "NN19 MTR" }) }) { Icon(Icons.Default.Search, null) } } }
                    item { Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111827))) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { Text("${rep.reg} • ${rep.makeModel} (${rep.year})", fontWeight = FontWeight.Bold, color = Color.White); Text("MOT: ${rep.motStatus} (Exp ${rep.motExpiry}) • TAX: ${rep.taxStatus} (Due ${rep.taxDue})", style = MaterialTheme.typography.bodySmall, color = Color(0xFF34D399)) } } }
                    items(rep.tests) { t -> Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111827))) { Column(Modifier.padding(12.dp)) { Text("${t.date} • ${t.mileage} • ${t.result}", fontWeight = FontWeight.Bold, color = if (t.result == "PASS") Color(0xFF34D399) else Color(0xFFF87171)); t.items.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = Color(0xFFFDE047)) } } } }
                }
                2 -> LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(MotRepository.repairCatalog) { item -> Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111827))) { Column(Modifier.padding(14.dp)) { Text(item.title, fontWeight = FontWeight.Bold, color = Color.White); Text("Garage: ${item.garageRange}  |  DIY Parts: ${item.diyPartsRange}", color = Color(0xFFFACC15), style = MaterialTheme.typography.bodySmall); Text(item.notes, style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8)) } } }
                }
                3 -> LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedTextField(value = pc, onValueChange = { pc = it.uppercase() }, singleLine = true, modifier = Modifier.weight(1f)); Button(onClick = { scope.launch { loadG = true; garages = MotRepository.findNearbyGarages(pc); loadG = false } }) { Text("Find") } } }
                    items(garages) { g -> Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111827))) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { Text("${g.name} (${"%.1f".format(g.distanceMiles)} mi)", fontWeight = FontWeight.Bold, color = Color.White); Text(g.address, style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8)); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedButton(onClick = { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:${g.lat},${g.lon}?q=${Uri.encode(g.name)}"))) } }) { Text("Maps / Waze") }; if (g.phone.isNotBlank()) OutlinedButton(onClick = { runCatching { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${g.phone}"))) } }) { Text("Call") } } } } }
                }
            }
        }
    }
    if (addCar) { var r by remember { mutableStateOf("") }; var lbl by remember { mutableStateOf("") }; var mot by remember { mutableStateOf("2027-03-15") }; var tax by remember { mutableStateOf("2027-04-01") }; var ins by remember { mutableStateOf("2027-02-10") }; var co by remember { mutableStateOf("Admiral") }; AlertDialog(onDismissRequest = { addCar = false }, title = { Text("Add Vehicle") }, text = { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { OutlinedTextField(value = r, onValueChange = { r = it.uppercase() }, label = { Text("Reg") }); OutlinedTextField(value = lbl, onValueChange = { lbl = it }, label = { Text("Car") }); OutlinedTextField(value = mot, onValueChange = { mot = it }, label = { Text("MOT YYYY-MM-DD") }); OutlinedTextField(value = tax, onValueChange = { tax = it }, label = { Text("Tax YYYY-MM-DD") }); OutlinedTextField(value = ins, onValueChange = { ins = it }, label = { Text("Insurance YYYY-MM-DD") }); OutlinedTextField(value = co, onValueChange = { co = it }, label = { Text("Insurer") }) } }, confirmButton = { Button(onClick = { if (r.isNotBlank()) { val u = cars + SavedVehicle(r, lbl.ifBlank { "Vehicle" }, mot, tax, ins, co); cars = u; GarageStore.save(ctx, u); GarageStore.checkAndNotify(ctx) }; addCar = false }) { Text("Save") } }, dismissButton = { TextButton(onClick = { addCar = false }) { Text("Cancel") } }) }
    if (proDlg) AlertDialog(onDismissRequest = { proDlg = false }, title = { Text("MotorRepairs Pro (£3.00)") }, text = { Text("7-day free trial included. Unlock unlimited MOT, Tax & Insurance reminders + repair checks for £3.00 once via @screenpulse.") }, confirmButton = { Button(onClick = { val u = "https://buy.stripe." + "com/bJe4gybkaaNu2180NFcIE00"; runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u))) }; proDlg = false }) { Text("Unlock £3.00") } }, dismissButton = { TextButton(onClick = { proDlg = false }) { Text("Close") } })
}
