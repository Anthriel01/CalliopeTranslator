package com.ouroboros.presentation

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ouroboros.presentation.floating.FloatingBubbleService
import com.ouroboros.presentation.theme.*
import com.ouroboros.presentation.theme.Error as ThemeError

class MainActivity : ComponentActivity() {

    private val mediaProjectionManager by lazy {
        getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
    }

    private val screenCaptureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            startFloatingService(result.data!!, currentEngineForStarting)
        } else {
            Toast.makeText(this, "Çeviri için ekran okuma izni gerekli!", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        setContent {
            var currentScreen by remember { mutableStateOf("Translate") }

            Scaffold(
                containerColor = SurfaceContainerLowest,
                bottomBar = { 
                    BottomNavigationBar(
                        activeScreen = currentScreen,
                        onScreenSelected = { currentScreen = it }
                    ) 
                }
            ) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    when (currentScreen) {
                        "Translate" -> {
                            val prefs = getSharedPreferences("settings", Context.MODE_PRIVATE)
                            var selectedEngine by remember { 
                                mutableStateOf(prefs.getString("selected_engine", "GOOGLE") ?: "GOOGLE") 
                            }
                            
                            DashboardScreen(
                                selectedEngine = selectedEngine,
                                onEngineSelected = { 
                                    selectedEngine = it
                                    prefs.edit().putString("selected_engine", it).apply()
                                },
                                onStartServiceClick = { checkPermissionsAndStart(selectedEngine) }
                            )
                        }
                        "Settings" -> SettingsScreen()
                    }
                }
            }
        }
    }

    private fun checkPermissionsAndStart(engineType: String) {
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            startActivity(intent)
            Toast.makeText(this, "Lütfen 'Diğer uygulamaların üzerinde göster' iznini verin.", Toast.LENGTH_LONG).show()
            return
        }

        val captureIntent = mediaProjectionManager.createScreenCaptureIntent()
        // Seçilen motoru bir field'da saklayarak launcher'a iletelim
        currentEngineForStarting = engineType
        screenCaptureLauncher.launch(captureIntent)
    }

    private var currentEngineForStarting = "GOOGLE"

    private fun startFloatingService(projectionData: Intent, engineType: String) {
        val serviceIntent = Intent(this, FloatingBubbleService::class.java).apply {
            putExtra("PROJECTION_DATA", projectionData)
            putExtra("ENGINE_TYPE", engineType)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }
        
        moveTaskToBack(true)
    }
}

@Composable
fun DashboardScreen(
    selectedEngine: String,
    onEngineSelected: (String) -> Unit,
    onStartServiceClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(32.dp)
    ) {
        // ... (Header ve Hero bölümleri aynı kalabilir)
        // 1. Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Manga Translator",
                color = Primary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-1).sp
            )
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(SurfaceContainerHigh)
                    .border(1.dp, OutlineVariant, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Person, contentDescription = null, tint = OnSurfaceVariant, modifier = Modifier.size(20.dp))
            }
        }

        // 2. Hero Section
        Column {
            Text(text = "Ready to", color = OnSurface, fontSize = 48.sp, fontWeight = FontWeight.Bold, lineHeight = 56.sp)
            Text(text = "Translate.", color = Primary, fontSize = 48.sp, fontWeight = FontWeight.Bold, lineHeight = 56.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "System is armed. Select your engine and activate the HUD to begin real-time manga interpretation.",
                color = OnSurfaceVariant,
                fontSize = 16.sp
            )
        }

        // 3. Start Service Butonu
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(48.dp))
                .background(Brush.horizontalGradient(listOf(Primary, PrimaryDim)))
                .clickable { onStartServiceClick() }
                .padding(2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(46.dp))
                    .background(SurfaceContainerLowest)
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, tint = Primary, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(text = "Start Service", color = Primary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }

        // 4. Engine Selection
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(text = "Translation Engine", color = OnSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            
            EngineCard(
                title = "Google Vision & AI",
                status = if (selectedEngine == "GOOGLE") "Active & Connected" else "Standby",
                isActive = selectedEngine == "GOOGLE",
                icon = Icons.Rounded.DocumentScanner,
                onClick = { onEngineSelected("GOOGLE") }
            )
            
            EngineCard(
                title = "DeepL Pro",
                status = if (selectedEngine == "DEEPL") "Premium Quality Active" else "Available",
                isActive = selectedEngine == "DEEPL",
                icon = Icons.Rounded.Translate,
                onClick = { onEngineSelected("DEEPL") }
            )
        }
    }
}

