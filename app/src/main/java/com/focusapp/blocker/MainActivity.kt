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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale

data class InstalledApp(val name: String, val packageName: String)

class MainActivity : ComponentActivity() {

    private val serviceEnabledState = mutableStateOf(false)
    private val resumeTick = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FocusShieldApp(
                serviceEnabled = serviceEnabledState.value,
                resumeTick = resumeTick.intValue,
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
        BlockerPrefs.completeFocusSessionIfNeeded(this)
        resumeTick.intValue += 1
    }
}

@Composable
fun FocusShieldApp(
    serviceEnabled: Boolean,
    resumeTick: Int,
    onOpenAccessibility: () -> Unit
) {
    val context = LocalContext.current
    val bgDark = Color(0xFF0A0A10)
    val cardDark = Color(0xFF151522)
    val accent = Color(0xFF7C4DFF)
    val green = Color(0xFF34D399)
    val red = Color(0xFFEF4444)
    val textPrimary = Color(0xFFF3F4F6)
    val textMuted = Color(0xFF9CA3AF)

    var selectedMinutes by remember { mutableIntStateOf(25) }
    var isRunning by remember { mutableStateOf(BlockerPrefs.isFocusActive(context)) }
    var remainingSeconds by remember {
        mutableIntStateOf(
            if (BlockerPrefs.isFocusActive(context)) BlockerPrefs.getRemainingSeconds(context)
            else 25 * 60
        )
    }
    var strictMode by remember { mutableStateOf(BlockerPrefs.isStrictMode(context)) }
    var youtubeMode by remember { mutableStateOf(BlockerPrefs.getYouTubeMode(context)) }
    var instagramMode by remember { mutableStateOf(BlockerPrefs.getInstagramMode(context)) }
    var blockedApps by remember { mutableStateOf(BlockerPrefs.getBlockedApps(context)) }
    var blockedToday by remember { mutableIntStateOf(BlockerPrefs.getBlockedCountToday(context)) }
    var focusMinutesToday by remember { mutableIntStateOf(BlockerPrefs.getFocusMinutesToday(context)) }

    var searchQuery by remember { mutableStateOf("") }
    var installedApps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    var loadingApps by remember { mutableStateOf(true) }

    LaunchedEffect(resumeTick) {
        BlockerPrefs.completeFocusSessionIfNeeded(context)
        isRunning = BlockerPrefs.isFocusActive(context)
        remainingSeconds = if (isRunning) BlockerPrefs.getRemainingSeconds(context) else selectedMinutes * 60
        blockedToday = BlockerPrefs.getBlockedCountToday(context)
        focusMinutesToday = BlockerPrefs.getFocusMinutesToday(context)
    }

    LaunchedEffect(isRunning) {
        while (isRunning) {
            val secs = BlockerPrefs.getRemainingSeconds(context)
            remainingSeconds = secs
            if (secs <= 0) {
                BlockerPrefs.completeFocusSessionIfNeeded(context)
                isRunning = false
                remainingSeconds = selectedMinutes * 60
                focusMinutesToday = BlockerPrefs.getFocusMinutesToday(context)
                break
            }
            delay(1000L)
        }
    }

    LaunchedEffect(Unit) {
        val apps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolved = pm.queryIntentActivities(intent, 0)
            resolved
                .map { info ->
                    InstalledApp(
                        name = info.loadLabel(pm).toString(),
                        packageName = info.activityInfo.packageName
                    )
                }
                .distinctBy { it.packageName }
                .filter {
                    it.packageName != context.packageName &&
                        it.packageName != BlockerPrefs.PKG_YOUTUBE &&
                        it.packageName != BlockerPrefs.PKG_INSTAGRAM
                }
                .sortedBy { it.name.lowercase(Locale.US) }
        }
        installedApps = apps
        loadingApps = false
    }

    val filteredApps = remember(installedApps, searchQuery, blockedApps) {
        val q = searchQuery.trim().lowercase(Locale.US)
        installedApps
            .filter { q.isEmpty() || it.name.lowercase(Locale.US).contains(q) }
            .sortedByDescending { it.packageName in blockedApps }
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
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "FocusShield",
                color = textPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "v2.0",
                color = accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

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
                        color = if (serviceEnabled) green else Color(0xFFF87171),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = if (serviceEnabled) "Protecting your focus" else "Enable Accessibility permission",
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardDark),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "$blockedToday",
                        color = green,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Blocked today",
                        color = textMuted,
                        fontSize = 12.sp
                    )
                }
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = cardDark),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "${focusMinutesToday}m",
                        color = accent,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Focused today",
                        color = textMuted,
                        fontSize = 12.sp
                    )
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
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (isRunning) {
                        if (strictMode) "STRICT FOCUS LOCKED" else "DEEP FOCUS MODE"
                    } else "READY TO FOCUS",
                    color = if (isRunning && strictMode) red else accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )

                Text(
                    text = formattedTime,
                    color = textPrimary,
                    fontSize = 56.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(1, 15, 25, 45, 60).forEach { mins ->
                        OutlinedButton(
                            onClick = {
                                if (!isRunning) {
                                    selectedMinutes = mins
                                    remainingSeconds = mins * 60
                                }
                            },
                            enabled = !isRunning,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "${mins}m",
                                fontSize = 12.sp,
                                color = if (selectedMinutes == mins) accent else textMuted
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Strict Mode",
                            color = textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Locks Stop & Reset until timer ends",
                            color = textMuted,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = strictMode,
                        enabled = !isRunning,
                        onCheckedChange = {
                            strictMode = it
                            BlockerPrefs.setStrictMode(context, it)
                        }
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val stopLocked = isRunning && strictMode
                    Button(
                        onClick = {
                            if (!isRunning) {
                                BlockerPrefs.startFocusSession(context, selectedMinutes)
                                remainingSeconds = selectedMinutes * 60
                                isRunning = true
                            } else if (!strictMode) {
                                BlockerPrefs.stopFocusSession(context)
                                isRunning = false
                                remainingSeconds = selectedMinutes * 60
                            }
                        },
                        enabled = !stopLocked,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRunning) red else accent
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text(
                            text = when {
                                stopLocked -> "Locked"
                                isRunning -> "Stop Focus"
                                else -> "Start Focus"
                            },
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (!stopLocked) {
                                BlockerPrefs.stopFocusSession(context)
                                isRunning = false
                                remainingSeconds = selectedMinutes * 60
                            }
                        },
                        enabled = !stopLocked,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(50.dp)
                    ) {
                        Text("Reset", color = if (stopLocked) textMuted else textPrimary)
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = cardDark),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Smart Video Controls",
                    color = textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                )
                Text(
                    text = "Shorts/Reels Only works 24/7. Full App blocks during Focus.",
                    color = textMuted,
                    fontSize = 12.sp
                )

                ModeSelectorRow(
                    title = "YouTube",
                    selectedMode = youtubeMode,
                    partialLabel = "Shorts Only",
                    accent = accent,
                    textPrimary = textPrimary,
                    textMuted = textMuted,
                    onSelect = { mode ->
                        youtubeMode = mode
                        BlockerPrefs.setYouTubeMode(context, mode)
                    }
                )

                HorizontalDivider(color = Color(0xFF252538))

                ModeSelectorRow(
                    title = "Instagram",
                    selectedMode = instagramMode,
                    partialLabel = "Reels Only",
                    accent = accent,
                    textPrimary = textPrimary,
                    textMuted = textMuted,
                    onSelect = { mode ->
                        instagramMode = mode
                        BlockerPrefs.setInstagramMode(context, mode)
                    }
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = cardDark),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Other Apps Blocked During Focus",
                        color = textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "${blockedApps.size} selected",
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search installed apps...", color = textMuted, fontSize = 14.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = textPrimary,
                        unfocusedTextColor = textPrimary,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Color(0xFF2D2D44)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (loadingApps) {
                    Text(
                        text = "Loading installed apps...",
                        color = textMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else if (filteredApps.isEmpty()) {
                    Text(
                        text = "No matching apps found.",
                        color = textMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    filteredApps.forEach { app -> val isChecked = app.packageName in blockedApps
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = app.name,
                                color = textPrimary,
                                fontSize = 15.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    val updated = if (checked) {
                                        blockedApps + app.packageName
                                    } else {
                                        blockedApps - app.packageName
                                    }
                                    blockedApps = updated
                                    BlockerPrefs.setBlockedApps(context, updated)
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun ModeSelectorRow(
    title: String,
    selectedMode: String,
    partialLabel: String,
    accent: Color,
    textPrimary: Color,
    textMuted: Color,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            color = textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val options = listOf(
                BlockerPrefs.MODE_OFF to "Off",
                BlockerPrefs.MODE_PARTIAL to partialLabel,
                BlockerPrefs.MODE_FULL to "Full App"
            )
            options.forEach { (mode, label) ->
                val isSelected = selectedMode == mode
                Button(
                    onClick = { onSelect(mode) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) accent else Color(0xFF222236)
                    ),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) Color.White else textMuted,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}