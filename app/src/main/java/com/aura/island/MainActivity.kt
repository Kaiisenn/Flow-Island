package com.aura.island

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.aura.island.data.IslandSettings
import com.aura.island.data.IslandSettingsStore
import com.aura.island.service.IslandEventHub
import com.aura.island.service.IslandOverlayService
import com.aura.island.ui.AuraAmber
import com.aura.island.ui.AuraBlack
import com.aura.island.ui.AuraCyan
import com.aura.island.ui.AuraGreen
import com.aura.island.ui.AuraIslandTheme
import com.aura.island.ui.AuraMuted
import com.aura.island.ui.AuraSurface
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val settingsStore by lazy { IslandSettingsStore(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AuraIslandTheme {
                val settings by settingsStore.settings.collectAsState(initial = IslandSettings())
                AuraIslandApp(
                    settings = settings,
                    startOverlay = ::startOverlay,
                    stopOverlay = ::stopOverlay,
                    requestPermission = ::requestPermission,
                    saveOnboarding = { lifecycleScope.launch { settingsStore.completeOnboarding() } },
                    saveStyle = { lifecycleScope.launch { settingsStore.setStyle(it) } },
                    saveSpring = { lifecycleScope.launch { settingsStore.setSpring(it) } },
                    saveRefraction = { lifecycleScope.launch { settingsStore.setRefraction(it) } },
                    saveDistortion = { lifecycleScope.launch { settingsStore.setDistortion(it) } },
                    saveMotionBlur = { lifecycleScope.launch { settingsStore.setMotionBlur(it) } },
                    saveLowEnd = { lifecycleScope.launch { settingsStore.setLowEndAuto(it) } },
                    saveEffect = { name, enabled ->
                        lifecycleScope.launch { settingsStore.toggleEffect(name, enabled) }
                    },
                    saveModule = { name, enabled ->
                        lifecycleScope.launch { settingsStore.toggleModule(name, enabled) }
                    },
                    importSettings = { settingsStore.importSettings(it) },
                )
            }
        }
    }

    @Composable
    private fun AuraIslandApp(
        settings: IslandSettings,
        startOverlay: () -> Unit,
        stopOverlay: () -> Unit,
        requestPermission: (PermissionKind) -> Unit,
        saveOnboarding: () -> Unit,
        saveStyle: (String) -> Unit,
        saveSpring: (String) -> Unit,
        saveRefraction: (Float) -> Unit,
        saveDistortion: (Float) -> Unit,
        saveMotionBlur: (Boolean) -> Unit,
        saveLowEnd: (Boolean) -> Unit,
        saveEffect: (String, Boolean) -> Unit,
        saveModule: (String, Boolean) -> Unit,
        importSettings: suspend (String) -> Unit,
    ) {
        val scope = rememberCoroutineScope()
        val snackbar = remember { SnackbarHostState() }
        var appFilter by rememberSaveable { mutableStateOf("") }
        var jsonInput by rememberSaveable { mutableStateOf("") }
        var showJson by rememberSaveable { mutableStateOf(false) }
        var overlayRunning by rememberSaveable { mutableStateOf(false) }
        var selectedActivity by rememberSaveable { mutableStateOf("Idle") }
        var dismissed by rememberSaveable { mutableStateOf(false) }

        Box(Modifier.fillMaxSize().background(AuraBlack)) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(
                    horizontal = 20.dp,
                    vertical = 22.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Header()
                if (!settings.onboardingComplete) {
                    Onboarding(
                        requestPermission = requestPermission,
                        onContinue = saveOnboarding,
                    )
                } else {
                    DashboardSection(title = "Live island") {
                        IslandPreview(
                            activity = if (dismissed) "Dismissed" else selectedActivity,
                            style = settings.glassStyle,
                            onTap = { selectedActivity = nextActivity(selectedActivity); dismissed = false },
                            onSwipe = { delta ->
                                if (delta < 0) dismissed = true
                                else {
                                    selectedActivity = nextActivity(selectedActivity)
                                    dismissed = false
                                }
                            },
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    startOverlay()
                                    overlayRunning = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AuraCyan),
                            ) {
                                Text(if (overlayRunning) "Restart overlay" else "Start overlay", color = AuraBlack)
                            }
                            OutlinedButton(onClick = {
                                stopOverlay()
                                overlayRunning = false
                            }) { Text("Stop") }
                        }
                        Text(
                            "Swipe the preview to switch activities. The overlay needs display-over-other-apps access.",
                            color = AuraMuted,
                            fontSize = 12.sp,
                        )
                    }

                    DashboardSection(title = "Activity playground") {
                        Text("Tap a scenario to preview an island event.", color = AuraMuted, fontSize = 13.sp)
                        val scenarios = listOf(
                            "Call" to ("Incoming call" to "Maya · Swipe to answer"),
                            "Music + lyrics" to ("Now playing" to "Midnight City · M83"),
                            "Charging" to ("Fast charging" to "27 W · 42 minutes left"),
                            "Face unlock" to ("Unlocked" to "Face recognition"),
                            "Snow" to ("Snowfall" to "Ambient effect enabled"),
                        )
                        scenarios.chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { (label, event) ->
                                    OutlinedButton(
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            selectedActivity = label
                                            dismissed = false
                                            IslandEventHub.post(event.first, event.second)
                                        },
                                    ) { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }

                    DashboardSection(title = "Appearance & shader studio") {
                        Text("Glass material", color = AuraMuted, fontSize = 13.sp)
                        ChoiceRow(
                            choices = listOf("OLED Black", "Dark Glass", "Adaptive Art", "Neon Rim", "Minimal"),
                            selected = settings.glassStyle,
                            onSelect = saveStyle,
                        )
                        SettingSlider("Refraction index", settings.refraction, saveRefraction)
                        SettingSlider("Distortion", settings.distortion, saveDistortion)
                        Text(
                            "AGSL liquid-glass rendering is enabled on Android 13+. Older devices use a clean glass fallback.",
                            color = AuraMuted,
                            fontSize = 12.sp,
                        )
                    }

                    DashboardSection(title = "Physics lab") {
                        ChoiceRow(
                            choices = listOf("iOS 27", "OriginOS 7", "ColorOS 17", "Liquid Jelly", "Snappy", "Custom"),
                            selected = settings.springPreset,
                            onSelect = saveSpring,
                        )
                        Text("iOS 27 preset · damping 0.85 · stiffness 420", color = AuraMuted, fontSize = 12.sp)
                        SettingToggle("Velocity motion blur", settings.motionBlur, saveMotionBlur)
                        SettingToggle("Low-end auto optimizer", settings.lowEndAuto, saveLowEnd)
                    }

                    DashboardSection(title = "Effects & modules") {
                        Text("Ambient effects", color = AuraMuted, fontSize = 13.sp)
                        val effects = listOf("Snowfall", "Rain", "Aurora", "Sparkles", "Music Pulse", "Cyber Grid")
                        effects.chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                row.forEach { name ->
                                    SettingToggle(
                                        name,
                                        name in settings.effects,
                                        { saveEffect(name, it) },
                                        Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                        Text("Live activity modules", color = AuraMuted, fontSize = 13.sp)
                        listOf(
                            "Calls", "Media", "Navigation", "Delivery", "Timers",
                            "Flashlight", "Clipboard", "Privacy dots",
                        ).chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                row.forEach { name ->
                                    SettingToggle(
                                        name,
                                        name in settings.modules,
                                        { saveModule(name, it) },
                                        Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    DashboardSection(title = "App filter") {
                        OutlinedTextField(
                            value = appFilter,
                            onValueChange = { appFilter = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Package names to exclude") },
                            placeholder = { Text("com.example.app, one per line") },
                            minLines = 2,
                        )
                        Text("Filtering rules stay on this device.", color = AuraMuted, fontSize = 12.sp)
                    }

                    DashboardSection(title = "Permission health") {
                        listOf(
                            PermissionKind.OVERLAY,
                            PermissionKind.NOTIFICATIONS,
                            PermissionKind.NOTIFICATION_ACCESS,
                            PermissionKind.ACCESSIBILITY,
                            PermissionKind.BATTERY,
                            PermissionKind.BLUETOOTH,
                        ).forEach { kind ->
                            PermissionRow(kind, isGranted(kind), requestPermission)
                        }
                        Text(
                            "Shizuku is optional. Status-bar changes are not applied automatically.",
                            color = AuraMuted,
                            fontSize = 12.sp,
                        )
                    }

                    DashboardSection(title = "JSON backup & restore") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { showJson = !showJson }) {
                                Text(if (showJson) "Hide backup" else "Show JSON backup")
                            }
                            OutlinedButton(onClick = {
                                scope.launch {
                                    try {
                                        importSettings(jsonInput)
                                        snackbar.showSnackbar("Settings imported")
                                    } catch (error: org.json.JSONException) {
                                        snackbar.showSnackbar("Invalid settings JSON: ${error.message ?: "check the format"}")
                                    } catch (error: IllegalArgumentException) {
                                        snackbar.showSnackbar("Could not import settings: ${error.message ?: "invalid value"}")
                                    }
                                }
                            }) { Text("Restore") }
                        }
                        if (showJson) {
                            val exported = IslandSettingsStore.export(settings)
                            Text(exported, color = AuraCyan, fontSize = 11.sp)
                            OutlinedTextField(
                                value = jsonInput,
                                onValueChange = { jsonInput = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Paste backup JSON") },
                                minLines = 3,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
            SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }

    private fun isGranted(kind: PermissionKind): Boolean = when (kind) {
        PermissionKind.OVERLAY -> Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)
        PermissionKind.NOTIFICATIONS -> Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        PermissionKind.NOTIFICATION_ACCESS -> Settings.Secure.getString(
            contentResolver,
            "enabled_notification_listeners",
        )?.contains(packageName) == true
        PermissionKind.ACCESSIBILITY -> Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        )?.contains(packageName) == true
        PermissionKind.BATTERY -> (getSystemService(POWER_SERVICE) as PowerManager)
            .isIgnoringBatteryOptimizations(packageName)
        PermissionKind.BLUETOOTH -> Build.VERSION.SDK_INT < 31 ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    private fun startOverlay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            requestPermission(PermissionKind.OVERLAY)
            return
        }
        ContextCompat.startForegroundService(this, Intent(this, IslandOverlayService::class.java))
    }

    private fun stopOverlay() {
        stopService(Intent(this, IslandOverlayService::class.java))
    }

    private fun requestPermission(kind: PermissionKind) {
        when (kind) {
            PermissionKind.OVERLAY -> startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")),
            )
            PermissionKind.NOTIFICATIONS -> if (Build.VERSION.SDK_INT >= 33) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 81)
            } else {
                    startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
            PermissionKind.NOTIFICATION_ACCESS ->
                    startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            PermissionKind.ACCESSIBILITY -> startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            PermissionKind.BATTERY -> {
                val power = getSystemService(POWER_SERVICE) as PowerManager
                if (!power.isIgnoringBatteryOptimizations(packageName)) {
                    startActivity(
                        Intent(
                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:$packageName"),
                        ),
                    )
                }
            }
            PermissionKind.BLUETOOTH -> if (Build.VERSION.SDK_INT >= 31) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 82)
            }
        }
    }
}

