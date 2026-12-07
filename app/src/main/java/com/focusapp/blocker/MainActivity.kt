package com.focusapp.blocker

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val serviceEnabledState = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FocusShieldApp(
                serviceEnabled = serviceEnabledState.value,
                onOpenAccessibility = {
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )
        serviceEnabledState.value = enabledServices?.contains(packageName) == true
    }
}

@Composable
fun FocusShieldApp(
    serviceEnabled: Boolean,
    onOpenAccessibility: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val bgDark = Color(0xFF0A0A10)
    val cardDark = Color(0xFF151522)
    val accent = Color(0xFF7C4DFF)
    val textPrimary = Color(0xFFF3F4F6)
    val textMuted = Color(0xFF9CA3AF)

    var selectedMinutes by remember { mutableIntStateOf(25) }
    var remainingSeconds by remember { mutableIntStateOf(25 * 60) }
    var isRunning by remember { mutableStateOf(BlockerPrefs.isFocusActive(context)) }
    var blockShorts by remember { mutableStateOf(BlockerPrefs.isBlockShortsEnabled(context)) }
    var blockedApps by remember { mutableStateOf(BlockerPrefs.getBlockedApps(context)) }

    LaunchedEffect(isRunning, remainingSeconds) {
        if (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
        } else if (isRunning && remainingSeconds == 0) {
            isRunning = false
            BlockerPrefs.setFocusActive(context, false)
        }
    }

    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    val formattedTime = String.format(Locale.US, "%02d:%02d", minutes, seconds)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgDark)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "FocusShield",
            color = textPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (serviceEnabled) Color(0xFF122B22) else Color(0xFF2B1419)
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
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
                        text = if (serviceEnabled) "Blocker Engine: Active" else "Blocker Engine: Off",
                        color = if (serviceEnabled) Color(0xFF34D399) else Color(0xFFF87171),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = if (serviceEnabled) "Ready to block distractions" else "Enable Accessibility permission",
                        color = textMuted,
                        fontSize = 12.sp
                    )
                }
                if (!serviceEnabled) {
                    Button(
                        onClick = onOpenAccessibility,
                        colors = ButtonDefaults.buttonColors(containerColor = accent)
                    ) {
                        Text("Enable", color = Color.White)
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = cardDark),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = if (isRunning) "DEEP FOCUS MODE" else "READY TO FOCUS",
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )

                Text(
                    text = formattedTime,
                    color = textPrimary,
                    fontSize = 58.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 25, 45).forEach { mins ->
                        OutlinedButton(
                            onClick = {
                                if (!isRunning) {
                                    selectedMinutes = mins
                                    remainingSeconds = mins * 60
                                }
                            },
                            enabled = !isRunning
                        ) {
                            Text("${mins}m", color = if (selectedMinutes == mins) accent else textMuted)
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = {
                            isRunning = !isRunning
                            BlockerPrefs.setFocusActive(context, isRunning)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRunning) Color(0xFFEF4444) else accent
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text(
                            text = if (isRunning) "Stop Focus" else "Start Focus",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            isRunning = false
                            BlockerPrefs.setFocusActive(context, false)
                            remainingSeconds = selectedMinutes * 60
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(50.dp)
                    ) {
                        Text("Reset", color = textPrimary)
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = cardDark),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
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
                        text = "Block Reels & Shorts",
                        color = textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "Keeps YouTube & Instagram DMs usable",
                        color = textMuted,
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = blockShorts,
                    onCheckedChange = {
                        blockShorts = it
                        BlockerPrefs.setBlockShortsEnabled(context, it)
                    }
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = cardDark),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Apps Blocked During Focus",
                    color = textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                BlockerPrefs.defaultApps.forEach { (appName, pkgName) ->
                    val isChecked = pkgName in blockedApps
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = appName, color = textPrimary, fontSize = 15.sp)
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checked ->
                                val updated = if (checked) blockedApps + pkgName else blockedApps - pkgName
                                blockedApps = updated
                                BlockerPrefs.setBlockedApps(context, updated)
                            }
                        )
                    }
                }
            }
        }
    }
}
