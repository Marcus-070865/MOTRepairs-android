package com.beacon.motorrepairs

import android.Manifest
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun AccidentEvidenceCard(fallbackLoc: String, onCaptureGps: () -> String) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("motpulse_evidence", Context.MODE_PRIVATE) }
    var evGps by remember { mutableStateOf(prefs.getString("gps", "") ?: "") }
    var wName by remember { mutableStateOf(prefs.getString("w_name", "") ?: "") }
    var wAddr by remember { mutableStateOf(prefs.getString("w_addr", "") ?: "") }
    var wTel by remember { mutableStateOf(prefs.getString("w_tel", "") ?: "") }
    var otherIns by remember { mutableStateOf(prefs.getString("other_ins", "") ?: "") }
    val evDir = remember { File(ctx.externalCacheDir, "accident_evidence").apply { mkdirs() } }
    var photos by remember { mutableStateOf(evDir.listFiles()?.sortedByDescending { it.lastModified() }?.map { it.name } ?: emptyList()) }
    val cam = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) { photos = evDir.listFiles()?.sortedByDescending { it.lastModified() }?.map { it.name } ?: emptyList(); Toast.makeText(ctx, "Photo saved", Toast.LENGTH_SHORT).show() }
    }
    val gpsPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { p ->
        if (p[Manifest.permission.ACCESS_FINE_LOCATION] == true || p[Manifest.permission.ACCESS_COARSE_LOCATION] == true) { evGps = onCaptureGps(); prefs.edit().putString("gps", evGps).apply() }
    }
    Card(colors = CardDefaults.cardColors(containerColor = CardBg), modifier = Modifier.fillMaxWidth().border(1.dp, StatusAmber.copy(alpha = 0.6f), RoundedCornerShape(12.dp))) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("📁 Accident Evidence Folder", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = StatusAmber)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = { val f = File(evDir, "EVIDENCE_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.UK).format(Date())}.jpg"); cam.launch(FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)) }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = AccentBlue, contentColor = Color.Black)) { Text("📷 Camera (${photos.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                OutlinedButton(onClick = { gpsPerm.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }, modifier = Modifier.weight(1f)) { Text("📍 Stamp GPS", fontSize = 12.sp) }
            }
            if (evGps.isNotBlank()) Text("GPS: $evGps", fontSize = 12.sp, color = StatusGreen, fontWeight = FontWeight.SemiBold)
            if (photos.isNotEmpty()) Text("Photos: ${photos.joinToString()}", fontSize = 11.sp, color = Color(0xFFCBD5E1))
            OutlinedTextField(wName, { wName = it; prefs.edit().putString("w_name", it).apply() }, label = { Text("Witness Name(s)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(wAddr, { wAddr = it; prefs.edit().putString("w_addr", it).apply() }, label = { Text("Witness Address") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(wTel, { wTel = it; prefs.edit().putString("w_tel", it).apply() }, label = { Text("Witness Telephone") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(otherIns, { otherIns = it; prefs.edit().putString("other_ins", it).apply() }, label = { Text("Other Driver Insurance / Policy No.") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "MOTBeacon Accident Evidence\nGPS: ${evGps.ifBlank { fallbackLoc }}\nPhotos: ${photos.joinToString()}\nWitness: $wName\nAddress: $wAddr\nTel: $wTel\nOther Insurance: $otherIns") }, "Share Evidence")) }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = StatusGreen, contentColor = Color.Black)) { Text("Share Evidence", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                if (photos.isNotEmpty()) OutlinedButton(onClick = { val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", File(evDir, photos.first())); ctx.startActivity(Intent(Intent.ACTION_VIEW).apply { setDataAndType(uri, "image/*"); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }) }) { Text("View Photo", fontSize = 12.sp) }
            }
        }
    }
}