private enum class PermissionKind(val title: String, val detail: String) {
    OVERLAY("Display over apps", "Required to show the floating island"),
    NOTIFICATIONS("Notifications", "Android 13+ notification permission"),
    NOTIFICATION_ACCESS("Notification access", "Show selected notification events"),
    ACCESSIBILITY("Accessibility service", "Optional window-change signals"),
    BATTERY("Battery optimization", "Allow reliable background updates"),
    BLUETOOTH("Bluetooth", "Read connected audio-device state"),
}

@Composable
private fun Header() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text("AURA", color = AuraCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Text("Island", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        }
        Text("●  LIVE EXPERIENCE", color = AuraMuted, fontSize = 10.sp, letterSpacing = 1.sp)
    }
}

@Composable
private fun Onboarding(
    requestPermission: (PermissionKind) -> Unit,
    onContinue: () -> Unit,
) {
    val transition = rememberInfiniteTransition(label = "hello draw")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Restart),
        label = "hello path",
    )
    DashboardSection(title = "Welcome to AuraIsland") {
        Canvas(Modifier.fillMaxWidth().height(104.dp)) {
            val path = android.graphics.Path().apply {
                moveTo(size.width * 0.15f, size.height * 0.72f)
                cubicTo(size.width * 0.19f, size.height * 0.18f, size.width * 0.25f, size.height * 0.9f, size.width * 0.29f, size.height * 0.53f)
                cubicTo(size.width * 0.31f, size.height * 0.29f, size.width * 0.35f, size.height * 0.3f, size.width * 0.34f, size.height * 0.7f)
                cubicTo(size.width * 0.39f, size.height * 0.41f, size.width * 0.45f, size.height * 0.38f, size.width * 0.43f, size.height * 0.64f)
                cubicTo(size.width * 0.4f, size.height * 0.88f, size.width * 0.52f, size.height * 0.82f, size.width * 0.54f, size.height * 0.56f)
                cubicTo(size.width * 0.58f, size.height * 0.28f, size.width * 0.62f, size.height * 0.36f, size.width * 0.59f, size.height * 0.69f)
                cubicTo(size.width * 0.67f, size.height * 0.43f, size.width * 0.73f, size.height * 0.42f, size.width * 0.7f, size.height * 0.65f)
                cubicTo(size.width * 0.67f, size.height * 0.87f, size.width * 0.8f, size.height * 0.79f, size.width * 0.82f, size.height * 0.52f)
            }
            val measure = android.graphics.PathMeasure(path, false)
            val partial = android.graphics.Path()
            measure.getSegment(0f, measure.length * progress, partial, true)
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.rgb(0, 229, 255)
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = 3.2f * density
                strokeCap = android.graphics.Paint.Cap.ROUND
                strokeJoin = android.graphics.Paint.Join.ROUND
            }
            drawContext.canvas.nativeCanvas.drawPath(partial, paint)
        }
        Text("Your glanceable space, shaped by you.", color = AuraMuted, fontSize = 14.sp)
        Text("Set up permissions when you need them.", color = Color.White, fontSize = 16.sp)
        listOf(PermissionKind.OVERLAY, PermissionKind.NOTIFICATION_ACCESS, PermissionKind.ACCESSIBILITY)
            .forEach { kind -> PermissionRow(kind, false, requestPermission) }
        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = onContinue,
            colors = ButtonDefaults.buttonColors(containerColor = AuraCyan),
            shape = CircleShape,
        ) {
            Text("→", color = AuraBlack, fontSize = 21.sp)
            Spacer(Modifier.width(10.dp))
            Text("Enter dashboard", color = AuraBlack, fontWeight = FontWeight.Bold)
        }
        Text("You can change permissions any time in Android Settings.", color = AuraMuted, fontSize = 11.sp)
    }
}