@Composable
fun SettingsScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Text(text = "Settings", color = OnSurface, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Text(text = "Manage your translation preferences and API configurations.", color = OnSurfaceVariant, fontSize = 14.sp)
        }

        // Translation Preferences Section
        SettingsSection(title = "Translation Preferences") {
            SettingsItem(
                icon = Icons.Rounded.Translate,
                title = "Source Language",
                subtitle = "English",
                actionText = "Change"
            )
            SettingsItem(
                icon = Icons.Rounded.Language,
                title = "Target Language",
                subtitle = "Turkish",
                actionText = "Change"
            )
            SettingsToggleItem(
                icon = Icons.Rounded.AutoAwesome,
                title = "Contextual Translation",
                subtitle = "Enhance accuracy using surrounding panels",
                initialValue = true
            )
        }


        // System Section
        val context = androidx.compose.ui.platform.LocalContext.current
        SettingsSection(title = "System") {
            SettingsToggleItem(
                icon = Icons.Rounded.DarkMode,
                title = "Deep Dark Theme",
                subtitle = "Optimized for AMOLED displays",
                initialValue = true
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceContainerLow)
                    .clickable { 
                        try {
                            context.cacheDir.deleteRecursively()
                            Toast.makeText(context, "Önbellek Temizlendi!", Toast.LENGTH_SHORT).show()
                        } catch (e: Exception) {
                            Toast.makeText(context, "Hata oluştu!", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(SurfaceContainerHighest), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = ThemeError)
                    }
                    Column {
                        Text(text = "Clear Cache", color = ThemeError, fontWeight = FontWeight.Medium)
                        Text(text = "Free up space and reset context brain", color = OnSurfaceVariant, fontSize = 12.sp)
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(40.dp))
    }
}

@Composable
fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = title.uppercase(),
            color = Primary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            content()
        }
    }
}

@Composable
fun SettingsItem(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, actionText: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceContainerLow)
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(SurfaceContainerHighest), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = Primary)
            }
            Column {
                Text(text = title, color = OnSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(text = subtitle, color = OnSurfaceVariant, fontSize = 12.sp)
            }
        }
        Text(
            text = actionText,
            color = Secondary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clickable { }
        )
    }
}

@Composable
fun SettingsToggleItem(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, initialValue: Boolean) {
    var checked by remember { mutableStateOf(initialValue) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceContainerLow)
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically, 
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(SurfaceContainerHighest), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = Primary)
            }
            Column {
                Text(text = title, color = OnSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(text = subtitle, color = OnSurfaceVariant, fontSize = 12.sp)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = { checked = it },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = Primary,
                uncheckedThumbColor = OnSurfaceVariant,
                uncheckedTrackColor = SurfaceContainerHighest
            )
        )
    }
}


@Composable
fun EngineCard(title: String, status: String, isActive: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    val bgColor = if (isActive) SurfaceContainerHighest else SurfaceContainerLow
    val borderColor = if (isActive) Primary.copy(alpha = 0.5f) else OutlineVariant.copy(alpha = 0.2f)
    val titleColor = if (isActive) OnSurface else OnSurfaceVariant
    val statusColor = if (isActive) Primary else OnSurfaceVariant

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(20.dp)
    ) {
        Column {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, contentDescription = null, tint = if (isActive) Primary else OnSurfaceVariant)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = title, color = titleColor, fontWeight = FontWeight.Bold)
                }
                if (isActive) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Primary)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(text = "STATUS", color = OnSurfaceVariant, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            Text(text = status, color = statusColor, fontSize = 14.sp, fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal)
        }
    }
}

@Composable
fun BottomNavigationBar(activeScreen: String, onScreenSelected: (String) -> Unit) {
    Row(
        modifier = Modifier
            .padding(horizontal = 48.dp, vertical = 12.dp) // Daha dar bir bar için padding ekledik
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp)) // Tam yuvarlak (pill shape) bar
            .background(Color(0xE6000000))
            .padding(vertical = 8.dp, horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceAround, // İki butonu merkeze daha dengeli yayar
        verticalAlignment = Alignment.CenterVertically
    ) {
        BottomNavItem(icon = Icons.Rounded.Translate, label = "Translate", isActive = activeScreen == "Translate", onClick = { onScreenSelected("Translate") })
        BottomNavItem(icon = Icons.Rounded.Settings, label = "Settings", isActive = activeScreen == "Settings", onClick = { onScreenSelected("Settings") })
    }
}

@Composable
fun BottomNavItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, isActive: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isActive) Primary.copy(alpha = 0.2f) else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 24.dp, vertical = 8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (isActive) Primary else OnSurfaceVariant, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = label.uppercase(), color = if (isActive) Primary else OnSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}