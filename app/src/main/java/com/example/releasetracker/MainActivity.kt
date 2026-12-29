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