@Composable
private fun DashboardSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = AuraSurface),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(17.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = {
                Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                content()
            },
        )
    }
}

@Composable
private fun IslandPreview(
    activity: String,
    style: String,
    onTap: () -> Unit,
    onSwipe: (Float) -> Unit,
) {
    val transition = rememberInfiniteTransition(label = "island pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.98f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "island size",
    )
    var dragAmount by remember { mutableStateOf(0f) }
    Box(
        modifier = Modifier.fillMaxWidth().height(124.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .scale(pulse)
                .shadow(18.dp, RoundedCornerShape(28.dp))
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xE60A0A0C))
                .pointerInput(activity) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, amount -> dragAmount += amount },
                        onDragEnd = {
                            if (kotlin.math.abs(dragAmount) > 30f) onSwipe(dragAmount)
                            dragAmount = 0f
                        },
                    )
                }
                .clickable(onClick = onTap)
                .padding(horizontal = 18.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(9.dp).background(if (activity == "Call") AuraGreen else AuraCyan, CircleShape))
            Column(Modifier.width(175.dp)) {
                Text(activity, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(
                    if (activity == "Idle") style else activitySubtitle(activity),
                    color = AuraMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text("•••", color = AuraCyan, fontSize = 15.sp)
        }
        Text(
            "COMPACT  ·  EXPANDED  ·  DISMISS",
            modifier = Modifier.align(Alignment.BottomCenter),
            color = AuraMuted,
            fontSize = 9.sp,
            letterSpacing = 1.sp,
        )
    }
}

