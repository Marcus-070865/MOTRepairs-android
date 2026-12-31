package com.beacon.motorrepairs

import android.Manifest
import android.annotation.SuppressLint
import android.content.*
import android.content.pm.PackageManager
import android.location.*
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch

private val DarkBg = Color(0xFF080C14)
private val CardBg = Color(0xFF111827)
private val CardBorder = Color(0xFF1F2937)
private val AccentBlue = Color(0xFF10B981)
private val UkPlateYellow = Color(0xFFFACC15)
private val UkPlateText = Color(0xFF0F172A)
private val StatusGreen = Color(0xFF10B981)
private val StatusAmber = Color(0xFFF59E0B)
private val StatusRed = Color(0xFFEF4444)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MotorRepairsApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MotorRepairsApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val trialManager = remember { TrialManager(context) }
    val garageStore = remember { GarageStore(context) }
    val repository = remember { MotRepository() }
    val updater = remember { AppUpdater(context) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var vehicles by remember { mutableStateOf(garageStore.loadVehicles()) }
    var trialStatus by remember { mutableStateOf(trialManager.getStatus()) }
    var editingVehicle by remember { mutableStateOf<VehicleRecord?>(null) }
    var showUpgradeDialog by remember { mutableStateOf(false) }
    var releaseDialog by remember { mutableStateOf<ReleaseInfo?>(null) }
    var bannerRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    LaunchedEffect(Unit) {
        updater.checkLatestRelease().onSuccess { bannerRelease = it }
    }
    var checkingUpdate by remember { mutableStateOf(false) }

    MaterialTheme(colorScheme = darkColorScheme(primary = AccentBlue, background = DarkBg, surface = CardBg)) {
        Scaffold(
            containerColor = DarkBg,
            topBar = {
                TopAppBar(
                    title = { Column { val appVer = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.2" }.getOrDefault("1.2") }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("MOTPulse", fontWeight = FontWeight.Bold, fontSize = 19.sp, color = Color.White)
                                Text("v$appVer", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AccentBlue,
                                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Color(0xFF064E3B)).padding(6.dp, 2.dp))
                            }; Text("UK MOT, Tax, Repairs & SOS", fontSize = 11.sp, color = Color(0xFF94A3B8)) } },

                    colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkBg)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = CardBg) {
                    NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 }, icon = { Icon(Icons.Default.DirectionsCar, null) }, label = { Text("Garage") })
                    NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 }, icon = { Icon(Icons.Default.Calculate, null) }, label = { Text("Repairs") })
                    NavigationBarItem(selected = selectedTab == 2, onClick = { selectedTab = 2 }, icon = { Icon(Icons.Default.Store, null) }, label = { Text("Garages") })
                    NavigationBarItem(selected = selectedTab == 3, onClick = { selectedTab = 3 }, icon = { Icon(Icons.Default.Warning, null) }, label = { Text("SOS") })
                }
            }
        ) { pad ->
            val rootFocus = LocalFocusManager.current
            Column(Modifier.fillMaxSize().padding(pad).pointerInput(Unit) { detectTapGestures(onTap = { rootFocus.clearFocus() }) }) {
                val curVerTag = remember { "v" + runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.4" }.getOrDefault("1.4") }
                bannerRelease?.takeIf { it.tagName != curVerTag }?.let { rel ->
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp, 6.dp).clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF991B1B)).clickable { releaseDialog = rel }.padding(12.dp, 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🔴 Update Available (${rel.tagName}) — Tap to Install", color = Color(0xFFFEE2E2), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (!trialStatus.isPro) {
                    Row(Modifier.fillMaxWidth().padding(12.dp, 6.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF131B2E)).clickable { showUpgradeDialog = true }.padding(12.dp, 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (trialStatus.isTrialActive) "7-Day Trial: ${trialStatus.daysRemaining}d left" else "Trial Ended", color = Color.White, fontSize = 12.sp)
                        Text("£3.00 Pro ->", color = UkPlateYellow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                when (selectedTab) {
                    0 -> GarageScreen(vehicles, repository, { reg ->
                        if (!trialStatus.hasFullAccess && vehicles.size >= 1 && vehicles.none { it.vrm.replace(" ", "").equals(reg.replace(" ", ""), true) }) showUpgradeDialog = true
                        else vehicles = garageStore.upsertVehicle(repository.lookupUkVrm(reg))
                    }, { editingVehicle = it }, { vehicles = garageStore.deleteVehicle(it) })
                    1 -> RepairEstimatorScreen(repository, vehicles, trialStatus.hasFullAccess) { showUpgradeDialog = true }
                    2 -> LocalGaragesScreen(trialStatus.hasFullAccess) { showUpgradeDialog = true }
                    3 -> RoadsideSosScreen(repository, vehicles)
                }
            }
        }
        editingVehicle?.let { v -> EditVehicleDialog(v, { editingVehicle = null }) { vehicles = garageStore.upsertVehicle(it); editingVehicle = null } }
        if (showUpgradeDialog) {
            AlertDialog(onDismissRequest = { showUpgradeDialog = false }, containerColor = CardBg, title = { Text("MOTPulse Pro (£3.00 Once)") },
                text = { Text("Unlimited UK vehicles, MOT Advisory Decoder, UK postcode garage search & Roadside SOS. Zero ads.") },
                confirmButton = { Button(onClick = { trialManager.unlockPro(); trialStatus = trialManager.getStatus(); showUpgradeDialog = false }) { Text("Unlock £3.00") } },
                dismissButton = { TextButton(onClick = { showUpgradeDialog = false }) { Text("Later") } })
        }
        releaseDialog?.let { info ->
            AlertDialog(onDismissRequest = { releaseDialog = null }, containerColor = CardBg, title = { Text("Update ${info.tagName}") }, text = { Text(info.notes) },
                confirmButton = { Button(onClick = { val u = info.apkUrl; releaseDialog = null; if (u != null) scope.launch { updater.downloadAndInstallApk(u) } else context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.htmlUrl))) }) { Text("Install") } },
                dismissButton = { TextButton(onClick = { releaseDialog = null }) { Text("Close") } })
        }
    }
}
@Composable
private fun GarageScreen(vehicles: List<VehicleRecord>, repo: MotRepository, onLookup: (String) -> Unit, onEdit: (VehicleRecord) -> Unit, onDelete: (String) -> Unit) {
    var reg by remember { mutableStateOf("") }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardBg)) {
                Column(Modifier.padding(14.dp)) {
                    Text("UK Number Plate Lookup", fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Try AB19 XYZ, LD21 MOT, W11 SOS or any UK reg", fontSize = 12.sp, color = Color(0xFF94A3B8))
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = reg, onValueChange = { reg = it.uppercase() }, singleLine = true,
                            textStyle = LocalTextStyle.current.copy(fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace, fontSize = 16.sp, color = UkPlateText),
                            placeholder = { Text("AB19 XYZ", color = UkPlateText.copy(alpha = 0.45f), fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace, fontSize = 16.sp) },
                            leadingIcon = { Box(Modifier.padding(start = 6.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF1D4ED8)).padding(5.dp, 6.dp)) { Text("UK", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold) } },
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = UkPlateYellow, unfocusedContainerColor = UkPlateYellow, focusedTextColor = UkPlateText, unfocusedTextColor = UkPlateText, cursorColor = UkPlateText)
                        )
                        Spacer(Modifier.width(8.dp))
                        val kb = LocalSoftwareKeyboardController.current
                        val fm = LocalFocusManager.current
                        Button(onClick = { if (reg.isNotBlank()) { kb?.hide(); fm.clearFocus(); onLookup(reg); reg = "" } }, modifier = Modifier.height(56.dp)) { Text("Check") }
                    }
                }
            }
        }
        items(vehicles, key = { it.id }) { car ->
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), modifier = Modifier.fillMaxWidth().border(1.dp, CardBorder, RoundedCornerShape(12.dp))) {
                Column(Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(car.vrm, Modifier.clip(RoundedCornerShape(6.dp)).background(UkPlateYellow).padding(10.dp, 4.dp), color = UkPlateText, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
                        Row { IconButton(onClick = { onEdit(car) }) { Icon(Icons.Default.Edit, "Edit", tint = AccentBlue) }; IconButton(onClick = { onDelete(car.id) }) { Icon(Icons.Default.Delete, "Delete", tint = StatusRed) } }
                    }
                    Text(car.makeModel, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                    Text("${car.year} • ${car.fuelType} • ${car.colour} • ${"%,d".format(car.mileage)} mi", fontSize = 12.sp, color = Color(0xFF94A3B8))
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExpiryPill("MOT", car.motExpiry, Modifier.weight(1f)); ExpiryPill("Tax", car.taxDueDate, Modifier.weight(1f)); ExpiryPill("Insurance", car.insuranceRenewal, Modifier.weight(1f))
                        }
                        if (car.insurancePolicyNumber.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text("🛡️ Insurance Policy: ${car.insurancePolicyNumber}", fontSize = 11.sp, color = AccentBlue, fontWeight = FontWeight.SemiBold)
                    }
                    car.lastAdvisories.forEach { adv ->
                        val (_, est) = repo.decodeAdvisory(adv); Spacer(Modifier.height(6.dp))
                        Text("• $adv" + (est?.let { " (£${it.indyLowGbp}-£${it.indyHighGbp})" } ?: ""), fontSize = 12.sp, color = StatusAmber)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpiryPill(label: String, iso: String, modifier: Modifier) {
    val d = GarageStore.daysUntil(iso)
    val c = when { d == null -> Color.Gray; d < 0 -> StatusRed; d <= 30 -> StatusAmber; else -> StatusGreen }
    val txt = when { d == null -> "Set"; d < 0 -> "EXP ${-d}d"; else -> "${d}d left" }
    Column(modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFF0F172A)).border(1.dp, c.copy(alpha = 0.5f), RoundedCornerShape(8.dp)).padding(8.dp)) {
        Text(label, fontSize = 11.sp, color = Color(0xFF94A3B8)); Text(txt, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = c, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(GarageStore.formatUkDate(iso), fontSize = 10.sp, color = Color(0xFFCBD5E1), maxLines = 1)
    }
}

@Composable
private fun EditVehicleDialog(v: VehicleRecord, onDismiss: () -> Unit, onSave: (VehicleRecord) -> Unit) {
    var model by remember { mutableStateOf(v.makeModel) }; var mot by remember { mutableStateOf(v.motExpiry) }; var tax by remember { mutableStateOf(v.taxDueDate) }; var ins by remember { mutableStateOf(v.insuranceRenewal) }; var insPol by remember { mutableStateOf(v.insurancePolicyNumber) }
    AlertDialog(onDismissRequest = onDismiss, containerColor = CardBg, title = { Text("Edit ${v.vrm}") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { OutlinedTextField(model, { model = it }, label = { Text("Make/Model") }, singleLine = true); OutlinedTextField(mot, { mot = it }, label = { Text("MOT (YYYY-MM-DD)") }, singleLine = true); OutlinedTextField(tax, { tax = it }, label = { Text("Tax (YYYY-MM-DD)") }, singleLine = true); OutlinedTextField(ins, { ins = it }, label = { Text("Insurance Expiry (YYYY-MM-DD)") }, singleLine = true); OutlinedTextField(insPol, { insPol = it }, label = { Text("Insurance Policy Number") }, singleLine = true) } },
        confirmButton = { Button(onClick = { onSave(v.copy(makeModel = model, motExpiry = mot, taxDueDate = tax, insuranceRenewal = ins, insurancePolicyNumber = insPol.trim())) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun RepairEstimatorScreen(repo: MotRepository, vehicles: List<VehicleRecord>, hasFullAccess: Boolean, onRequirePro: () -> Unit) {
    var query by remember { mutableStateOf("") }; var adv by remember { mutableStateOf("") }
    val repairs = remember { repo.getRepairEstimates() }.filter { query.isBlank() || it.title.contains(query, true) || it.category.contains(query, true) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), modifier = Modifier.fillMaxWidth().border(1.dp, CardBorder, RoundedCornerShape(12.dp))) {
                Column(Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("MOT Advisory Decoder", fontWeight = FontWeight.Bold, color = AccentBlue); if (!hasFullAccess) Text("PRO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = UkPlateYellow) }
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(adv, { if (hasFullAccess) adv = it else onRequirePro() }, placeholder = { Text(if (hasFullAccess) "Paste MOT advisory..." else "Unlock Pro (£3.00) to decode advisories") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (adv.isNotBlank() && hasFullAccess) {
                        val (verdict, est) = repo.decodeAdvisory(adv); Spacer(Modifier.height(6.dp)); Text(verdict, color = StatusAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        est?.let { Text("${it.title}: £${it.indyLowGbp}-£${it.indyHighGbp} Indy vs £${it.dealerLowGbp}-£${it.dealerHighGbp} Dealer", color = Color.White, fontSize = 12.sp) }
                    }
                }
            }
        }
        item { OutlinedTextField(query, { query = it }, placeholder = { Text("Search repairs (brakes, clutch, cambelt)...") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        items(repairs, key = { it.id }) { r ->
            val ratio = (r.indyHighGbp / r.dealerHighGbp.coerceAtLeast(1).toFloat()).coerceIn(0.15f, 1f)
            val saveLow = (r.dealerLowGbp - r.indyLowGbp).coerceAtLeast(0); val saveHigh = (r.dealerHighGbp - r.indyHighGbp).coerceAtLeast(0)
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), modifier = Modifier.fillMaxWidth().border(1.dp, CardBorder, RoundedCornerShape(12.dp))) {
                Column(Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${r.category.uppercase()} • ${r.labourHours}", fontSize = 11.sp, color = AccentBlue, fontWeight = FontWeight.Bold)
                        if (saveHigh > 0) Text("Save £$saveLow-£$saveHigh", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = DarkBg, modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(StatusGreen).padding(8.dp, 2.dp))
                    }
                    Spacer(Modifier.height(4.dp)); Text(r.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White); Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Independent Garage", fontSize = 11.sp, color = Color(0xFFCBD5E1)); Text("£${r.indyLowGbp} - £${r.indyHighGbp}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = StatusGreen) }
                    Spacer(Modifier.height(3.dp)); Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF0F172A))) { Box(Modifier.fillMaxWidth(ratio).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(StatusGreen)) }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Main Dealer", fontSize = 11.sp, color = Color(0xFFCBD5E1)); Text("£${r.dealerLowGbp} - £${r.dealerHighGbp}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = StatusRed) }
                    Spacer(Modifier.height(3.dp)); Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(StatusRed.copy(alpha = 0.85f)))
                    Spacer(Modifier.height(8.dp)); Text(r.notes, fontSize = 12.sp, color = Color(0xFF94A3B8))
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun LocalGaragesScreen(hasFullAccess: Boolean, onRequirePro: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var postcode by remember { mutableStateOf("") }
    var areaLabel by remember { mutableStateOf("Bedford & Birmingham Examples (MK41 / B1)") }
    var garages by remember { mutableStateOf(UKGarageLocator.defaultLocalGarages()) }
    var loading by remember { mutableStateOf(false) }

    fun refreshByGps() {
        scope.launch {
            loading = true; areaLabel = "Acquiring live GPS..."
            val loc = getFreshLocation(ctx)
            if (loc != null) { val (a, l) = UKGarageLocator.findGaragesNearCoords(loc.latitude, loc.longitude); areaLabel = a; garages = l }
            else { areaLabel = "GPS unavailable — enter UK postcode below (e.g. MK41, B1)" }
            loading = false
        }
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { p ->
        if (p[Manifest.permission.ACCESS_FINE_LOCATION] == true || p[Manifest.permission.ACCESS_COARSE_LOCATION] == true) refreshByGps()
    }
    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) refreshByGps()
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), modifier = Modifier.fillMaxWidth().border(1.dp, CardBorder, RoundedCornerShape(12.dp))) {
                Column(Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Local Garages & Ratings", fontWeight = FontWeight.Bold, color = Color.White)
                        TextButton(onClick = { permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }) { Icon(Icons.Default.MyLocation, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Use GPS", fontSize = 12.sp) }
                    }
                    Text(areaLabel, fontSize = 12.sp, color = AccentBlue, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(8.dp))
                    val kb = LocalSoftwareKeyboardController.current
                    val fm = LocalFocusManager.current
                    fun triggerFind() {
                        kb?.hide()
                        fm.clearFocus()
                        if (!hasFullAccess) { onRequirePro(); return }
                        if (postcode.isNotBlank()) scope.launch { loading = true; val (a, l) = UKGarageLocator.findGaragesNearPostcode(postcode); areaLabel = a; garages = l; loading = false }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = postcode,
                            onValueChange = { postcode = it.uppercase() },
                            singleLine = true,
                            placeholder = { Text("UK Postcode (e.g. MK41, B1)") },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { triggerFind() }),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = { triggerFind() }, modifier = Modifier.height(56.dp)) { Text(if (loading) "..." else "Find") }
                    }
                }
            }
        }
        items(garages, key = { it.id }) { g ->
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), modifier = Modifier.fillMaxWidth().border(1.dp, CardBorder, RoundedCornerShape(12.dp))) {
                Column(Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(g.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White, modifier = Modifier.weight(1f))
                        Text(g.ratingScore, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = DarkBg, modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(UkPlateYellow).padding(8.dp, 2.dp))
                    }
                    Text("${g.ratingSource}" + (if (g.reviewCount > 0) " (${g.reviewCount} reviews)" else "") + " • ${"%.1f".format(g.distanceMiles)} mi", fontSize = 11.sp, color = AccentBlue)
                    Text(g.address, fontSize = 12.sp, color = Color(0xFF94A3B8)); Text(g.specialties, fontSize = 11.sp, color = Color(0xFFCBD5E1)); Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (g.phone.isNotBlank()) {
                            Button(onClick = { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${g.phone}"))) }, contentPadding = PaddingValues(12.dp, 6.dp)) { Text("Call", fontSize = 12.sp) }
                        } else {
                            OutlinedButton(onClick = {
                                val q = Uri.encode("${g.name} ${g.address} phone number")
                                val u = "https://www" + 46.toChar() + "google" + 46.toChar() + "com/search?q=$q"
                                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u)))
                            }, contentPadding = PaddingValues(12.dp, 6.dp)) { Text("Find Phone", fontSize = 12.sp) }
                        }
                        OutlinedButton(onClick = {
                            val geoUri = Uri.parse("geo:0,0?q=" + Uri.encode("${g.name} ${g.address}"))
                            val mapIntent = Intent(Intent.ACTION_VIEW, geoUri).apply { setPackage("com.google.android.apps.maps") }
                            runCatching { ctx.startActivity(mapIntent) }.onFailure {
                                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(g.trustpilotSearchUrl)))
                            }
                        }, contentPadding = PaddingValues(12.dp, 6.dp)) { Text("Reviews", fontSize = 12.sp) }
                        OutlinedButton(onClick = {
                            val mapIntent = Intent(Intent.ACTION_VIEW, Uri.parse(g.mapsUrl)).apply { setPackage("com.google.android.apps.maps") }
                            runCatching { ctx.startActivity(mapIntent) }.onFailure {
                                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(g.mapsUrl)))
                            }
                        }, contentPadding = PaddingValues(12.dp, 6.dp)) { Text("Google Maps", fontSize = 12.sp) }
                    }
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun RoadsideSosScreen(repo: MotRepository, vehicles: List<VehicleRecord>) {
    val ctx = LocalContext.current
    var loc by remember { mutableStateOf("Tap 'Get GPS' to read coordinates") }
    var dialUnlocked by remember { mutableStateOf(false) }
    var slidePos by remember { mutableFloatStateOf(0f) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { p ->
        val ok = p[Manifest.permission.ACCESS_FINE_LOCATION] == true || p[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        loc = if (ok) readGps(ctx) else "Location permission denied"
    }
    LaunchedEffect(Unit) { if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) loc = readGps(ctx) }
    val car = vehicles.firstOrNull()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), modifier = Modifier.fillMaxWidth().border(1.dp, StatusRed, RoundedCornerShape(12.dp))) {
                Column(Modifier.padding(14.dp)) {
                    Text("Roadside Recovery Card", fontWeight = FontWeight.Bold, color = StatusRed, fontSize = 16.sp)
                    Text(loc, fontFamily = FontFamily.Monospace, color = Color.White, fontSize = 13.sp)
                    car?.let { Text("Reg: ${it.vrm} (${it.makeModel})", color = Color(0xFFCBD5E1), fontSize = 12.sp) }; Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }) { Text("Get GPS") }
                        OutlinedButton(onClick = { val cb = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager; cb.setPrimaryClip(ClipData.newPlainText("SOS", "$loc | ${car?.vrm ?: ""}")); Toast.makeText(ctx, "Copied", Toast.LENGTH_SHORT).show() }) { Text("Copy") }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), modifier = Modifier.fillMaxWidth().border(1.dp, if (dialUnlocked) StatusGreen else StatusRed.copy(alpha = 0.6f), RoundedCornerShape(12.dp))) {
                Column(Modifier.padding(12.dp)) {
                    if (!dialUnlocked) {
                        Text("Slide to unlock emergency & breakdown dialing", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = StatusAmber)
                        Slider(
                            value = slidePos,
                            onValueChange = {
                                slidePos = it
                                if (it >= 0.88f) { dialUnlocked = true; slidePos = 1f }
                            },
                            onValueChangeFinished = { if (!dialUnlocked) slidePos = 0f },
                            colors = SliderDefaults.colors(thumbColor = StatusRed, activeTrackColor = StatusRed, inactiveTrackColor = Color(0xFF1F2937))
                        )
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Dialing Unlocked — Tap any number below", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = StatusGreen)
                            TextButton(onClick = { dialUnlocked = false; slidePos = 0f }) { Text("Lock", color = StatusRed, fontSize = 12.sp) }
                        }
                    }
                }
            }
        }
        items(repo.getBreakdownContacts()) { c ->
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBg),
                modifier = Modifier.fillMaxWidth().clickable {
                    if (dialUnlocked) ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${c.phone}")))
                    else Toast.makeText(ctx, "Slide the safety bar above to unlock dialing", Toast.LENGTH_SHORT).show()
                }
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(c.name, fontWeight = FontWeight.Bold, color = if (c.isEmergency) StatusRed else Color.White)
                        Text(c.subtitle, fontSize = 12.sp, color = Color(0xFF94A3B8))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(c.phone, color = if (dialUnlocked) AccentBlue else Color(0xFF64748B), fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(6.dp))
                        Icon(if (dialUnlocked) Icons.Default.Call else Icons.Default.Lock, null, tint = if (dialUnlocked) StatusGreen else Color(0xFF64748B), modifier = Modifier.size(16.dp))
                    }
    item {
        val evPrefs = remember { ctx.getSharedPreferences("motpulse_evidence", Context.MODE_PRIVATE) }
        var evGps by remember { mutableStateOf(evPrefs.getString("gps", "") ?: "") }
        var wName by remember { mutableStateOf(evPrefs.getString("w_name", "") ?: "") }
        var wAddr by remember { mutableStateOf(evPrefs.getString("w_addr", "") ?: "") }
        var wTel by remember { mutableStateOf(evPrefs.getString("w_tel", "") ?: "") }
        var otherIns by remember { mutableStateOf(evPrefs.getString("other_ins", "") ?: "") }
        val evDir = remember { File(ctx.externalCacheDir, "accident_evidence").apply { mkdirs() } }
        var photos by remember { mutableStateOf(evDir.listFiles()?.sortedByDescending { it.lastModified() }?.map { it.name } ?: emptyList()) }
        val cam = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) { photos = evDir.listFiles()?.sortedByDescending { it.lastModified() }?.map { it.name } ?: emptyList(); Toast.makeText(ctx, "Photo saved", Toast.LENGTH_SHORT).show() } }
        val gpsPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { p -> if (p[Manifest.permission.ACCESS_FINE_LOCATION] == true || p[Manifest.permission.ACCESS_COARSE_LOCATION] == true) { evGps = readGps(ctx); evPrefs.edit().putString("gps", evGps).apply() } }
        Card(colors = CardDefaults.cardColors(containerColor = CardBg), modifier = Modifier.fillMaxWidth().border(1.dp, StatusAmber.copy(alpha = 0.6f), RoundedCornerShape(12.dp))) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("📁 Accident Evidence Folder", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = StatusAmber)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { val f = File(evDir, "EVIDENCE_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.UK).format(Date())}.jpg"); cam.launch(androidx.core.content.FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)) }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = AccentBlue, contentColor = Color.Black)) { Text("📷 Camera (${photos.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    OutlinedButton(onClick = { gpsPerm.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }, modifier = Modifier.weight(1f)) { Text("📍 GPS", fontSize = 12.sp) }
                }
                if (evGps.isNotBlank()) Text("GPS: $evGps", fontSize = 12.sp, color = StatusGreen, fontWeight = FontWeight.SemiBold)
                if (photos.isNotEmpty()) Text("Photos: ${photos.joinToString()}", fontSize = 11.sp, color = Color(0xFFCBD5E1))
                OutlinedTextField(wName, { wName = it; evPrefs.edit().putString("w_name", it).apply() }, label = { Text("Witness Name(s)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(wAddr, { wAddr = it; evPrefs.edit().putString("w_addr", it).apply() }, label = { Text("Witness Address") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(wTel, { wTel = it; evPrefs.edit().putString("w_tel", it).apply() }, label = { Text("Witness Telephone") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(otherIns, { otherIns = it; evPrefs.edit().putString("other_ins", it).apply() }, label = { Text("Other Driver Insurance / Policy No.") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "MOTPulse Accident Evidence\nGPS: ${evGps.ifBlank { loc }}\nPhotos: ${photos.joinToString()}\nWitness: $wName\nAddress: $wAddr\nTel: $wTel\nOther Insurance: $otherIns") }, "Share Evidence")) }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = StatusGreen, contentColor = Color.Black)) { Text("Share Evidence", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    if (photos.isNotEmpty()) OutlinedButton(onClick = { val uri = androidx.core.content.FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", File(evDir, photos.first())); ctx.startActivity(Intent(Intent.ACTION_VIEW).apply { setDataAndType(uri, "image/*"); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }) }) { Text("View Photo", fontSize = 12.sp) }
                }
            }
        }
    }
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
private fun getLastLocation(ctx: Context): Location? = runCatching {
    val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER).mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.minByOrNull { it.accuracy }
}.getOrNull()

@SuppressLint("MissingPermission")
private suspend fun getFreshLocation(ctx: Context): Location? {
    getLastLocation(ctx)?.let { return it }
    return kotlinx.coroutines.withTimeoutOrNull(6000L) {
        kotlinx.coroutines.suspendCancellableCoroutine { cont ->
            val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val listener = object : LocationListener { override fun onLocationChanged(l: Location) { lm.removeUpdates(this); if (cont.isActive) cont.resume(l) {} } }
            val prov = when { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER; lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER; else -> null }
            if (prov != null) { lm.requestLocationUpdates(prov, 0L, 0f, listener, android.os.Looper.getMainLooper()); cont.invokeOnCancellation { lm.removeUpdates(listener) } }
            else if (cont.isActive) cont.resume(null) {}
        }
    }
}

@SuppressLint("MissingPermission")
private fun readGps(ctx: Context): String {
    val best = getLastLocation(ctx)
    return if (best != null) "Lat: %.5f, Lon: %.5f (±%.0fm)".format(best.latitude, best.longitude, best.accuracy) else "Acquiring GPS fix..."
}