private fun activitySubtitle(activity: String): String = when (activity) {
    "Call" -> "Maya · Swipe to answer"
    "Music + lyrics" -> "Midnight City · M83"
    "Charging" -> "27 W · 42 minutes left"
    "Face unlock" -> "Face recognition"
    "Snow" -> "Ambient effect enabled"
    "Dismissed" -> "Swipe right to restore"
    else -> "Tap to switch activity"
}

private fun nextActivity(current: String): String {
    val states = listOf("Idle", "Call", "Music + lyrics", "Navigation", "Timer", "Charging")
    return states[(states.indexOf(current).coerceAtLeast(0) + 1) % states.size]
}

@Composable
private fun ChoiceRow(choices: List<String>, selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        choices.chunked(3).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                row.forEach { choice ->
                    FilterChip(
                        selected = selected == choice,
                        onClick = { onSelect(choice) },
                        label = { Text(choice, fontSize = 11.sp) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingSlider(label: String, value: Float, onChange: (Float) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color.White, fontSize = 13.sp)
            Text("${(value * 100).toInt()}%", color = AuraCyan, fontSize = 12.sp)
        }
        Slider(value = value, onValueChange = onChange)
    }
}

@Composable
private fun SettingToggle(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = Color.White, fontSize = 13.sp)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PermissionRow(
    kind: PermissionKind,
    granted: Boolean,
    requestPermission: (PermissionKind) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF202025)).clickable { requestPermission(kind) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(8.dp).background(if (granted) AuraGreen else AuraAmber, CircleShape),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(kind.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(kind.detail, color = AuraMuted, fontSize = 10.sp)
        }
        TextButton(onClick = { requestPermission(kind) }) {
            Text(if (granted) "Ready" else "Set up", color = if (granted) AuraGreen else AuraCyan)
        }
    }
}
