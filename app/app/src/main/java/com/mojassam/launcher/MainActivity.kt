package com.mojassam.launcher

import android.Manifest
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import android.view.animation.LinearInterpolator
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import org.maplibre.android.style.expressions.Expression.literal
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import btools.router.OsmNodeNamed
import btools.router.RoutingContext
import btools.router.RoutingEngine
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.offline.OfflineManager
import org.maplibre.android.offline.OfflineRegion
import org.maplibre.android.offline.OfflineRegionError
import org.maplibre.android.offline.OfflineRegionStatus
import org.maplibre.android.offline.OfflineTilePyramidRegionDefinition
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression.get
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory.*
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.VectorSource
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.*
import kotlin.math.*

enum class LauncherSkin(
    val label: String,
    val subtitle: String,
    val accent: Color,
    val bgTop: Color,
    val bgBottom: Color,
    val isDark: Boolean,
    val usesMapByDefault: Boolean
) {
    CARPLAY("كار بلاي", "شبيه Apple CarPlay مع خريطة وموسيقى", Color(0xFF0A84FF), Color(0xFF0C1433), Color(0xFF1E1B4B), true, false),
    MOJASSAM_3D("ماشي 3D", "خريطة مجسمة + أيقونات زجاجية", Color(0xFF2563EB), Color(0xFFE2E8F0), Color(0xFFCBD5E1), false, true),
    COLOR_SPLIT("سبليت ألوان", "كروت عمودية عريضة وسهلة اللمس", Color(0xFFEC4899), Color(0xFF0A0F2E), Color(0xFF1E1B4B), true, false),
    HMI_NIGHT("شاشة ليلية", "عداد دائري + خريطة ليلية هادية", Color(0xFF10B981), Color(0xFF090E1A), Color(0xFF111827), true, false),
    PRO_DARK("مودرن داكن", "تصميم فخم وبسيط بعمودين", Color(0xFF3B82F6), Color(0xFF10141E), Color(0xFF1C2230), true, false)
}

enum class IconTheme(val label: String) {
    DEFAULT("ملوّن"),
    GLASS("زجاج"),
    CUSTOM("لون مخصص"),
    GOLD("ذهبي"),
    NEON("نيون")
}

enum class WallpaperMode(val label: String) {
    MAP("خريطة 3D"),
    SKIN_BG("خلفية الثيم"),
    DESERT("صحراء"),
    SUNSET("غروب"),
    AURORA("شفق"),
    CUSTOM("صورتي")
}

enum class WidgetTab(val label: String) {
    YOUTUBE("يوتيوب"),
    BLUETOOTH("بلوتوث"),
    MAPS("خرائط")
}

enum class CarMarkerStyle(val label: String) {
    ARROW("سهم كلاسيك"),
    SEDAN("سيدان"),
    SUV("SUV"),
    SPORT("سبورت")
}

enum class CarMarkerColor(val label: String, val hex: String) {
    BLUE("أزرق", "#2563EB"),
    RED("أحمر", "#EF4444"),
    EMERALD("أخضر", "#10B981"),
    GOLD("ذهبي", "#F59E0B"),
    CYAN("سماوي", "#06B6D4"),
    WHITE("أبيض", "#F8FAFC")
}

enum class ThemeMode(val label: String) {
    AUTO("تلقائي"),
    DAY("نهار"),
    NIGHT("ليل")
}

data class InstalledApp(val label: String, val packageName: String)

data class RouteStep(
    val instruction: String,
    val distanceMeters: Double,
    val location: LatLng,
    val streetName: String
)

data class RouteInfo(
    val distanceText: String,
    val durationText: String,
    val geoJson: String,
    val target: LatLng,
    val targetName: String,
    val steps: List<RouteStep>
)

data class SearchPlace(
    val name: String,
    val subtitle: String,
    val latLng: LatLng,
    val category: String = ""
)

enum class QuickCategory(val label: String, val query: String, val icon: ImageVector) {
    RESTAURANTS("مطاعم", "restaurant", Icons.Default.Restaurant),
    HOTELS("فنادق", "hotel", Icons.Default.Hotel),
    GAS("بنزينات", "gas station", Icons.Default.LocalGasStation),
    PHARMACY("صيدليات", "pharmacy", Icons.Default.LocalPharmacy),
    ATM("ATM", "atm", Icons.Default.AttachMoney),
    CAFES("كافيهات", "cafe", Icons.Default.LocalCafe),
    HOSPITALS("مستشفيات", "hospital", Icons.Default.LocalHospital)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MapLibre.getInstance(this)

        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme(colorScheme = darkColorScheme()) {
                    CarLauncherScreen()
                }
            }
        }
    }
}

@Composable
fun CarLauncherScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("mojassam_prefs", Context.MODE_PRIVATE) }
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val nowPlaying by MediaNotificationListener.nowPlaying.collectAsState()

    val travelDuaText = "سبحان الذي سخر لنا هذا وما كنا له مقرنين، وإنا إلى ربنا لمنقلبون. اللهم إنا نسألك في سفرنا هذا البر والتقوى، ومن العمل ما ترضى."
    var duaEnabled by remember { mutableStateOf(prefs.getBoolean("dua_enabled", true)) }
    var voiceMuted by remember { mutableStateOf(prefs.getBoolean("voice_muted", false)) }
    var duaSpokenThisLaunch by remember { mutableStateOf(false) }
    var showDuaBanner by remember { mutableStateOf(false) }

    // Custom Sheikh Travel Dua Audio (MP3/WAV stored locally for 100% offline playback!)
    val customDuaFile = remember { File(context.filesDir, "custom_dua_audio.mp3") }
    var hasCustomDua by remember { mutableStateOf(customDuaFile.exists() && customDuaFile.length() > 1024L) }
    var duaMediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    val duaAudioPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    customDuaFile.outputStream().use { output -> input.copyTo(output) }
                }
                hasCustomDua = customDuaFile.exists() && customDuaFile.length() > 1024L
                Toast.makeText(context, "تم حفظ صوت دعاء الركوب بنجاح (يعمل أوفلاين)", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(context, "تعذر قراءة الملف الصوتي", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Natural Arabic Text-to-Speech (prefers Google TTS ar-EG / ar-SA with natural pitch & speed!)
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context, { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = instance ?: return@TextToSpeech
                val locales = listOf(Locale("ar", "EG"), Locale("ar", "SA"), Locale("ar"))
                var ok = false
                for (loc in locales) {
                    val res = engine.setLanguage(loc)
                    if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                        ok = true
                        break
                    }
                }
                try {
                    val arVoices = engine.voices?.filter { it.locale.language == "ar" }.orEmpty()
                    val best = arVoices.firstOrNull { !it.isNetworkConnectionRequired && it.name.contains("eg", true) }
                        ?: arVoices.firstOrNull { !it.isNetworkConnectionRequired && it.quality >= 400 }
                        ?: arVoices.firstOrNull { !it.isNetworkConnectionRequired }
                        ?: arVoices.firstOrNull()
                    if (best != null) engine.voice = best
                } catch (_: Exception) {}
                engine.setSpeechRate(0.90f)
                engine.setPitch(0.97f)
                ttsReady = ok
            }
        }, "com.google.android.tts")
        instance
    }

    fun speakArabic(text: String, ignoreMute: Boolean = false) {
        if (voiceMuted && !ignoreMute) return
        val clean = normalizeArabicForSpeech(text)
        if (ttsReady && clean.isNotBlank()) {
            try {
                tts.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "mashi_nav")
            } catch (_: Exception) {}
        }
    }

    fun playTravelDua(ignoreMute: Boolean = false) {
        if (voiceMuted && !ignoreMute) return
        if (hasCustomDua && customDuaFile.exists()) {
            try {
                duaMediaPlayer?.stop()
                duaMediaPlayer?.release()
            } catch (_: Exception) {}
            try {
                duaMediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    setDataSource(customDuaFile.absolutePath)
                    setOnPreparedListener { it.start() }
                    setOnCompletionListener { it.release(); duaMediaPlayer = null }
                    prepareAsync()
                }
                return
            } catch (_: Exception) {}
        }
        speakArabic(travelDuaText, ignoreMute = ignoreMute)
    }

    LaunchedEffect(ttsReady, duaEnabled, hasCustomDua) {
        if ((ttsReady || hasCustomDua) && duaEnabled && !duaSpokenThisLaunch) {
            duaSpokenThisLaunch = true
            showDuaBanner = true
            delay(800)
            playTravelDua()
            delay(9000)
            showDuaBanner = false
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            try { duaMediaPlayer?.stop(); duaMediaPlayer?.release() } catch (_: Exception) {}
            try { tts.stop(); tts.shutdown() } catch (_: Exception) {}
        }
    }

    // Persisted Preferences
    var skin by remember {
        mutableStateOf(
            runCatching { LauncherSkin.valueOf(prefs.getString("launcher_skin", "CARPLAY") ?: "CARPLAY") }
                .getOrDefault(LauncherSkin.CARPLAY)
        )
    }
    var themeMode by remember {
        mutableStateOf(
            runCatching { ThemeMode.valueOf(prefs.getString("theme_mode", "AUTO") ?: "AUTO") }
                .getOrDefault(ThemeMode.AUTO)
        )
    }
    var iconTheme by remember {
        mutableStateOf(
            runCatching { IconTheme.valueOf(prefs.getString("icon_theme", "DEFAULT") ?: "DEFAULT") }
                .getOrDefault(IconTheme.DEFAULT)
        )
    }
    var wallpaperMode by remember {
        mutableStateOf(
            runCatching { WallpaperMode.valueOf(prefs.getString("wallpaper_mode", "MAP") ?: "MAP") }
                .getOrDefault(WallpaperMode.MAP)
        )
    }
    var speedLimit by remember { mutableIntStateOf(prefs.getInt("speed_limit", 100)) }
    var carMarkerStyle by remember {
        mutableStateOf(
            runCatching { CarMarkerStyle.valueOf(prefs.getString("car_marker_style", "ARROW") ?: "ARROW") }
                .getOrDefault(CarMarkerStyle.ARROW)
        )
    }
    var carMarkerColor by remember {
        mutableStateOf(
            runCatching { CarMarkerColor.valueOf(prefs.getString("car_marker_color", "BLUE") ?: "BLUE") }
                .getOrDefault(CarMarkerColor.BLUE)
        )
    }

    // Custom Wallpaper Bitmap
    val customWpFile = remember { File(context.filesDir, "custom_wp.jpg") }
    var customWpBitmap by remember {
        mutableStateOf(
            if (customWpFile.exists()) runCatching { BitmapFactory.decodeFile(customWpFile.absolutePath) }.getOrNull() else null
        )
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                try {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        customWpFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    val bmp = BitmapFactory.decodeFile(customWpFile.absolutePath)
                    withContext(Dispatchers.Main) {
                        if (bmp != null) {
                            customWpBitmap = bmp
                            wallpaperMode = WallpaperMode.CUSTOM
                            prefs.edit().putString("wallpaper_mode", wallpaperMode.name).apply()
                            Toast.makeText(context, "تم تعيين صورتك كخلفية", Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (_: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "تعذّر تحميل الصورة", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    // Home / Work Saved Spots
    var homeLatLng by remember {
        mutableStateOf(
            if (prefs.contains("home_lat")) {
                LatLng(prefs.getFloat("home_lat", 0f).toDouble(), prefs.getFloat("home_lng", 0f).toDouble())
            } else null
        )
    }
    var workLatLng by remember {
        mutableStateOf(
            if (prefs.contains("work_lat")) {
                LatLng(prefs.getFloat("work_lat", 0f).toDouble(), prefs.getFloat("work_lng", 0f).toDouble())
            } else null
        )
    }

    // Recent Apps
    var recentPackages by remember {
        mutableStateOf(
            prefs.getString("recent_pkgs", "")?.split(",")?.filter { it.isNotBlank() } ?: emptyList()
        )
    }
    fun recordRecentApp(pkg: String) {
        if (pkg.isBlank()) return
        val updated = (listOf(pkg) + recentPackages.filter { it != pkg }).take(12)
        recentPackages = updated
        prefs.edit().putString("recent_pkgs", updated.joinToString(",")).apply()
    }

    // Live State
    var followCar by remember { mutableStateOf(true) }
    var is3DView by remember { mutableStateOf(true) }
    var activeTab by remember { mutableStateOf(WidgetTab.YOUTUBE) }

    var currentLocation by remember {
        mutableStateOf(
            if (prefs.contains("last_real_lat") && prefs.contains("last_real_lng")) {
                LatLng(
                    prefs.getFloat("last_real_lat", 30.0444f).toDouble(),
                    prefs.getFloat("last_real_lng", 31.2357f).toDouble()
                )
            } else {
                LatLng(30.0444, 31.2357)
            }
        )
    }
    var offlineRoadGraph by remember { mutableStateOf<OfflineRoadGraph?>(null) }
    LaunchedEffect(Unit) {
        offlineRoadGraph = withContext(Dispatchers.IO) { loadOfflineRoadGraph(context) }
    }
    var lastTripLocation by remember { mutableStateOf<LatLng?>(null) }
    var currentBearing by remember { mutableFloatStateOf(0f) }
    var speedKmh by remember { mutableIntStateOf(0) }
    var hasGpsFix by remember { mutableStateOf(false) }

    // Trip Computer
    var tripDistanceKm by remember { mutableDoubleStateOf(0.0) }
    var tripStartTimeMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var lastSpeedWarnMs by remember { mutableLongStateOf(0L) }

    // Weather
    var weatherText by remember { mutableStateOf("--°") }

    // Navigation
    var selectedPin by remember { mutableStateOf<LatLng?>(null) }
    var selectedPinName by remember { mutableStateOf("نقطة محددة") }
    var activeRoute by remember { mutableStateOf<RouteInfo?>(null) }
    var currentStepIndex by remember { mutableIntStateOf(0) }
    var lastSpokenKey by remember { mutableStateOf("") }
    var lastRerouteMs by remember { mutableLongStateOf(0L) }
    var routeLoading by remember { mutableStateOf(false) }

    // Dialogs
    var showThemePicker by remember { mutableStateOf(false) }
    var showRadioDialog by remember { mutableStateOf(false) }
    var showBluetoothDialog by remember { mutableStateOf(false) }
    var showColorWheelDialog by remember { mutableStateOf(false) }
    var showCarLibrary by remember { mutableStateOf(false) }
    var isEnglish by remember { mutableStateOf(prefs.getString("app_lang", "ar") == "en") }
    var selectedCarModel by remember {
        mutableStateOf(
            runCatching { CarLibraryModel.valueOf(prefs.getString("selected_car_model", "NISSAN_SUNNY") ?: "NISSAN_SUNNY") }
                .getOrDefault(CarLibraryModel.NISSAN_SUNNY)
        )
    }
    var sunnyAccentHue by remember { mutableStateOf(prefs.getFloat("sunny_accent_hue", 272f)) }
    var btConnected by remember { mutableStateOf(false) }
    var btDeviceName by remember { mutableStateOf("غير متصل") }
    var radioPlaying by remember { mutableStateOf(false) }
    var radioLoading by remember { mutableStateOf(false) }
    var radioIndex by remember { mutableIntStateOf(0) }
    var radioMediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    fun stopRadio() {
        try {
            radioMediaPlayer?.stop()
        } catch (_: Exception) {}
        try {
            radioMediaPlayer?.release()
        } catch (_: Exception) {}
        radioMediaPlayer = null
        radioPlaying = false
        radioLoading = false
    }

    fun playRadioStation(index: Int) {
        val safeIdx = ((index % egyptRadioStations.size) + egyptRadioStations.size) % egyptRadioStations.size
        radioIndex = safeIdx
        val st = egyptRadioStations[safeIdx]
        stopRadio()
        radioLoading = true
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(st.url)
                setOnPreparedListener {
                    it.start()
                    radioLoading = false
                    radioPlaying = true
                }
                setOnErrorListener { _, _, _ ->
                    radioLoading = false
                    radioPlaying = false
                    Toast.makeText(context, "تعذر تشغيل ${st.name} (تأكد من الإنترنت أو افتح راديو FM)", Toast.LENGTH_SHORT).show()
                    true
                }
                prepareAsync()
            }
            radioMediaPlayer = mp
        } catch (_: Exception) {
            radioLoading = false
            radioPlaying = false
            Toast.makeText(context, "تعذر تشغيل ${st.name}", Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(Unit) {
        // Initial Bluetooth check (safe for Android 12+)
        try {
            @Suppress("DEPRECATION")
            val adapter = BluetoothAdapter.getDefaultAdapter()
            if (adapter != null && adapter.isEnabled) {
                val bonded = adapter.bondedDevices
                if (!bonded.isNullOrEmpty()) {
                    btDeviceName = bonded.firstOrNull()?.name ?: "جهاز بلوتوث"
                }
            }
        } catch (_: SecurityException) {
            btDeviceName = "مقترن (صلاحية BT)"
        } catch (_: Exception) {}

        val btReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val action = intent?.action ?: return
                val device: BluetoothDevice? = try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                } catch (_: Exception) { null }
                val name = try { device?.name ?: "موبايل" } catch (_: SecurityException) { "موبايل" }
                when (action) {
                    BluetoothDevice.ACTION_ACL_CONNECTED -> {
                        btConnected = true
                        btDeviceName = name
                        Toast.makeText(context, "تم توصيل البلوتوث: $name", Toast.LENGTH_SHORT).show()
                    }
                    BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                        btConnected = false
                        btDeviceName = "غير متصل"
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(btReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                context.registerReceiver(btReceiver, filter)
            }
        } catch (_: Exception) {}

        onDispose {
            try { context.unregisterReceiver(btReceiver) } catch (_: Exception) {}
            stopRadio()
        }
    }
    var showSettings by remember { mutableStateOf(false) }
    var showAppsDrawer by remember { mutableStateOf(false) }
    var showRecentDialog by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var searchInitialQuery by remember { mutableStateOf("") }
    var searchInitialResults by remember { mutableStateOf<List<SearchPlace>>(emptyList()) }
    var offlinePlaces by remember { mutableStateOf((loadOfflinePlaces(prefs) + defaultCairoGizaPlaces()).distinctBy { it.name }) }
    LaunchedEffect(Unit) {
        val assetPlaces = withContext(Dispatchers.IO) { loadBundledPlacesFromAssets(context) }
        if (assetPlaces.isNotEmpty()) {
            offlinePlaces = (offlinePlaces + assetPlaces).distinctBy { "${it.name}|${(it.latLng.latitude * 1000).roundToInt()}|${(it.latLng.longitude * 1000).roundToInt()}" }
        }
    }
    var offlineDownloading by remember { mutableStateOf(false) }
    var offlineProgress by remember { mutableStateOf(0) }
    var offlineStatusText by remember { mutableStateOf(prefs.getString("offline_status", "لم يتم تحميل خريطة أوفلاين بعد") ?: "لم يتم تحميل خريطة أوفلاين بعد") }
    var isPlayingMock by remember { mutableStateOf(false) }

    val maxVol = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var currentVolume by remember {
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol)
    }

    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var currentClock by remember { mutableStateOf(getTimeText()) }
    var gregDate by remember { mutableStateOf(getGregorianDate()) }
    val hijriDate = remember { getHijriDate() }
    var autoIsNight by remember { mutableStateOf(computeIsNight(currentLocation.latitude, currentLocation.longitude)) }

    LaunchedEffect(Unit) {
        while (true) {
            currentClock = getTimeText()
            gregDate = getGregorianDate()
            autoIsNight = computeIsNight(currentLocation.latitude, currentLocation.longitude)
            delay(15_000)
        }
    }

    // Fetch live weather from Open-Meteo (free, no key)
    LaunchedEffect(hasGpsFix) {
        val fetched = fetchWeatherText(currentLocation.latitude, currentLocation.longitude)
        if (fetched != null) weatherText = fetched
    }

    val isNight = when (themeMode) {
        ThemeMode.AUTO -> autoIsNight
        ThemeMode.DAY -> false
        ThemeMode.NIGHT -> true
    }

    val accentColor = skin.accent
    val panelBg = if (isNight) Color(0xCC0F172A) else Color(0xE0F8FAFC)
    val panelText = if (isNight) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val subCardBg = if (isNight) Color(0xB31E293B) else Color(0xDCE2E8F0)
    val subtleBorder = if (isNight) accentColor.copy(alpha = 0.35f) else Color.White

    fun persist() {
        prefs.edit()
            .putString("launcher_skin", skin.name)
            .putString("theme_mode", themeMode.name)
            .putString("icon_theme", iconTheme.name)
            .putString("wallpaper_mode", wallpaperMode.name)
            .putInt("speed_limit", speedLimit)
            .putString("car_marker_style", carMarkerStyle.name)
            .putString("car_marker_color", carMarkerColor.name)
            .putFloat("sunny_accent_hue", sunnyAccentHue)
            .putString("selected_car_model", selectedCarModel.name)
            .putBoolean("dua_enabled", duaEnabled)
            .putBoolean("voice_muted", voiceMuted)
            .apply()
    }

    fun cachePlaces(newPlaces: List<SearchPlace>, category: String = "") {
        if (newPlaces.isEmpty()) return
        val tagged = newPlaces.map { if (category.isNotBlank() && it.category.isBlank()) it.copy(category = category) else it }
        val merged = (tagged + offlinePlaces).distinctBy { "${it.name}|${(it.latLng.latitude * 1000).roundToInt()}|${(it.latLng.longitude * 1000).roundToInt()}" }.take(120)
        offlinePlaces = merged
        saveOfflinePlaces(prefs, merged)
    }

    fun downloadOfflineArea() {
        if (offlineDownloading) return
        offlineDownloading = true
        offlineProgress = 0
        offlineStatusText = "جاري تجهيز تحميل المنطقة..."
        val styleUrl = if (isNight) "https://tiles.openfreemap.org/styles/dark" else "https://tiles.openfreemap.org/styles/liberty"
        val delta = 0.135 // ~15 km radius
        val bounds = LatLngBounds.Builder()
            .include(LatLng(currentLocation.latitude - delta, currentLocation.longitude - delta))
            .include(LatLng(currentLocation.latitude + delta, currentLocation.longitude + delta))
            .build()
        val def = OfflineTilePyramidRegionDefinition(
            styleUrl,
            bounds,
            10.0,
            15.5,
            context.resources.displayMetrics.density
        )
        val metadata = JSONObject()
            .put("name", "my_area")
            .put("lat", currentLocation.latitude)
            .put("lng", currentLocation.longitude)
            .toString()
            .toByteArray(Charsets.UTF_8)
        OfflineManager.getInstance(context).createOfflineRegion(
            def,
            metadata,
            object : OfflineManager.CreateOfflineRegionCallback {
                override fun onCreate(offlineRegion: OfflineRegion) {
                    offlineRegion.setObserver(object : OfflineRegion.OfflineRegionObserver {
                        override fun onStatusChanged(status: OfflineRegionStatus) {
                            val pct = if (status.requiredResourceCount > 0) {
                                ((status.completedResourceCount.toDouble() / status.requiredResourceCount.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
                            } else 0
                            offlineProgress = pct
                            if (status.isComplete) {
                                offlineDownloading = false
                                offlineProgress = 100
                                offlineStatusText = "تم تحميل خريطة منطقتك أوفلاين (15 كم)"
                                prefs.edit().putString("offline_status", offlineStatusText).apply()
                                offlineRegion.setDownloadState(OfflineRegion.STATE_INACTIVE)
                                Toast.makeText(context, "اكتمل تحميل الخريطة أوفلاين", Toast.LENGTH_LONG).show()
                            } else {
                                offlineStatusText = "جاري التحميل... $pct%"
                            }
                        }

                        override fun onError(error: OfflineRegionError) {
                            offlineDownloading = false
                            offlineStatusText = "تعذّر إكمال التحميل: تأكد من الإنترنت"
                        }

                        override fun mapboxTileCountLimitExceeded(limit: Long) {
                            offlineDownloading = false
                            offlineStatusText = "المنطقة كبيرة جداً، تم بلوغ الحد ($limit)"
                        }
                    })
                    offlineRegion.setDownloadState(OfflineRegion.STATE_ACTIVE)
                }

                override fun onError(error: String) {
                    offlineDownloading = false
                    offlineStatusText = "تعذّر بدء التحميل أوفلاين"
                }
            }
        )
    }

    fun saveHome(loc: LatLng) {
        homeLatLng = loc
        prefs.edit().putFloat("home_lat", loc.latitude.toFloat()).putFloat("home_lng", loc.longitude.toFloat()).apply()
        cachePlaces(listOf(SearchPlace("البيت", "موقع محفوظ", loc, "saved")))
        Toast.makeText(context, "تم حفظ موقع البيت", Toast.LENGTH_SHORT).show()
    }

    fun saveWork(loc: LatLng) {
        workLatLng = loc
        prefs.edit().putFloat("work_lat", loc.latitude.toFloat()).putFloat("work_lng", loc.longitude.toFloat()).apply()
        cachePlaces(listOf(SearchPlace("العمل", "موقع محفوظ", loc, "saved")))
        Toast.makeText(context, "تم حفظ موقع العمل", Toast.LENGTH_SHORT).show()
    }

    fun startNavigationTo(dest: LatLng, label: String, isReroute: Boolean = false) {
        routeLoading = true
        scope.launch {
            val result = fetchOsrmRoute(currentLocation, dest, label)
            routeLoading = false
            if (result != null) {
                activeRoute = result
                currentStepIndex = 0
                lastSpokenKey = ""
                selectedPin = null
                wallpaperMode = WallpaperMode.MAP
                followCar = true
                if (isReroute) {
                    speakArabic("تم إعادة حساب المسار")
                } else {
                    val first = result.steps.firstOrNull()?.instruction ?: "ابدأ التحرك"
                    speakArabic("بدأ التوجيه. $first")
                }
            } else {
                val brouterRoute = withContext(Dispatchers.IO) {
                    computeBRouterOfflineRoute(context, currentLocation, dest, label)
                }
                val roadRoute = brouterRoute ?: offlineRoadGraph?.let { graph ->
                    withContext(Dispatchers.Default) {
                        computeOfflineRoadRoute(graph, currentLocation, dest, label)
                    }
                }
                val chosenRoute = roadRoute ?: buildOfflineDirectRoute(currentLocation, dest, label)
                activeRoute = chosenRoute
                currentStepIndex = 0
                lastSpokenKey = ""
                selectedPin = null
                wallpaperMode = WallpaperMode.MAP
                followCar = true
                if (!isReroute) {
                    val first = chosenRoute.steps.firstOrNull()?.instruction ?: "توجّه نحو وجهتك"
                    if (brouterRoute != null) {
                        speakArabic("بدأ التوجيه أوفلاين بمحرك بي راوتر. $first")
                        Toast.makeText(context, "مسار أوفلاين حقيقي (BRouter)", Toast.LENGTH_SHORT).show()
                    } else if (roadRoute != null) {
                        speakArabic("بدأ التوجيه أوفلاين على الطريق. $first")
                        Toast.makeText(context, "تم رسم مسار أوفلاين على الشوارع", Toast.LENGTH_SHORT).show()
                    } else {
                        speakArabic("لا يوجد إنترنت، تم رسم مسار مباشر أوفلاين. $first")
                        val reason = if (lastBRouterError.isNotBlank()) " ($lastBRouterError)" else ""
                        Toast.makeText(context, "أوفلاين مباشر$reason", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    // Location Permission
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasLocationPermission = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    // Arabic Voice Search Launcher
    val voiceSearchLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { activityResult ->
        val spokenList = activityResult.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        val spokenQuery = spokenList?.firstOrNull()?.trim().orEmpty()
        if (spokenQuery.isNotBlank()) {
            Toast.makeText(context, "جاري البحث عن: $spokenQuery", Toast.LENGTH_SHORT).show()
            scope.launch {
                val onlineResults = searchPhotonPlaces(spokenQuery, currentLocation)
                if (onlineResults.isNotEmpty()) cachePlaces(onlineResults)
                val results = if (onlineResults.isNotEmpty()) onlineResults else filterOfflinePlaces(offlinePlaces, spokenQuery)
                val first = results.firstOrNull()
                if (first != null) {
                    wallpaperMode = WallpaperMode.MAP
                    selectedPin = first.latLng
                    selectedPinName = first.name
                    followCar = false
                    mapRef?.animateCamera(
                        CameraUpdateFactory.newCameraPosition(
                            CameraPosition.Builder()
                                .target(first.latLng)
                                .zoom(16.0)
                                .tilt(if (is3DView) 58.0 else 0.0)
                                .build()
                        )
                    )
                    speakArabic("تم العثور على ${first.name}. اضغط روح له لبدء التوجيه")
                } else {
                    Toast.makeText(context, "مفيش نتائج لـ: $spokenQuery", Toast.LENGTH_SHORT).show()
                    speakArabic("لم يتم العثور على هذا المكان")
                }
            }
        }
    }

    fun launchVoiceSearch() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-EG")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "قول اسم المكان أو الشارع")
            }
            voiceSearchLauncher.launch(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "البحث الصوتي غير مدعوم على هذا الجهاز", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    // GPS Listener
    DisposableEffect(hasLocationPermission) {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val listener = object : LocationListener {
            override fun onLocationChanged(loc: Location) {
                hasGpsFix = true
                val newLatLng = LatLng(loc.latitude, loc.longitude)

                // Accumulate trip distance
                val prev = lastTripLocation
                if (prev != null) {
                    val deltaM = haversineMeters(prev, newLatLng)
                    if (deltaM in 3.0..200.0) {
                        tripDistanceKm += deltaM / 1000.0
                    }
                }
                lastTripLocation = newLatLng

                currentLocation = newLatLng
                prefs.edit()
                    .putFloat("last_real_lat", newLatLng.latitude.toFloat())
                    .putFloat("last_real_lng", newLatLng.longitude.toFloat())
                    .apply()
                if (loc.hasBearing() && loc.speed > 1.0f) {
                    currentBearing = loc.bearing
                }
                speedKmh = if (loc.hasSpeed()) (loc.speed * 3.6f).roundToInt() else 0

                // Speed limit alert
                val nowMs = System.currentTimeMillis()
                if (speedLimit > 0 && speedKmh > speedLimit && nowMs - lastSpeedWarnMs > 30_000L) {
                    lastSpeedWarnMs = nowMs
                    speakArabic("تنبيه، لقد تجاوزت السرعة المحددة")
                }

                if (followCar) {
                    mapRef?.animateCamera(
                        CameraUpdateFactory.newCameraPosition(
                            CameraPosition.Builder()
                                .target(newLatLng)
                                .zoom(if (is3DView) 16.8 else 15.2)
                                .tilt(if (is3DView) 58.0 else 0.0)
                                .bearing(if (is3DView) currentBearing.toDouble() else 0.0)
                                .build()
                        ),
                        650
                    )
                }

                // Turn-by-turn guidance
                val route = activeRoute
                if (route != null && route.steps.isNotEmpty()) {
                    val step = route.steps.getOrNull(currentStepIndex)
                    if (step != null) {
                        val distToStep = haversineMeters(newLatLng, step.location)
                        if (distToStep < 32 && currentStepIndex < route.steps.lastIndex) {
                            currentStepIndex++
                        } else if (distToStep < 150 && lastSpokenKey != "near_$currentStepIndex") {
                            lastSpokenKey = "near_$currentStepIndex"
                            speakArabic("بعد ${distToStep.roundToInt()} متر، ${step.instruction}")
                        } else if (distToStep < 45 && currentStepIndex == route.steps.lastIndex) {
                            speakArabic("وصلت إلى وجهتك")
                            activeRoute = null
                        } else if (distToStep > step.distanceMeters + 160 && nowMs - lastRerouteMs > 20_000L && loc.speed > 2.5f) {
                            lastRerouteMs = nowMs
                            startNavigationTo(route.target, route.targetName, isReroute = true)
                        }
                    }
                }
            }
        }

        if (hasLocationPermission) {
            try {
                @SuppressLint("MissingPermission")
                fun register() {
                    val providers = mutableListOf(
                        LocationManager.GPS_PROVIDER,
                        LocationManager.NETWORK_PROVIDER,
                        LocationManager.PASSIVE_PROVIDER
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        providers.add(0, LocationManager.FUSED_PROVIDER)
                    }
                    // Grab best cached location immediately so tablet jumps straight to real position indoors!
                    var bestLast: Location? = null
                    for (p in providers) {
                        try {
                            val loc = locationManager.getLastKnownLocation(p)
                            if (loc != null) {
                                val isBetterTime = bestLast == null || loc.time > bestLast!!.time + 120_000L
                                val isBetterAcc = bestLast != null && loc.accuracy < bestLast!!.accuracy && (bestLast!!.time - loc.time) < 300_000L
                                if (isBetterTime || isBetterAcc) {
                                    bestLast = loc
                                }
                            }
                        } catch (_: Exception) {}
                    }
                    bestLast?.let { loc ->
                        hasGpsFix = true
                        val found = LatLng(loc.latitude, loc.longitude)
                        currentLocation = found
                        prefs.edit()
                            .putFloat("last_real_lat", found.latitude.toFloat())
                            .putFloat("last_real_lng", found.longitude.toFloat())
                            .apply()
                        mapRef?.animateCamera(
                            CameraUpdateFactory.newCameraPosition(
                                CameraPosition.Builder()
                                    .target(found)
                                    .zoom(if (is3DView) 15.8 else 14.8)
                                    .tilt(if (is3DView) 58.0 else 0.0)
                                    .build()
                            ),
                            600
                        )
                    }
                    for (p in providers) {
                        try {
                            if (locationManager.isProviderEnabled(p)) {
                                val minTime = if (p == LocationManager.GPS_PROVIDER) 500L else 2000L
                                val minDist = if (p == LocationManager.GPS_PROVIDER) 0f else 3f
                                locationManager.requestLocationUpdates(p, minTime, minDist, listener)
                            }
                        } catch (_: Exception) {}
                    }
                }
                register()
            } catch (_: Exception) {
            }
        }

        onDispose {
            try {
                locationManager.removeUpdates(listener)
            } catch (_: Exception) {
            }
        }
    }

    val isOverSpeed = speedLimit > 0 && speedKmh > speedLimit
    val tripMinutes = ((System.currentTimeMillis() - tripStartTimeMs) / 60_000L).coerceAtLeast(0L)

    if (skin != LauncherSkin.MOJASSAM_3D && wallpaperMode != WallpaperMode.MAP) {
        val showThemeCommonDialogs: @Composable () -> Unit = {
            if (showThemePicker) {
                ThemePickerDialog(
                    currentSkin = skin,
                    onSelectSkin = { chosen ->
                        skin = chosen
                        wallpaperMode = if (chosen.usesMapByDefault) WallpaperMode.MAP else WallpaperMode.SKIN_BG
                        persist()
                        showThemePicker = false
                    },
                    onDismiss = { showThemePicker = false }
                )
            }
            if (showCarLibrary) {
                CarLibraryDialog(
                    selected = selectedCarModel,
                    onSelect = { model ->
                        selectedCarModel = model
                        persist()
                        showCarLibrary = false
                    },
                    onDismiss = { showCarLibrary = false }
                )
            }
            if (showColorWheelDialog) {
                ColorWheelPickerDialog(
                    currentHue = sunnyAccentHue,
                    onHueChange = { sunnyAccentHue = it; persist() },
                    onDismiss = { showColorWheelDialog = false }
                )
            }
            if (showRadioDialog) {
                RadioPlayerDialog(
                    accent = skin.accent,
                    isPlaying = radioPlaying,
                    isLoading = radioLoading,
                    currentIndex = radioIndex,
                    onSelectStation = { playRadioStation(it) },
                    onStop = { stopRadio() },
                    onOpenFmApp = { launchCarFmRadio(context) },
                    onDismiss = { showRadioDialog = false }
                )
            }
            if (showBluetoothDialog) {
                BluetoothThemeDialog(
                    accent = skin.accent,
                    btConnected = btConnected,
                    btDeviceName = btDeviceName,
                    mediaTitle = if (nowPlaying.isActive) nowPlaying.title else "صوت البلوتوث",
                    mediaArtist = if (nowPlaying.isActive) nowPlaying.artist else btDeviceName,
                    mediaIsPlaying = nowPlaying.isActive,
                    currentVolume = currentVolume,
                    onVolumeChange = { v ->
                        currentVolume = v
                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (v * maxVol).roundToInt(), 0)
                    },
                    onPrev = { sendMediaKey(audioManager, KeyEvent.KEYCODE_MEDIA_PREVIOUS) },
                    onPlayPause = { sendMediaKey(audioManager, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) },
                    onNext = { sendMediaKey(audioManager, KeyEvent.KEYCODE_MEDIA_NEXT) },
                    onOpenSystemBt = { safeLaunch(context, Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) },
                    onDismiss = { showBluetoothDialog = false }
                )
            }
            if (showAppsDrawer) {
                AppsDrawerDialog(context, { pkg -> recordRecentApp(pkg) }) { showAppsDrawer = false }
            }
            if (showRecentDialog) {
                RecentAppsDialog(
                    context = context,
                    recentPackages = recentPackages,
                    onLaunchApp = { pkg -> recordRecentApp(pkg) },
                    onClear = { recentPackages = emptyList(); prefs.edit().remove("recent_pkgs").apply() },
                    onDismiss = { showRecentDialog = false }
                )
            }
            if (showSettings) {
                SettingsDialog(
                    context = context,
                    themeMode = themeMode,
                    wallpaperMode = wallpaperMode,
                    iconTheme = iconTheme,
                    carMarkerStyle = carMarkerStyle,
                    carMarkerColor = carMarkerColor,
                    duaEnabled = duaEnabled,
                    speedLimit = speedLimit,
                    hasCustomDua = hasCustomDua,
                    onPickCustomDua = { duaAudioPicker.launch("audio/*") },
                    onClearCustomDua = {
                        try { customDuaFile.delete() } catch (_: Exception) {}
                        hasCustomDua = false
                        Toast.makeText(context, "تم العودة للصوت العادي", Toast.LENGTH_SHORT).show()
                    },
                    onTestNavVoice = { speakArabic("بعد 200 متر، انعطف يميناً نحو وجهتك", ignoreMute = true) },
                    onDismiss = { showSettings = false },
                    onCarStyleChange = { carMarkerStyle = it; persist() },
                    onCarColorChange = { carMarkerColor = it; persist() },
                    onDuaEnabledChange = { duaEnabled = it; persist() },
                    onReplayDua = { showDuaBanner = true; playTravelDua(ignoreMute = true) },
                    onThemeModeChange = { themeMode = it; persist() },
                    onWallpaperChange = {
                        if (it == WallpaperMode.CUSTOM && customWpBitmap == null) imagePicker.launch("image/*")
                        else { wallpaperMode = it; persist() }
                    },
                    onPickCustomPhoto = { imagePicker.launch("image/*") },
                    onIconThemeChange = { iconTheme = it; persist() },
                    onSpeedLimitChange = { speedLimit = it; persist() },
                    offlineDownloading = offlineDownloading,
                    offlineProgress = offlineProgress,
                    offlineStatusText = offlineStatusText,
                    offlinePlacesCount = offlinePlaces.size,
                    onDownloadOfflineArea = { downloadOfflineArea() },
                    sunnyAccentHue = sunnyAccentHue,
                    onOpenCarLibrary = { showCarLibrary = true },
            isEnglish = isEnglish,
            onToggleLanguage = { isEnglish = !isEnglish; prefs.edit().putString("app_lang", if (isEnglish) "en" else "ar").apply() },
                    onOpenColorWheel = { showColorWheelDialog = true },
                    onSaveHomeHere = { saveHome(selectedPin ?: currentLocation) },
                    onSaveWorkHere = { saveWork(selectedPin ?: currentLocation) }
                )
            }
        }

        val commonProps = MashiThemeProps(
            context = context,
            isNight = isNight,
            is3DView = is3DView,
            currentLocation = currentLocation,
            currentBearing = currentBearing,
            speedKmh = speedKmh,
            tripDistanceKm = tripDistanceKm,
            tripMinutes = tripMinutes,
            weatherText = weatherText,
            mediaTitle = if (nowPlaying.isActive) nowPlaying.title else "اضغط للتشغيل",
            mediaArtist = if (nowPlaying.isActive) nowPlaying.artist else btDeviceName,
            mediaIsPlaying = nowPlaying.isActive,
            btConnected = btConnected,
            btDeviceName = btDeviceName,
            radioPlaying = radioPlaying,
            radioIndex = radioIndex,
            activeRoute = activeRoute,
            currentStepIndex = currentStepIndex,
            selectedPin = selectedPin,
            selectedPinName = selectedPinName,
            iconTheme = iconTheme,
            customHue = sunnyAccentHue,
            carMarkerStyle = carMarkerStyle,
            carMarkerColor = carMarkerColor,
            onMapReady = { map -> mapRef = map },
            onMapTap = { latLng -> selectedPin = latLng; selectedPinName = "نقطة مختارة"; followCar = false },
            onExpandMap = { wallpaperMode = WallpaperMode.MAP; persist() },
            onOpenThemes = { showThemePicker = true },
            onOpenSettings = { showSettings = true },
            onOpenApps = { showAppsDrawer = true },
            onOpenRecent = { showRecentDialog = true },
            onOpenBluetooth = { showBluetoothDialog = true },
            onOpenRadio = { showRadioDialog = true },
            selectedCar = selectedCarModel,
            onOpenCarLibrary = { showCarLibrary = true },
            onOpenColorWheel = { showColorWheelDialog = true },
            onPlayPauseRadio = { if (radioPlaying || radioLoading) stopRadio() else playRadioStation(radioIndex) },
            onMediaPrev = { sendMediaKey(audioManager, KeyEvent.KEYCODE_MEDIA_PREVIOUS) },
            onMediaPlayPause = { sendMediaKey(audioManager, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) },
            onMediaNext = { sendMediaKey(audioManager, KeyEvent.KEYCODE_MEDIA_NEXT) }
        )

        when (skin) {
            LauncherSkin.CARPLAY -> CarPlayThemeScreen(commonProps)
            LauncherSkin.COLOR_SPLIT -> ColorSplitThemeScreen(commonProps)
            LauncherSkin.HMI_NIGHT -> HmiNightThemeScreen(commonProps)
            LauncherSkin.PRO_DARK -> ProDarkThemeScreen(commonProps)
            else -> CarPlayThemeScreen(commonProps)
        }
        showThemeCommonDialogs()
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // BACKGROUND LAYER
        when {
            wallpaperMode == WallpaperMode.MAP -> {
                Real3DMapView(
                    isNight = isNight,
                    is3DView = is3DView,
                    carLocation = currentLocation,
                    carBearing = currentBearing,
                    carMarkerStyle = carMarkerStyle,
                    carMarkerColor = carMarkerColor,
                    selectedPin = selectedPin,
                    activeRouteGeoJson = activeRoute?.geoJson,
                    onMapReady = { map -> mapRef = map },
                    onMapTap = { latLng ->
                        selectedPin = latLng
                        selectedPinName = "نقطة مختارة"
                        followCar = false
                    }
                )
            }
            wallpaperMode == WallpaperMode.CUSTOM && customWpBitmap != null -> {
                Image(
                    bitmap = customWpBitmap!!.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(wallpaperBrush(wallpaperMode, skin, isNight))
                )
            }
        }

        // TOP START: Clock, Weather, Dates, Camera & Theme Buttons
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 18.dp, top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            val darkTextOnBg = !isNight && (wallpaperMode == WallpaperMode.MAP || wallpaperMode == WallpaperMode.SKIN_BG)
            val heroColor = if (darkTextOnBg) Color(0xFF0F172A) else Color.White
            Text(
                text = currentClock,
                fontSize = 44.sp,
                fontWeight = FontWeight.ExtraBold,
                color = heroColor
            )
            Text(
                text = "$weatherText  •  $gregDate" + if (hijriDate.isNotEmpty()) "  •  $hijriDate" else "",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = heroColor.copy(alpha = 0.88f)
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accentColor,
                    modifier = Modifier.clickable { showThemePicker = true }
                ) {
                    Text(
                        text = "الواجهات (${skin.label})",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                if (wallpaperMode == WallpaperMode.MAP) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = panelBg,
                        modifier = Modifier
                            .border(1.dp, subtleBorder, RoundedCornerShape(50))
                            .clickable {
                                is3DView = !is3DView
                                followCar = true
                                mapRef?.animateCamera(
                                    CameraUpdateFactory.newCameraPosition(
                                        CameraPosition.Builder()
                                            .target(currentLocation)
                                            .zoom(if (is3DView) 16.8 else 15.0)
                                            .tilt(if (is3DView) 58.0 else 0.0)
                                            .bearing(if (is3DView) currentBearing.toDouble() else 0.0)
                                            .build()
                                    )
                                )
                            }
                    ) {
                        Text(
                            text = if (is3DView) "3D" else "2D",
                            color = panelText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = panelBg,
                    modifier = Modifier
                        .border(1.dp, subtleBorder, RoundedCornerShape(50))
                        .clickable {
                            themeMode = when (themeMode) {
                                ThemeMode.AUTO -> ThemeMode.NIGHT
                                ThemeMode.NIGHT -> ThemeMode.DAY
                                ThemeMode.DAY -> ThemeMode.AUTO
                            }
                            persist()
                        }
                ) {
                    Text(
                        text = when (themeMode) {
                            ThemeMode.AUTO -> "تلقائي"
                            ThemeMode.DAY -> "نهار"
                            ThemeMode.NIGHT -> "ليل"
                        },
                        color = panelText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // STARTUP TRAVEL DUA BANNER
        if (showDuaBanner) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xEE0F172A),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp, start = 20.dp, end = 20.dp)
                    .widthIn(max = 460.dp)
                    .border(1.5.dp, Color(0xFF10B981), RoundedCornerShape(20.dp))
                    .clickable { showDuaBanner = false }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(22.dp))
                    Column {
                        Text("دعاء الركوب", color = Color(0xFF34D399), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Text(text = travelDuaText, color = Color.White, fontSize = 11.sp, lineHeight = 16.sp)
                    }
                }
            }
        }

        // TOP END: Navigation Banner + Tabbed Media/Bluetooth/Maps Card
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 16.dp, top = 12.dp)
                .width(275.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val currentStep = activeRoute?.steps?.getOrNull(currentStepIndex)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = accentColor,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(Color.White.copy(alpha = 0.22f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (activeRoute != null) Icons.Default.Navigation else Icons.Default.Search,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.clickable {
                                if (activeRoute == null && selectedPin == null) showSearchDialog = true
                            }
                        ) {
                            Text(
                                text = when {
                                    currentStep != null -> currentStep.instruction
                                    selectedPin != null -> if (routeLoading) "جاري حساب المسار..." else selectedPinName
                                    else -> "ابحث عن مكان..."
                                },
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    activeRoute != null -> "${activeRoute!!.distanceText} • ${activeRoute!!.durationText}"
                                    selectedPin != null -> "اضغط «روح له» لبدء التوجيه"
                                    hasGpsFix -> "تم تحديد موقعك"
                                    else -> "وسط البلد (شغّل الموقع لتحديد مكانك)"
                                },
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 10.sp,
                                maxLines = 1
                            )
                        }
                    }

                    if (activeRoute != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    voiceMuted = !voiceMuted
                                    if (voiceMuted) runCatching { tts.stop() }
                                    persist()
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = if (voiceMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                    contentDescription = if (voiceMuted) "تشغيل الصوت" else "كتم الصوت",
                                    tint = if (voiceMuted) Color(0xFFFCA5A5) else Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    val target = activeRoute?.target ?: return@IconButton
                                    val name = activeRoute?.targetName ?: "الوجهة"
                                    startNavigationTo(target, name, isReroute = true)
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "إعادة حساب المسار",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            TextButton(
                                onClick = { activeRoute = null },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text("إلغاء", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    } else if (selectedPin != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(
                                onClick = { selectedPin = null },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Button(
                                onClick = {
                                    val dest = selectedPin ?: return@Button
                                    startNavigationTo(dest, selectedPinName)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = accentColor),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp),
                                enabled = !routeLoading
                            ) {
                                Text("روح له", fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                            }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    voiceMuted = !voiceMuted
                                    if (voiceMuted) runCatching { tts.stop() }
                                    persist()
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = if (voiceMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                    contentDescription = if (voiceMuted) "تشغيل الصوت" else "كتم الصوت",
                                    tint = if (voiceMuted) Color(0xFFFCA5A5) else Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = { launchVoiceSearch() }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.Mic, contentDescription = "بحث صوتي", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { showSearchDialog = true }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.Search, contentDescription = "بحث", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // QUICK CATEGORY PILLS BAR (matching Maps pill style)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QuickCategory.entries.forEach { cat ->
                    val pillBg = if (isNight) Color(0xE61E293B) else Color(0xF5FFFFFF)
                    val pillContent = if (isNight) Color(0xFFF8FAFC) else Color(0xFF1F2937)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = pillBg,
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .border(1.dp, if (isNight) Color(0x4494A3B8) else Color(0x22000000), RoundedCornerShape(50))
                            .clickable {
                                searchInitialQuery = cat.label
                                scope.launch {
                                    val online = searchPhotonPlaces(cat.query, currentLocation)
                                        .map { it.copy(category = cat.name) }
                                    if (online.isNotEmpty()) {
                                        cachePlaces(online, cat.name)
                                        searchInitialResults = online
                                    } else {
                                        searchInitialResults = filterOfflinePlaces(offlinePlaces, cat.label, cat.name)
                                        Toast.makeText(context, "أوفلاين: عرض الأماكن المحفوظة", Toast.LENGTH_SHORT).show()
                                    }
                                    showSearchDialog = true
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(cat.icon, contentDescription = cat.label, tint = pillContent, modifier = Modifier.size(14.dp))
                            Text(cat.label, color = pillContent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = panelBg,
                shadowElevation = 8.dp,
                modifier = Modifier.border(1.dp, subtleBorder, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(subCardBg, RoundedCornerShape(12.dp))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        WidgetTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (selected) accentColor else Color.Transparent)
                                    .clickable { activeTab = tab }
                                    .padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tab.label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else panelText.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }

                    when (activeTab) {
                        WidgetTab.YOUTUBE -> {
                            val hasNotifAccess = remember(showSettings) {
                                NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.linearGradient(listOf(Color(0xFFDC2626), Color(0xFF9F1239))))
                                    .clickable {
                                        val yt = context.packageManager.getLaunchIntentForPackage("com.google.android.youtube")
                                            ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com"))
                                        recordRecentApp("com.google.android.youtube")
                                        safeLaunch(context, yt)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Text(
                                        text = if (nowPlaying.isActive) nowPlaying.title else "اضغط لفتح يوتيوب",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (nowPlaying.isActive) nowPlaying.artist.ifBlank { "جاري التشغيل" }
                                        else if (!hasNotifAccess) "فعّل قراءة اسم الأغنية من الإعدادات"
                                        else "جاهز لعرض ما يعمل الآن",
                                        color = Color.White.copy(alpha = 0.88f),
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { sendMediaKey(audioManager, KeyEvent.KEYCODE_MEDIA_PREVIOUS) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Default.SkipPrevious, contentDescription = "السابق", tint = panelText)
                                }
                                FilledIconButton(
                                    onClick = {
                                        isPlayingMock = !isPlayingMock
                                        sendMediaKey(audioManager, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                                    },
                                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = accentColor),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingMock) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "تشغيل أو إيقاف",
                                        tint = Color.White
                                    )
                                }
                                IconButton(
                                    onClick = { sendMediaKey(audioManager, KeyEvent.KEYCODE_MEDIA_NEXT) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Default.SkipNext, contentDescription = "التالي", tint = panelText)
                                }
                            }
                        }

                        WidgetTab.BLUETOOTH -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(subCardBg, RoundedCornerShape(12.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(30.dp).background(accentColor, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Bluetooth, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("صوت البلوتوث والوسائط", color = panelText, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    Text("تحكم فوري في مستوى الصوت", color = panelText.copy(alpha = 0.7f), fontSize = 10.sp)
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.VolumeUp, contentDescription = null, tint = panelText, modifier = Modifier.size(18.dp))
                                Slider(
                                    value = currentVolume,
                                    onValueChange = { v ->
                                        currentVolume = v
                                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (v * maxVol).roundToInt(), 0)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                Text("${(currentVolume * 100).roundToInt()}%", color = panelText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = { safeLaunch(context, Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) },
                                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                    modifier = Modifier.weight(1f).height(32.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp)
                                ) {
                                    Text("إعدادات BT", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { safeLaunch(context, Intent(Intent.ACTION_DIAL)) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                    modifier = Modifier.weight(1f).height(32.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp)
                                ) {
                                    Text("مكالمة", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        WidgetTab.MAPS -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = {
                                            val h = homeLatLng
                                            if (h != null) startNavigationTo(h, "البيت")
                                            else saveHome(selectedPin ?: currentLocation)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D9488)),
                                        modifier = Modifier.weight(1f).height(34.dp),
                                        contentPadding = PaddingValues(horizontal = 4.dp)
                                    ) {
                                        Text(if (homeLatLng != null) "البيت" else "حفظ البيت", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Button(
                                        onClick = {
                                            val w = workLatLng
                                            if (w != null) startNavigationTo(w, "العمل")
                                            else saveWork(selectedPin ?: currentLocation)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
                                        modifier = Modifier.weight(1f).height(34.dp),
                                        contentPadding = PaddingValues(horizontal = 4.dp)
                                    ) {
                                        Text(if (workLatLng != null) "العمل" else "حفظ العمل", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Button(
                                    onClick = { showSearchDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                    modifier = Modifier.fillMaxWidth().height(34.dp)
                                ) {
                                    Text("بحث عن شارع أو محل", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                if (activeRoute != null || selectedPin != null) {
                                    OutlinedButton(
                                        onClick = { activeRoute = null; selectedPin = null },
                                        modifier = Modifier.fillMaxWidth().height(32.dp),
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Text("مسح الدبوس والمسار", color = panelText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // SPEEDOMETER + TRIP COMPUTER (Bottom Start / Right)
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 18.dp, bottom = 92.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isOverSpeed) Color(0xDD991B1B) else panelBg,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .border(2.dp, if (isOverSpeed) Color(0xFFEF4444) else subtleBorder, RoundedCornerShape(20.dp))
                    .clickable {
                        followCar = true
                        mapRef?.animateCamera(
                            CameraUpdateFactory.newCameraPosition(
                                CameraPosition.Builder()
                                    .target(currentLocation)
                                    .zoom(if (is3DView) 16.8 else 15.2)
                                    .tilt(if (is3DView) 58.0 else 0.0)
                                    .bearing(if (is3DView) currentBearing.toDouble() else 0.0)
                                    .build()
                            )
                        )
                    }
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = speedKmh.toString(),
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isOverSpeed) Color.White else panelText
                    )
                    Text(
                        text = if (isOverSpeed) "تجاوزت $speedLimit!" else "كم/س",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isOverSpeed) Color(0xFFFEE2E2) else panelText.copy(alpha = 0.7f)
                    )
                }
            }

            // Trip Computer Pill
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = panelBg,
                modifier = Modifier
                    .border(1.dp, subtleBorder, RoundedCornerShape(16.dp))
                    .clickable {
                        tripDistanceKm = 0.0
                        tripStartTimeMs = System.currentTimeMillis()
                        Toast.makeText(context, "تم تصفير بيانات الرحلة", Toast.LENGTH_SHORT).show()
                    }
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(
                        text = String.format(Locale.US, "الرحلة: %.1f كم", tripDistanceKm),
                        color = panelText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "المدة: $tripMinutes د • اضغط للتصفير",
                        color = panelText.copy(alpha = 0.7f),
                        fontSize = 9.sp
                    )
                }
            }
        }

        // RECENTER BUTTON
        if (wallpaperMode == WallpaperMode.MAP) {
            FloatingActionButton(
                onClick = {
                    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                    val gpsOn = runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)
                    val netOn = runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)
                    if (!gpsOn && !netOn) {
                        Toast.makeText(context, "شغّل زرار الموقع (Location) في إعدادات التابلت", Toast.LENGTH_LONG).show()
                        safeLaunch(context, Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    } else if (!hasGpsFix) {
                        Toast.makeText(context, "جاري البحث عن موقعك... حاول قرب الشباك أو فعّل دقة الموقع", Toast.LENGTH_LONG).show()
                    }
                    followCar = true
                    mapRef?.animateCamera(
                        CameraUpdateFactory.newCameraPosition(
                            CameraPosition.Builder()
                                .target(currentLocation)
                                .zoom(if (is3DView) 16.8 else 15.2)
                                .tilt(if (is3DView) 58.0 else 0.0)
                                .bearing(if (is3DView) currentBearing.toDouble() else 0.0)
                                .build()
                        )
                    )
                },
                containerColor = panelBg,
                contentColor = accentColor,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 92.dp)
                    .size(46.dp)
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = "موقعي")
            }
        }

        // BOTTOM DOCK BAR
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = panelBg,
                shadowElevation = 12.dp,
                modifier = Modifier.border(1.dp, subtleBorder, RoundedCornerShape(22.dp))
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DockButton("يوتيوب", Icons.Default.PlayCircleFilled, Color(0xFFEF4444), iconTheme, panelText, sunnyAccentHue) {
                        activeTab = WidgetTab.YOUTUBE
                    }
                    DockButton("بلوتوث", Icons.Default.Headphones, Color(0xFF2563EB), iconTheme, panelText, sunnyAccentHue) {
                        showBluetoothDialog = true
                    }
                    DockButton("الموسيقى", Icons.Default.MusicNote, Color(0xFFEC4899), iconTheme, panelText, sunnyAccentHue) {
                        showRadioDialog = true
                    }
                    DockButton("خرائط", Icons.Default.Map, Color(0xFF06B6D4), iconTheme, panelText, sunnyAccentHue) {
                        wallpaperMode = WallpaperMode.MAP
                        activeTab = WidgetTab.MAPS
                        persist()
                    }
                    DockButton("الهاتف", Icons.Default.Call, Color(0xFF22C55E), iconTheme, panelText, sunnyAccentHue) {
                        safeLaunch(context, Intent(Intent.ACTION_DIAL))
                    }
                    DockButton("كل التطبيقات", Icons.Default.GridView, Color(0xFF6366F1), iconTheme, panelText, sunnyAccentHue) {
                        showAppsDrawer = true
                    }
                    DockButton("الإعدادات", Icons.Default.Tune, Color(0xFF64748B), iconTheme, panelText, sunnyAccentHue) {
                        showSettings = true
                    }
                    DockButton("المفتوحة", Icons.Default.Layers, Color(0xFF334155), iconTheme, panelText, sunnyAccentHue) {
                        showRecentDialog = true
                    }
                    DockButton("ماشي", Icons.Default.Navigation, Color(0xFF1D4ED8), iconTheme, panelText, sunnyAccentHue) {
                        showThemePicker = true
                    }
                }
            }
        }

        // VISUAL THEME PICKER ("اختر شكل شاشة سيارتك")
        if (showThemePicker) {
            ThemePickerDialog(
                currentSkin = skin,
                onSelectSkin = { chosen ->
                    skin = chosen
                    wallpaperMode = if (chosen.usesMapByDefault) WallpaperMode.MAP else WallpaperMode.SKIN_BG
                    persist()
                    showThemePicker = false
                },
                onDismiss = { showThemePicker = false }
            )
        }
        if (showRadioDialog) {
            RadioPlayerDialog(
                accent = accentColor,
                isPlaying = radioPlaying,
                isLoading = radioLoading,
                currentIndex = radioIndex,
                onSelectStation = { playRadioStation(it) },
                onStop = { stopRadio() },
                onOpenFmApp = { launchCarFmRadio(context) },
                onDismiss = { showRadioDialog = false }
            )
        }
        if (showBluetoothDialog) {
            BluetoothThemeDialog(
                accent = accentColor,
                btConnected = btConnected,
                btDeviceName = btDeviceName,
                mediaTitle = if (nowPlaying.isActive) nowPlaying.title else "صوت البلوتوث",
                mediaArtist = if (nowPlaying.isActive) nowPlaying.artist else btDeviceName,
                mediaIsPlaying = nowPlaying.isActive,
                currentVolume = currentVolume,
                onVolumeChange = { v ->
                    currentVolume = v
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (v * maxVol).roundToInt(), 0)
                },
                onPrev = { sendMediaKey(audioManager, KeyEvent.KEYCODE_MEDIA_PREVIOUS) },
                onPlayPause = { sendMediaKey(audioManager, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) },
                onNext = { sendMediaKey(audioManager, KeyEvent.KEYCODE_MEDIA_NEXT) },
                onOpenSystemBt = { safeLaunch(context, Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) },
                onDismiss = { showBluetoothDialog = false }
            )
        }

        if (showSearchDialog) {
            PlaceSearchDialog(
                nearLocation = currentLocation,
                initialQuery = searchInitialQuery,
                initialResults = searchInitialResults,
                offlinePlaces = offlinePlaces,
                onCacheResults = { cachePlaces(it) },
                onDismiss = {
                    showSearchDialog = false
                    searchInitialQuery = ""
                    searchInitialResults = emptyList()
                },
                onSelectPlace = { place ->
                    showSearchDialog = false
                    wallpaperMode = WallpaperMode.MAP
                    selectedPin = place.latLng
                    selectedPinName = place.name
                    followCar = false
                    mapRef?.animateCamera(
                        CameraUpdateFactory.newCameraPosition(
                            CameraPosition.Builder()
                                .target(place.latLng)
                                .zoom(16.0)
                                .tilt(if (is3DView) 58.0 else 0.0)
                                .build()
                        )
                    )
                }
            )
        }

        if (showCarLibrary) {
            CarLibraryDialog(
                selected = selectedCarModel,
                onSelect = { model ->
                    selectedCarModel = model
                    persist()
                    showCarLibrary = false
                },
                onDismiss = { showCarLibrary = false }
            )
        }
        if (showColorWheelDialog) {
            ColorWheelPickerDialog(
                currentHue = sunnyAccentHue,
                onHueChange = {
                    sunnyAccentHue = it
                    persist()
                },
                onDismiss = { showColorWheelDialog = false }
            )
        }
        if (showSettings) {
            SettingsDialog(
                context = context,
                themeMode = themeMode,
                wallpaperMode = wallpaperMode,
                iconTheme = iconTheme,
                carMarkerStyle = carMarkerStyle,
                carMarkerColor = carMarkerColor,
                duaEnabled = duaEnabled,
                speedLimit = speedLimit,
                onDismiss = { showSettings = false },
                onCarStyleChange = { carMarkerStyle = it; persist() },
                onCarColorChange = { carMarkerColor = it; persist() },
                onDuaEnabledChange = { duaEnabled = it; persist() },
                hasCustomDua = hasCustomDua,
                onPickCustomDua = { duaAudioPicker.launch("audio/*") },
                onClearCustomDua = {
                    try { customDuaFile.delete() } catch (_: Exception) {}
                    hasCustomDua = false
                    Toast.makeText(context, "تم العودة للصوت العادي", Toast.LENGTH_SHORT).show()
                },
                onTestNavVoice = { speakArabic("بعد 200 متر، انعطف يميناً نحو وجهتك", ignoreMute = true) },
                onReplayDua = { showDuaBanner = true; playTravelDua(ignoreMute = true) },
                onThemeModeChange = { themeMode = it; persist() },
                onWallpaperChange = {
                    if (it == WallpaperMode.CUSTOM && customWpBitmap == null) {
                        imagePicker.launch("image/*")
                    } else {
                        wallpaperMode = it
                        persist()
                    }
                },
                onPickCustomPhoto = { imagePicker.launch("image/*") },
                onIconThemeChange = { iconTheme = it; persist() },
                onSpeedLimitChange = { speedLimit = it; persist() },
                offlineDownloading = offlineDownloading,
                offlineProgress = offlineProgress,
                offlineStatusText = offlineStatusText,
                offlinePlacesCount = offlinePlaces.size,
                onDownloadOfflineArea = { downloadOfflineArea() },
                sunnyAccentHue = sunnyAccentHue,
                onOpenCarLibrary = { showCarLibrary = true },
                onOpenColorWheel = { showColorWheelDialog = true },
                onSaveHomeHere = { saveHome(selectedPin ?: currentLocation) },
                onSaveWorkHere = { saveWork(selectedPin ?: currentLocation) }
            )
        }

        if (showAppsDrawer) {
            AppsDrawerDialog(
                context = context,
                onLaunchApp = { pkg -> recordRecentApp(pkg) },
                onDismiss = { showAppsDrawer = false }
            )
        }

        if (showRecentDialog) {
            RecentAppsDialog(
                context = context,
                recentPackages = recentPackages,
                onLaunchApp = { pkg -> recordRecentApp(pkg) },
                onClear = {
                    recentPackages = emptyList()
                    prefs.edit().remove("recent_pkgs").apply()
                },
                onDismiss = { showRecentDialog = false }
            )
        }
    }
}

@Composable
fun ThemePickerDialog(
    currentSkin: LauncherSkin,
    onSelectSkin: (LauncherSkin) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFF0B1120),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .border(1.dp, Color(0x3394A3B8), RoundedCornerShape(26.dp))
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("اختر شكل شاشة سيارتك", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = Color.White)
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(LauncherSkin.entries) { item ->
                        val selected = item == currentSkin
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF1E293B))
                                .border(if (selected) 2.5.dp else 1.dp, if (selected) item.accent else Color(0x33FFFFFF), RoundedCornerShape(18.dp))
                                .clickable { onSelectSkin(item) }
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.linearGradient(listOf(item.bgTop, item.bgBottom))),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "10:10",
                                    color = if (item.isDark) Color.White else Color(0xFF0F172A),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 20.sp
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 6.dp)
                                        .width(44.dp)
                                        .height(6.dp)
                                        .background(item.accent, RoundedCornerShape(50))
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(item.label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(item.subtitle, color = Color(0xFF94A3B8), fontSize = 10.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Real3DMapView(
    isNight: Boolean,
    is3DView: Boolean,
    carLocation: LatLng,
    carBearing: Float,
    carMarkerStyle: CarMarkerStyle,
    carMarkerColor: CarMarkerColor,
    selectedPin: LatLng?,
    activeRouteGeoJson: String?,
    onMapReady: (MapLibreMap) -> Unit,
    onMapTap: (LatLng) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapView = remember { MapView(context) }
    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var loadedStyle by remember { mutableStateOf<Style?>(null) }

    val styleUrl = if (isNight) {
        "https://tiles.openfreemap.org/styles/dark"
    } else {
        "https://tiles.openfreemap.org/styles/liberty"
    }

    val carArrowBmp = remember(carMarkerStyle, carMarkerColor) { createCarMarkerBitmap(carMarkerStyle, carMarkerColor.hex) }
    val redPinBmp = remember { createRedPinBitmap() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val bundledMbtilesPath = remember { prepareBundledMbtiles(context) }
    val hasBundledFonts = remember { hasBundledFontGlyphs(context) }

    LaunchedEffect(styleUrl, mapRef, isNight) {
        val map = mapRef ?: return@LaunchedEffect
        val online = isNetworkAvailable(context)
        val styleBuilder = if (!online && bundledMbtilesPath != null) {
            Style.Builder().fromJson(buildOfflineVectorStyleJson(bundledMbtilesPath, isNight, hasBundledFonts))
        } else {
            Style.Builder().fromUri(styleUrl)
        }
        map.setStyle(styleBuilder) { style ->
            if (online) {
                add3DBuildingsLayer(style, isNight)
            } else {
                addOffline3DBuildingsLayer(style, isNight)
            }
            setupDynamicLayers(style, carArrowBmp, redPinBmp, carLocation, carBearing, selectedPin, activeRouteGeoJson)
            loadedStyle = style
        }
    }

    LaunchedEffect(carArrowBmp, loadedStyle) {
        val style = loadedStyle ?: return@LaunchedEffect
        try {
            style.addImage("mojassam-car-arrow", carArrowBmp)
        } catch (_: Exception) {
        }
    }

    val renderedPos = remember { mutableStateOf(carLocation) }
    val renderedBrg = remember { mutableStateOf(carBearing) }
    val activeAnimator = remember { mutableStateOf<ValueAnimator?>(null) }

    DisposableEffect(Unit) {
        onDispose { activeAnimator.value?.cancel() }
    }

    LaunchedEffect(carLocation, carBearing, loadedStyle) {
        val style = loadedStyle ?: return@LaunchedEffect
        val startPos = renderedPos.value
        val startBrg = renderedBrg.value
        val distMeters = haversineMeters(startPos, carLocation)
        if (distMeters < 0.25 && abs(shortestAngleDelta(startBrg, carBearing)) < 0.8f) {
            return@LaunchedEffect
        }
        // If very large jump (e.g. first real GPS fix), snap immediately
        if (distMeters > 400.0) {
            activeAnimator.value?.cancel()
            renderedPos.value = carLocation
            renderedBrg.value = carBearing
            style.getSourceAs<GeoJsonSource>("mojassam-car-source")?.setGeoJson(pointGeoJson(carLocation))
            style.getLayerAs<SymbolLayer>("mojassam-car-layer")?.setProperties(iconRotate(carBearing))
            return@LaunchedEffect
        }
        activeAnimator.value?.cancel()
        val deltaLat = carLocation.latitude - startPos.latitude
        val deltaLng = carLocation.longitude - startPos.longitude
        val deltaBrg = shortestAngleDelta(startBrg, carBearing)
        val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 850L
            interpolator = LinearInterpolator()
            addUpdateListener { va ->
                val f = va.animatedValue as Float
                val interpPos = LatLng(startPos.latitude + deltaLat * f, startPos.longitude + deltaLng * f)
                val interpBrg = (startBrg + deltaBrg * f + 360f) % 360f
                renderedPos.value = interpPos
                renderedBrg.value = interpBrg
                style.getSourceAs<GeoJsonSource>("mojassam-car-source")?.setGeoJson(pointGeoJson(interpPos))
                style.getLayerAs<SymbolLayer>("mojassam-car-layer")?.setProperties(iconRotate(interpBrg))
            }
        }
        activeAnimator.value = animator
        animator.start()
    }

    LaunchedEffect(selectedPin, loadedStyle) {
        val style = loadedStyle ?: return@LaunchedEffect
        val pinJson = if (selectedPin != null) pointGeoJson(selectedPin) else emptyFeatureCollection()
        style.getSourceAs<GeoJsonSource>("mojassam-pin-source")?.setGeoJson(pinJson)
    }

    LaunchedEffect(activeRouteGeoJson, loadedStyle) {
        val style = loadedStyle ?: return@LaunchedEffect
        style.getSourceAs<GeoJsonSource>("mojassam-route-source")
            ?.setGeoJson(activeRouteGeoJson ?: emptyFeatureCollection())
    }

    AndroidView(
        factory = {
            mapView.apply {
                getMapAsync { map ->
                    mapRef = map
                    onMapReady(map)
                    map.uiSettings.isCompassEnabled = false
                    map.cameraPosition = CameraPosition.Builder()
                        .target(carLocation)
                        .zoom(16.8)
                        .tilt(if (is3DView) 58.0 else 0.0)
                        .build()

                    map.addOnMapClickListener { latLng ->
                        onMapTap(latLng)
                        true
                    }
                }
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}

private fun setupDynamicLayers(
    style: Style,
    carArrowBmp: Bitmap,
    redPinBmp: Bitmap,
    carLocation: LatLng,
    carBearing: Float,
    selectedPin: LatLng?,
    activeRouteGeoJson: String?
) {
    style.addSource(GeoJsonSource("mojassam-route-source", activeRouteGeoJson ?: emptyFeatureCollection()))
    style.addLayer(
        LineLayer("mojassam-route-line", "mojassam-route-source").apply {
            setProperties(
                lineColor(AndroidColor.parseColor("#2563EB")),
                lineWidth(9f),
                lineCap(Property.LINE_CAP_ROUND),
                lineJoin(Property.LINE_JOIN_ROUND)
            )
        }
    )

    style.addImage("mojassam-red-pin", redPinBmp)
    val pinJson = if (selectedPin != null) pointGeoJson(selectedPin) else emptyFeatureCollection()
    style.addSource(GeoJsonSource("mojassam-pin-source", pinJson))
    style.addLayer(
        SymbolLayer("mojassam-pin-layer", "mojassam-pin-source").apply {
            setProperties(
                iconImage("mojassam-red-pin"),
                iconAllowOverlap(true),
                iconIgnorePlacement(true),
                iconAnchor(Property.ICON_ANCHOR_BOTTOM)
            )
        }
    )

    style.addImage("mojassam-car-arrow", carArrowBmp)
    style.addSource(GeoJsonSource("mojassam-car-source", pointGeoJson(carLocation)))
    style.addLayer(
        SymbolLayer("mojassam-car-layer", "mojassam-car-source").apply {
            setProperties(
                iconImage("mojassam-car-arrow"),
                iconAllowOverlap(true),
                iconIgnorePlacement(true),
                iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
                iconRotate(carBearing),
                iconSize(1.0f)
            )
        }
    )
}

private fun add3DBuildingsLayer(style: Style, isNight: Boolean) {
    try {
        if (style.getSource("openfreemap_3d") == null) {
            style.addSource(VectorSource("openfreemap_3d", "https://tiles.openfreemap.org/planet"))
        }
        if (style.getLayer("mojassam-3d-buildings") != null) return

        val layer = FillExtrusionLayer("mojassam-3d-buildings", "openfreemap_3d").apply {
            sourceLayer = "building"
            minZoom = 13.5f
            setProperties(
                fillExtrusionColor(if (isNight) AndroidColor.parseColor("#334155") else AndroidColor.parseColor("#CBD5E1")),
                fillExtrusionHeight(get("render_height")),
                fillExtrusionBase(get("render_min_height")),
                fillExtrusionOpacity(0.92f)
            )
        }
        style.addLayer(layer)
    } catch (_: Exception) {}
}

private fun addOffline3DBuildingsLayer(style: Style, isNight: Boolean) {
    try {
        if (style.getSource("cairo") == null) return
        if (style.getLayer("mojassam-offline-3d-buildings") != null) return
        val layer = FillExtrusionLayer("mojassam-offline-3d-buildings", "cairo").apply {
            sourceLayer = "buildings"
            minZoom = 13.8f
            setProperties(
                fillExtrusionColor(if (isNight) AndroidColor.parseColor("#2A2242") else AndroidColor.parseColor("#CBD5E1")),
                fillExtrusionHeight(literal(14.0)),
                fillExtrusionBase(literal(0.0)),
                fillExtrusionOpacity(0.85f)
            )
        }
        style.addLayer(layer)
    } catch (_: Exception) {}
}

private fun createCarMarkerBitmap(markerStyle: CarMarkerStyle, colorHex: String): Bitmap {
    val size = 140
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cx = size / 2f
    val cy = size / 2f
    val mainColor = AndroidColor.parseColor(colorHex)

    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(65, AndroidColor.red(mainColor), AndroidColor.green(mainColor), AndroidColor.blue(mainColor))
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, 56f, glowPaint)

    val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.WHITE; style = Paint.Style.FILL }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mainColor; style = Paint.Style.FILL }
    val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.rgb(
            (AndroidColor.red(mainColor) * 0.72f).toInt(),
            (AndroidColor.green(mainColor) * 0.72f).toInt(),
            (AndroidColor.blue(mainColor) * 0.72f).toInt()
        )
        style = Paint.Style.FILL
    }
    val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#0F172A"); style = Paint.Style.FILL }
    val headlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#FEF08A"); style = Paint.Style.FILL }
    val taillightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#DC2626"); style = Paint.Style.FILL }

    when (markerStyle) {
        CarMarkerStyle.ARROW -> {
            val outer = Path().apply {
                moveTo(cx, cy - 44f)
                lineTo(cx + 34f, cy + 34f)
                lineTo(cx, cy + 16f)
                lineTo(cx - 34f, cy + 34f)
                close()
            }
            canvas.drawPath(outer, whitePaint)
            val right = Path().apply {
                moveTo(cx, cy - 35f); lineTo(cx + 25f, cy + 25f); lineTo(cx, cy + 10f); close()
            }
            val left = Path().apply {
                moveTo(cx, cy - 35f); lineTo(cx - 25f, cy + 25f); lineTo(cx, cy + 10f); close()
            }
            canvas.drawPath(right, darkPaint)
            canvas.drawPath(left, bodyPaint)
        }

        CarMarkerStyle.SEDAN -> {
            canvas.drawRoundRect(cx - 28f, cy - 52f, cx + 28f, cy + 52f, 20f, 20f, whitePaint)
            canvas.drawRoundRect(cx - 24f, cy - 48f, cx + 24f, cy + 48f, 17f, 17f, bodyPaint)
            canvas.drawRoundRect(cx - 19f, cy - 22f, cx + 19f, cy - 4f, 6f, 6f, glassPaint)
            canvas.drawRoundRect(cx - 17f, cy + 18f, cx + 17f, cy + 32f, 5f, 5f, glassPaint)
            canvas.drawRoundRect(cx - 17f, cy - 6f, cx + 17f, cy + 19f, 5f, 5f, darkPaint)
            canvas.drawRect(cx - 18f, cy - 47f, cx - 8f, cy - 42f, headlightPaint)
            canvas.drawRect(cx + 8f, cy - 47f, cx + 18f, cy - 42f, headlightPaint)
            canvas.drawRect(cx - 18f, cy + 42f, cx - 8f, cy + 46f, taillightPaint)
            canvas.drawRect(cx + 8f, cy + 42f, cx + 18f, cy + 46f, taillightPaint)
        }

        CarMarkerStyle.SUV -> {
            canvas.drawRoundRect(cx - 32f, cy - 54f, cx + 32f, cy + 54f, 16f, 16f, whitePaint)
            canvas.drawRoundRect(cx - 28f, cy - 50f, cx + 28f, cy + 50f, 13f, 13f, bodyPaint)
            canvas.drawRoundRect(cx - 21f, cy - 24f, cx + 21f, cy - 6f, 5f, 5f, glassPaint)
            canvas.drawRoundRect(cx - 21f, cy - 7f, cx + 21f, cy + 36f, 6f, 6f, darkPaint)
            canvas.drawRect(cx - 17f, cy - 4f, cx - 13f, cy + 32f, whitePaint)
            canvas.drawRect(cx + 13f, cy - 4f, cx + 17f, cy + 32f, whitePaint)
            canvas.drawRect(cx - 22f, cy - 49f, cx - 10f, cy - 44f, headlightPaint)
            canvas.drawRect(cx + 10f, cy - 49f, cx + 22f, cy - 44f, headlightPaint)
            canvas.drawRect(cx - 22f, cy + 45f, cx - 10f, cy + 49f, taillightPaint)
            canvas.drawRect(cx + 10f, cy + 45f, cx + 22f, cy + 49f, taillightPaint)
        }

        CarMarkerStyle.SPORT -> {
            canvas.drawRoundRect(cx - 29f, cy - 54f, cx + 29f, cy + 54f, 24f, 24f, whitePaint)
            canvas.drawRoundRect(cx - 25f, cy - 50f, cx + 25f, cy + 50f, 20f, 20f, bodyPaint)
            canvas.drawRect(cx - 3f, cy - 50f, cx + 3f, cy + 50f, whitePaint)
            canvas.drawRoundRect(cx - 19f, cy - 20f, cx + 19f, cy + 2f, 10f, 10f, glassPaint)
            canvas.drawRoundRect(cx - 16f, cy + 2f, cx + 16f, cy + 22f, 6f, 6f, darkPaint)
            canvas.drawRoundRect(cx - 24f, cy + 38f, cx + 24f, cy + 45f, 3f, 3f, glassPaint)
            canvas.drawRect(cx - 19f, cy - 49f, cx - 8f, cy - 44f, headlightPaint)
            canvas.drawRect(cx + 8f, cy - 49f, cx + 19f, cy - 44f, headlightPaint)
        }
    }
    return bmp
}

private fun createRedPinBitmap(): Bitmap {
    val w = 72
    val h = 92
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cx = w / 2f

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        style = Paint.Style.FILL
    }
    val pinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#EF4444")
        style = Paint.Style.FILL
    }

    val pinPath = Path().apply {
        moveTo(cx, h - 4f)
        cubicTo(cx - 28f, 52f, cx - 28f, 10f, cx, 10f)
        cubicTo(cx + 28f, 10f, cx + 28f, 52f, cx, h - 4f)
        close()
    }
    canvas.drawPath(pinPath, borderPaint)

    val innerPinPath = Path().apply {
        moveTo(cx, h - 10f)
        cubicTo(cx - 22f, 50f, cx - 22f, 16f, cx, 16f)
        cubicTo(cx + 22f, 16f, cx + 22f, 50f, cx, h - 10f)
        close()
    }
    canvas.drawPath(innerPinPath, pinPaint)
    canvas.drawCircle(cx, 36f, 9f, borderPaint)
    return bmp
}

private fun pointGeoJson(latLng: LatLng): String =
    """{"type":"FeatureCollection","features":[{"type":"Feature","properties":{},"geometry":{"type":"Point","coordinates":[${latLng.longitude},${latLng.latitude}]}}]}"""

private fun emptyFeatureCollection(): String =
    """{"type":"FeatureCollection","features":[]}"""

private fun sendMediaKey(audioManager: AudioManager, keyCode: Int) {
    try {
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    } catch (_: Exception) {
    }
}

@Composable
fun DockButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    theme: IconTheme,
    textColor: Color,
    customHue: Float = 215f,
    onClick: () -> Unit
) {
    val customCol = Color.hsv(customHue, 0.78f, 0.94f)
    val customColDark = Color.hsv(customHue, 0.85f, 0.70f)
    val shape = RoundedCornerShape(15.dp)

    val bgModifier = when (theme) {
        IconTheme.DEFAULT -> Modifier
            .shadow(6.dp, shape)
            .background(
                Brush.verticalGradient(listOf(accent.copy(alpha = 0.88f), accent)),
                shape
            )
            .border(1.dp, Color.White.copy(alpha = 0.42f), shape)
        IconTheme.GLASS -> Modifier
            .shadow(3.dp, shape)
            .background(
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.48f), Color.White.copy(alpha = 0.16f))),
                shape
            )
            .border(1.2.dp, Color.White.copy(alpha = 0.75f), shape)
        IconTheme.CUSTOM -> Modifier
            .shadow(5.dp, shape)
            .background(
                Brush.verticalGradient(listOf(customCol, customColDark)),
                shape
            )
            .border(1.dp, Color.White.copy(alpha = 0.35f), shape)
        IconTheme.GOLD -> Modifier
            .shadow(5.dp, shape)
            .background(
                Brush.linearGradient(listOf(Color(0xFFFDE68A), Color(0xFFD97706), Color(0xFF78350F))),
                shape
            )
            .border(1.dp, Color(0xFFFEF3C7), shape)
        IconTheme.NEON -> Modifier
            .shadow(4.dp, shape)
            .background(Color(0xFF0F172A), shape)
            .border(2.dp, customCol, shape)
    }

    val tint = when (theme) {
        IconTheme.DEFAULT -> Color.White
        IconTheme.GLASS -> accent
        IconTheme.CUSTOM -> Color.White
        IconTheme.GOLD -> Color(0xFF1C1917)
        IconTheme.NEON -> customCol
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.size(46.dp).clip(shape).then(bgModifier),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(25.dp))
        }
        Spacer(Modifier.height(3.dp))
        Text(text = label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = textColor)
    }
}

@Composable
fun PlaceSearchDialog(
    nearLocation: LatLng,
    initialQuery: String = "",
    initialResults: List<SearchPlace> = emptyList(),
    offlinePlaces: List<SearchPlace> = emptyList(),
    onCacheResults: (List<SearchPlace>) -> Unit = {},
    onDismiss: () -> Unit,
    onSelectPlace: (SearchPlace) -> Unit
) {
    val scope = rememberCoroutineScope()
    var query by remember(initialQuery) { mutableStateOf(initialQuery) }
    var results by remember(initialResults) {
        mutableStateOf(if (initialResults.isNotEmpty()) initialResults else offlinePlaces.take(10))
    }
    var loading by remember { mutableStateOf(false) }
    var showingOffline by remember(initialResults) { mutableStateOf(initialResults.isEmpty() && offlinePlaces.isNotEmpty()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF0F172A),
            modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp).border(1.dp, Color(0x3394A3B8), RoundedCornerShape(24.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("بحث عن مكان أو شارع", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = Color.White) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("اكتب اسم شارع أو محل...", fontSize = 13.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (query.isBlank()) return@Button
                            loading = true
                            showingOffline = false
                            scope.launch {
                                val online = searchPhotonPlaces(query, nearLocation)
                                if (online.isNotEmpty()) {
                                    onCacheResults(online)
                                    results = online
                                } else {
                                    results = filterOfflinePlaces(offlinePlaces, query)
                                    showingOffline = true
                                }
                                loading = false
                            }
                        },
                        enabled = !loading
                    ) { Text(if (loading) "..." else "بحث") }
                }
                if (query.isNotBlank()) {
                    val ctx = LocalContext.current
                    OutlinedButton(
                        onClick = { openOfflineNavSearch(ctx, query) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Directions, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("مسار أوفلاين عبر Organic Maps / OsmAnd", color = Color(0xFF34D399), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (showingOffline) {
                    Text("أماكن محفوظة (تعمل بدون إنترنت):", color = Color(0xFF34D399), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(results) { place ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF1E293B),
                            modifier = Modifier.fillMaxWidth().clickable { onSelectPlace(place) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(place.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                if (place.subtitle.isNotBlank()) Text(place.subtitle, color = Color(0xFF94A3B8), fontSize = 11.sp)
                            }
                        }
                    }
                    if (!loading && results.isEmpty()) {
                        item {
                            Text("مفيش نتائج محفوظة — جرّب مع إنترنت أول مرة علشان يتخزن تلقائي", color = Color(0xFF94A3B8), fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(
    context: Context,
    themeMode: ThemeMode,
    wallpaperMode: WallpaperMode,
    iconTheme: IconTheme,
    carMarkerStyle: CarMarkerStyle,
    carMarkerColor: CarMarkerColor,
    duaEnabled: Boolean,
    speedLimit: Int,
    hasCustomDua: Boolean = false,
    onPickCustomDua: () -> Unit = {},
    onClearCustomDua: () -> Unit = {},
    onTestNavVoice: () -> Unit = {},
    onDismiss: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onWallpaperChange: (WallpaperMode) -> Unit,
    onPickCustomPhoto: () -> Unit,
    onIconThemeChange: (IconTheme) -> Unit,
    onCarStyleChange: (CarMarkerStyle) -> Unit,
    onCarColorChange: (CarMarkerColor) -> Unit,
    onDuaEnabledChange: (Boolean) -> Unit,
    onReplayDua: () -> Unit,
    onSpeedLimitChange: (Int) -> Unit,
    offlineDownloading: Boolean = false,
    offlineProgress: Int = 0,
    offlineStatusText: String = "",
    offlinePlacesCount: Int = 0,
    onDownloadOfflineArea: () -> Unit = {},
    sunnyAccentHue: Float = 272f,
    onOpenColorWheel: () -> Unit = {},
    onOpenCarLibrary: () -> Unit = {},
    onSaveHomeHere: () -> Unit,
    onSaveWorkHere: () -> Unit
) {
    val hasNotifAccess = NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF0F172A),
            modifier = Modifier.fillMaxWidth().heightIn(max = 500.dp).border(1.dp, Color(0x3394A3B8), RoundedCornerShape(24.dp))
        ) {
            LazyColumn(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    val sp = remember { context.getSharedPreferences("mojassam_prefs", Context.MODE_PRIVATE) }
                    var langEn by remember { mutableStateOf(sp.getString("app_lang", "ar") == "en") }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF1E293B),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("اللغة / Language", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(if (langEn) "Interface: English" else "الواجهة: العربية", color = Color(0xFF94A3B8), fontSize = 11.sp)
                            }
                            Button(
                                onClick = {
                                    langEn = !langEn
                                    sp.edit().putString("app_lang", if (langEn) "en" else "ar").apply()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(if (langEn) "العربية" else "English", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("إعدادات Mashi", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                        IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = Color.White) }
                    }
                }
                item {
                    // COLOR WHEEL PICKER FOR NISSAN SUNNY N17 THEME
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF1E293B),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.hsv(sunnyAccentHue, 0.72f, 0.96f).copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                            .clickable { onOpenColorWheel() }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .background(Color.hsv(sunnyAccentHue, 0.72f, 0.96f), CircleShape)
                                        .border(2.dp, Color.White, CircleShape)
                                )
                                Column {
                                    Text("عجلة ألوان الأيقونات والثيم", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("اختار لون مخصص للأيقونات (فعّل وضع «لون مخصص»)", color = Color(0xFFCBD5E1), fontSize = 10.sp)
                                }
                            }
                            Icon(Icons.Default.Palette, contentDescription = null, tint = Color.hsv(sunnyAccentHue, 0.72f, 0.96f))
                        }
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF1E293B),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFF334155), RoundedCornerShape(14.dp))
                            .clickable { onOpenCarLibrary() }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(26.dp))
                                Column {
                                    Text("مكتبة السيارات (اختر عربيتك)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("9 ماركات: Nissan • Toyota • Hyundai • Kia • MG • Skoda • Mercedes • BMW • BYD", color = Color(0xFFCBD5E1), fontSize = 9.sp)
                                }
                            }
                            Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = Color(0xFF94A3B8))
                        }
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF1E293B),
                        modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFF334155), RoundedCornerShape(14.dp))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("صوت دعاء الركوب والاتجاهات", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                if (hasCustomDua) "دعاء الركوب: ملف صوتي مخصص (أوفلاين ✓)" else "اختار ملف MP3 لدعاء الركوب بصوت الشيخ اللي تحبه",
                                color = if (hasCustomDua) Color(0xFF34D399) else Color(0xFFCBD5E1),
                                fontSize = 11.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(onClick = onPickCustomDua, modifier = Modifier.weight(1f).height(34.dp), contentPadding = PaddingValues(horizontal = 6.dp)) {
                                    Text("اختيار MP3 شيخ", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                if (hasCustomDua) {
                                    OutlinedButton(onClick = onClearCustomDua, modifier = Modifier.height(34.dp), contentPadding = PaddingValues(horizontal = 8.dp)) {
                                        Text("حذف", color = Color(0xFFFCA5A5), fontSize = 11.sp)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = onTestNavVoice, modifier = Modifier.weight(1f).height(34.dp), contentPadding = PaddingValues(horizontal = 6.dp)) {
                                    Text("تجربة صوت الاتجاهات", color = Color.White, fontSize = 10.sp)
                                }
                                OutlinedButton(
                                    onClick = {
                                        try { context.startActivity(Intent("com.android.settings.TTS_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                        catch (_: Exception) {
                                            try { context.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(34.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp)
                                ) {
                                    Text("تغيير صوت الجهاز", color = Color(0xFF93C5FD), fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
                item {
                    Text("الوضع النهاري / الليلي", color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { m ->
                            FilterChip(selected = themeMode == m, onClick = { onThemeModeChange(m) }, label = { Text(m.label, fontSize = 12.sp) })
                        }
                    }
                }
                item {
                    Text("الخلفية", color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WallpaperMode.entries.forEach { mode ->
                            FilterChip(selected = wallpaperMode == mode, onClick = { onWallpaperChange(mode) }, label = { Text(mode.label, fontSize = 12.sp) })
                        }
                    }
                    OutlinedButton(onClick = onPickCustomPhoto, modifier = Modifier.fillMaxWidth()) {
                        Text("اختيار صورة من جهازك كخلفية", color = Color.White, fontSize = 12.sp)
                    }
                }
                item {
                    Text("شكل الأيقونات", color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconTheme.entries.forEach { t ->
                            FilterChip(selected = iconTheme == t, onClick = { onIconThemeChange(t) }, label = { Text(t.label, fontSize = 12.sp) })
                        }
                    }
                }
                item {
                    Text("شكل علامة العربية على الخريطة", color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CarMarkerStyle.entries.forEach { st ->
                            FilterChip(selected = carMarkerStyle == st, onClick = { onCarStyleChange(st) }, label = { Text(st.label, fontSize = 11.sp) })
                        }
                    }
                    Text("لون علامة العربية", color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CarMarkerColor.entries.forEach { col ->
                            FilterChip(selected = carMarkerColor == col, onClick = { onCarColorChange(col) }, label = { Text(col.label, fontSize = 11.sp) })
                        }
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("نطق دعاء الركوب عند التشغيل", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = onReplayDua) { Text("تجربة", fontSize = 11.sp) }
                            Switch(checked = duaEnabled, onCheckedChange = onDuaEnabledChange)
                        }
                    }
                }
                item {
                    Text("تنبيه السرعة القصوى (كم/س)", color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 60, 80, 100, 120).forEach { lim ->
                            FilterChip(
                                selected = speedLimit == lim,
                                onClick = { onSpeedLimitChange(lim) },
                                label = { Text(if (lim == 0) "إيقاف" else "$lim", fontSize = 11.sp) }
                            )
                        }
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("الخريطة والأماكن أوفلاين (بدون إنترنت)", color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Button(
                            onClick = onDownloadOfflineArea,
                            enabled = !offlineDownloading,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (offlineDownloading) "جاري تحميل الخريطة... $offlineProgress%" else "تحميل خريطة منطقتك أوفلاين (15 كم)",
                                fontSize = 12.sp
                            )
                        }
                        if (offlineDownloading) {
                            LinearProgressIndicator(
                                progress = { offlineProgress / 100f },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Text(
                            text = "$offlineStatusText • أماكن محفوظة: $offlinePlacesCount",
                            color = Color(0xFF34D399),
                            fontSize = 11.sp
                        )
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onSaveHomeHere, modifier = Modifier.weight(1f)) { Text("حفظ البيت هنا", fontSize = 11.sp) }
                        Button(onClick = onSaveWorkHere, modifier = Modifier.weight(1f)) { Text("حفظ العمل هنا", fontSize = 11.sp) }
                    }
                }
                item {
                    OutlinedButton(
                        onClick = { safeLaunch(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (hasNotifAccess) "قراءة اسم الأغنية مفعّلة" else "تفعيل قراءة اسم الأغنية (YouTube/Music)",
                            color = if (hasNotifAccess) Color(0xFF34D399) else Color.White,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppsDrawerDialog(context: Context, onLaunchApp: (String) -> Unit, onDismiss: () -> Unit) {
    val apps = remember {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(intent, 0)
            .map { InstalledApp(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .sortedBy { it.label }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = Color(0xFF0F172A), modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("كل التطبيقات (${apps.size})", color = Color.White, fontWeight = FontWeight.ExtraBold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = Color.White) }
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 110.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(apps) { app ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF1E293B),
                            modifier = Modifier.clickable {
                                val launch = context.packageManager.getLaunchIntentForPackage(app.packageName)
                                if (launch != null) {
                                    onLaunchApp(app.packageName)
                                    safeLaunch(context, launch)
                                }
                                onDismiss()
                            }
                        ) {
                            Text(app.label, color = Color.White, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(12.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecentAppsDialog(
    context: Context,
    recentPackages: List<String>,
    onLaunchApp: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val pm = context.packageManager
    val apps = remember(recentPackages) {
        recentPackages.mapNotNull { pkg ->
            try {
                val info = pm.getApplicationInfo(pkg, 0)
                InstalledApp(pm.getApplicationLabel(info).toString(), pkg)
            } catch (_: Exception) {
                null
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = Color(0xFF0F172A), modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("التطبيقات المفتوحة (${apps.size})", color = Color.White, fontWeight = FontWeight.ExtraBold)
                    Row {
                        if (apps.isNotEmpty()) TextButton(onClick = onClear) { Text("مسح", color = Color(0xFFF87171)) }
                        IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = Color.White) }
                    }
                }
                if (apps.isEmpty()) {
                    Text("افتح أي تطبيق من قائمة التطبيقات وسيظهر هنا للتبديل السريع.", color = Color(0xFF94A3B8), fontSize = 13.sp, modifier = Modifier.padding(vertical = 18.dp))
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 115.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(apps) { app ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFF1E293B),
                                modifier = Modifier.clickable {
                                    val launch = pm.getLaunchIntentForPackage(app.packageName)
                                    if (launch != null) {
                                        onLaunchApp(app.packageName)
                                        safeLaunch(context, launch)
                                    }
                                    onDismiss()
                                }
                            ) {
                                Text(app.label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 2, textAlign = TextAlign.Center, modifier = Modifier.padding(14.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun wallpaperBrush(mode: WallpaperMode, skin: LauncherSkin, isNight: Boolean): Brush = when (mode) {
    WallpaperMode.SKIN_BG -> if (isNight) {
        Brush.linearGradient(listOf(skin.bgTop, skin.bgBottom))
    } else {
        Brush.linearGradient(listOf(Color(0xFFF8FAFC), skin.accent.copy(alpha = 0.24f), Color(0xFFE2E8F0)))
    }
    WallpaperMode.DESERT -> Brush.verticalGradient(
        if (isNight) listOf(Color(0xFF1E293B), Color(0xFFB45309), Color(0xFF29180C))
        else listOf(Color(0xFFFEF3C7), Color(0xFFF59E0B), Color(0xFFFDE68A))
    )
    WallpaperMode.SUNSET -> Brush.verticalGradient(
        if (isNight) listOf(Color(0xFF312E81), Color(0xFFBE123C), Color(0xFFEA580C), Color(0xFF0C1F38))
        else listOf(Color(0xFFFFEDD5), Color(0xFFFB923C), Color(0xFFF43F5E))
    )
    WallpaperMode.AURORA -> Brush.verticalGradient(
        if (isNight) listOf(Color(0xFF020617), Color(0xFF065F46), Color(0xFF022C22))
        else listOf(Color(0xFFECFDF5), Color(0xFF6EE7B7), Color(0xFFBAE6FD))
    )
    else -> if (isNight) {
        Brush.linearGradient(listOf(skin.bgTop, skin.bgBottom))
    } else {
        Brush.linearGradient(listOf(Color(0xFFF8FAFC), Color(0xFFE2E8F0)))
    }
}

private fun safeLaunch(context: Context, intent: Intent) {
    try {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "التطبيق غير متاح على الشاشة", Toast.LENGTH_SHORT).show()
    }
}

private fun getTimeText(): String = SimpleDateFormat("hh:mm a", Locale("ar")).format(Date())
private fun getGregorianDate(): String = SimpleDateFormat("EEEE d MMMM", Locale("ar")).format(Date())

private fun getHijriDate(): String {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        try {
            val fmt = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("ar"))
            fmt.format(HijrahDate.now()) + " هـ"
        } catch (_: Exception) {
            ""
        }
    } else ""
}

private fun computeIsNight(lat: Double, lng: Double): Boolean {
    val cal = Calendar.getInstance()
    val hour = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0
    val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
    val decl = Math.toRadians(23.45 * sin(Math.toRadians(360.0 / 365.0 * (dayOfYear - 81))))
    val latRad = Math.toRadians(lat.coerceIn(-60.0, 60.0))
    val cosH = (-tan(latRad) * tan(decl)).coerceIn(-0.99, 0.99)
    val halfDayHours = Math.toDegrees(acos(cosH)) / 15.0
    val tzHours = cal.timeZone.getOffset(cal.timeInMillis) / 3600000.0
    val solarNoon = 12.0 + tzHours - (lng / 15.0)
    return hour < (solarNoon - halfDayHours) || hour >= (solarNoon + halfDayHours)
}

private fun haversineMeters(a: LatLng, b: LatLng): Double {
    val r = 6371000.0
    val dLat = Math.toRadians(b.latitude - a.latitude)
    val dLng = Math.toRadians(b.longitude - a.longitude)
    val s1 = sin(dLat / 2.0)
    val s2 = sin(dLng / 2.0)
    val c = 2.0 * asin(sqrt(s1 * s1 + cos(Math.toRadians(a.latitude)) * cos(Math.toRadians(b.latitude)) * s2 * s2))
    return r * c
}

private fun translateManeuver(type: String, modifier: String, street: String): String {
    val base = when (type) {
        "depart" -> "ابدأ التحرك"
        "arrive" -> "وصلت إلى وجهتك"
        "roundabout", "rotary" -> "ادخل الدوار واخرج"
        "uturn" -> "ارجع يو تيرن"
        else -> when (modifier) {
            "right" -> "انعطف يميناً"
            "sharp right" -> "انعطف يميناً حاداً"
            "slight right" -> "انحرف قليلاً لليمين"
            "left" -> "انعطف يساراً"
            "sharp left" -> "انعطف يساراً حاداً"
            "slight left" -> "انحرف قليلاً لليسار"
            "uturn" -> "ارجع يو تيرن"
            else -> "استمر للأمام"
        }
    }
    return if (street.isNotBlank() && type != "arrive") "$base على $street" else base
}

private suspend fun fetchWeatherText(lat: Double, lng: Double): String? = withContext(Dispatchers.IO) {
    try {
        val urlStr = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lng&current_weather=true"
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6000
            readTimeout = 6000
        }
        if (conn.responseCode != 200) return@withContext null
        val json = JSONObject(conn.inputStream.bufferedReader().readText())
        val cw = json.getJSONObject("current_weather")
        val temp = cw.getDouble("temperature").roundToInt()
        val code = cw.optInt("weathercode", 0)
        val desc = when (code) {
            0 -> "صافي"
            1, 2 -> "غائم جزئياً"
            3 -> "غائم"
            in 45..48 -> "ضباب"
            in 51..67 -> "مطر خفيف"
            in 80..99 -> "مطر"
            else -> "معتدل"
        }
        "$temp° $desc"
    } catch (_: Exception) {
        null
    }
}

private suspend fun fetchOsrmRoute(start: LatLng, end: LatLng, targetName: String): RouteInfo? = withContext(Dispatchers.IO) {
    val mirrors = listOf(
        "https://routing.openstreetmap.de/routed-car/route/v1/driving/",
        "https://router.project-osrm.org/route/v1/driving/"
    )
    for (baseUrl in mirrors) {
        try {
            val urlStr = baseUrl +
                "${start.longitude},${start.latitude};${end.longitude},${end.latitude}" +
                "?overview=full&geometries=geojson&steps=true"
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "MojassamLauncher/2.2 (Android Car Launcher)")
                setRequestProperty("Accept", "application/json")
                connectTimeout = 10_000
                readTimeout = 10_000
            }
            if (conn.responseCode != 200) continue
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
            val json = JSONObject(body)
            val routes = json.optJSONArray("routes") ?: continue
            if (routes.length() == 0) continue
            val first = routes.getJSONObject(0)
            val distMeters = first.getDouble("distance")
            val durSeconds = first.getDouble("duration")
            val geometry = first.getJSONObject("geometry")

            val stepsList = mutableListOf<RouteStep>()
            val legs = first.optJSONArray("legs")
            if (legs != null && legs.length() > 0) {
                val stepsArr = legs.getJSONObject(0).optJSONArray("steps")
                if (stepsArr != null) {
                    for (i in 0 until stepsArr.length()) {
                        val s = stepsArr.getJSONObject(i)
                        val maneuver = s.getJSONObject("maneuver")
                        val locArr = maneuver.getJSONArray("location")
                        stepsList.add(
                            RouteStep(
                                instruction = translateManeuver(maneuver.optString("type", ""), maneuver.optString("modifier", ""), s.optString("name", "")),
                                distanceMeters = s.optDouble("distance", 0.0),
                                location = LatLng(locArr.getDouble(1), locArr.getDouble(0)),
                                streetName = s.optString("name", "")
                            )
                        )
                    }
                }
            }

            val distText = if (distMeters >= 1000) String.format(Locale.US, "%.1f كم", distMeters / 1000.0) else "${distMeters.roundToInt()} م"
            val mins = (durSeconds / 60.0).roundToInt().coerceAtLeast(1)
            val featureCollection = """{"type":"FeatureCollection","features":[{"type":"Feature","properties":{},"geometry":$geometry}]}"""
            return@withContext RouteInfo(distText, "$mins دقيقة", featureCollection, end, targetName, stepsList)
        } catch (_: Exception) {
            continue
        }
    }
    null
}

private suspend fun searchPhotonPlaces(query: String, near: LatLng): List<SearchPlace> = withContext(Dispatchers.IO) {
    try {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val urlStr = "https://photon.komoot.io/api/?q=$encoded&lat=${near.latitude}&lon=${near.longitude}&limit=6"
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("User-Agent", "MojassamLauncher/2.2 (Android Car Launcher)")
            connectTimeout = 8000
            readTimeout = 8000
        }
        if (conn.responseCode != 200) return@withContext emptyList()
        val features = JSONObject(conn.inputStream.bufferedReader().readText()).optJSONArray("features") ?: return@withContext emptyList()
        val out = mutableListOf<SearchPlace>()
        for (i in 0 until features.length()) {
            val f = features.getJSONObject(i)
            val props = f.getJSONObject("properties")
            val coords = f.getJSONObject("geometry").getJSONArray("coordinates")
            val name = props.optString("name", props.optString("street", "مكان"))
            val subtitle = listOf(props.optString("city", props.optString("state", "")), props.optString("country", "")).filter { it.isNotBlank() }.joinToString(" • ")
            out.add(SearchPlace(name, subtitle, LatLng(coords.getDouble(1), coords.getDouble(0))))
        }
        out
    } catch (_: Exception) {
        emptyList()
    }
}


private fun loadOfflinePlaces(prefs: android.content.SharedPreferences): List<SearchPlace> {
    return try {
        val raw = prefs.getString("offline_places_json", "[]") ?: "[]"
        val arr = JSONArray(raw)
        val out = mutableListOf<SearchPlace>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(
                SearchPlace(
                    name = o.optString("name", "مكان"),
                    subtitle = o.optString("subtitle", ""),
                    latLng = LatLng(o.getDouble("lat"), o.getDouble("lng")),
                    category = o.optString("category", "")
                )
            )
        }
        out
    } catch (_: Exception) {
        emptyList()
    }
}

private fun saveOfflinePlaces(prefs: android.content.SharedPreferences, places: List<SearchPlace>) {
    try {
        val arr = JSONArray()
        places.take(120).forEach { p ->
            arr.put(
                JSONObject()
                    .put("name", p.name)
                    .put("subtitle", p.subtitle)
                    .put("lat", p.latLng.latitude)
                    .put("lng", p.latLng.longitude)
                    .put("category", p.category)
            )
        }
        prefs.edit().putString("offline_places_json", arr.toString()).apply()
    } catch (_: Exception) {}
}

private fun filterOfflinePlaces(places: List<SearchPlace>, query: String, category: String = ""): List<SearchPlace> {
    val q = query.trim().lowercase(Locale.getDefault())
    return places.filter { p ->
        val catMatch = category.isNotBlank() && p.category.equals(category, ignoreCase = true)
        val textMatch = q.isNotBlank() && (
            p.name.lowercase(Locale.getDefault()).contains(q) ||
                p.subtitle.lowercase(Locale.getDefault()).contains(q)
            )
        catMatch || textMatch
    }.ifEmpty { places.take(15) }
}

private fun arabicDirection(bearingDeg: Double): String {
    val b = ((bearingDeg % 360.0) + 360.0) % 360.0
    return when {
        b < 22.5 || b >= 337.5 -> "الشمال"
        b < 67.5 -> "الشمال الشرقي"
        b < 112.5 -> "الشرق"
        b < 157.5 -> "الجنوب الشرقي"
        b < 202.5 -> "الجنوب"
        b < 247.5 -> "الجنوب الغربي"
        b < 292.5 -> "الغرب"
        else -> "الشمال الغربي"
    }
}

private fun computeBearingDeg(start: LatLng, end: LatLng): Double {
    val lat1 = Math.toRadians(start.latitude)
    val lat2 = Math.toRadians(end.latitude)
    val dLon = Math.toRadians(end.longitude - start.longitude)
    val y = sin(dLon) * cos(lat2)
    val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
    return Math.toDegrees(atan2(y, x))
}

private fun buildOfflineDirectRoute(start: LatLng, end: LatLng, targetName: String): RouteInfo {
    val distMeters = haversineMeters(start, end)
    val dir = arabicDirection(computeBearingDeg(start, end))
    val distText = if (distMeters >= 1000) String.format(Locale.US, "%.1f كم", distMeters / 1000.0) else "${distMeters.roundToInt()} م"
    val mins = (distMeters / (35_000.0 / 60.0)).roundToInt().coerceAtLeast(1)
    val geoJson = "{\"type\":\"FeatureCollection\",\"features\":[{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"LineString\",\"coordinates\":[[${start.longitude},${start.latitude}],[${end.longitude},${end.latitude}]]}}]}"
    val steps = listOf(
        RouteStep(
            instruction = "توجّه نحو $dir (أوفلاين - خط مباشر)",
            distanceMeters = distMeters,
            location = start,
            streetName = targetName
        ),
        RouteStep(
            instruction = "وصلت إلى $targetName",
            distanceMeters = 0.0,
            location = end,
            streetName = targetName
        )
    )
    return RouteInfo(distText, "$mins د تقر.", geoJson, end, targetName, steps)
}


private fun isNetworkAvailable(context: Context): Boolean {
    return try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (_: SecurityException) {
        true
    } catch (_: Exception) {
        true
    }
}

private fun prepareBundledMbtiles(context: Context): String? {
    return try {
        val assetName = "cairo_giza.mbtiles"
        val outFile = File(context.filesDir, assetName)
        if (outFile.exists() && outFile.length() > 1024) {
            return outFile.absolutePath
        }
        context.assets.open(assetName).use { input ->
            outFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        if (outFile.exists() && outFile.length() > 1024) outFile.absolutePath else null
    } catch (_: Exception) {
        null
    }
}

private fun hasBundledFontGlyphs(context: Context): Boolean {
    return try {
        val list = context.assets.list("fonts/Noto Sans Regular") ?: emptyArray()
        list.isNotEmpty()
    } catch (_: Exception) {
        false
    }
}

private fun buildOfflineVectorStyleJson(mbtilesPath: String, isNight: Boolean, withLabels: Boolean): String {
    val bg = if (isNight) "#0b1220" else "#f1f5f9"
    val landColor = if (isNight) "#0f241f" else "#d9f0dc"
    val siteColor = if (isNight) "#1e293b" else "#e2e8f0"
    val water = if (isNight) "#1e3a5f" else "#93c5fd"
    val building = if (isNight) "#1e293b" else "#cbd5e1"
    val roadCasing = if (isNight) "#020617" else "#cbd5e1"
    val roadMinor = if (isNight) "#334155" else "#ffffff"
    val roadMid = if (isNight) "#475569" else "#fef08a"
    val roadMajor = if (isNight) "#64748b" else "#fbbf24"
    val labelText = if (isNight) "#f1f5f9" else "#0f172a"
    val labelHalo = if (isNight) "#0f172a" else "#ffffff"

    val glyphsLine = if (withLabels) {
        """ "glyphs": "asset://fonts/{fontstack}/{range}.pbf", """.trim()
    } else {
        ""
    }

    val labelLayers = if (withLabels) {
        """
        ,{ "id": "water_labels", "type": "symbol", "source": "offline_cairo", "source-layer": "water_polygons_labels", "minzoom": 10,
           "layout": { "text-field": ["coalesce", ["get", "name"], ["get", "name_en"], ""], "text-font": ["Noto Sans Regular"], "text-size": 12 },
           "paint": { "text-color": "$water", "text-halo-color": "$labelHalo", "text-halo-width": 1.2 } },
        { "id": "street_labels", "type": "symbol", "source": "offline_cairo", "source-layer": "street_labels", "minzoom": 13,
          "layout": { "symbol-placement": "line", "text-field": ["coalesce", ["get", "name"], ["get", "name_en"], ""], "text-font": ["Noto Sans Regular"], "text-size": 11 },
          "paint": { "text-color": "$labelText", "text-halo-color": "$labelHalo", "text-halo-width": 1.4 } },
        { "id": "place_labels", "type": "symbol", "source": "offline_cairo", "source-layer": "place_labels", "minzoom": 9,
          "layout": { "text-field": ["coalesce", ["get", "name"], ["get", "name_en"], ""], "text-font": ["Noto Sans Regular"], "text-size": ["match", ["get", "kind"], "city", 15, "town", 13, 12] },
          "paint": { "text-color": "$labelText", "text-halo-color": "$labelHalo", "text-halo-width": 1.6 } }
        """.trimIndent()
    } else {
        ""
    }

    return """
    {
      "version": 8,
      "name": "Mojassam Offline Greater Cairo/Giza Shortbread",
      $glyphsLine
      "sources": {
        "offline_cairo": {
          "type": "vector",
          "url": "mbtiles://$mbtilesPath"
        }
      },
      "layers": [
        { "id": "bg", "type": "background", "paint": { "background-color": "$bg" } },
        { "id": "land_green", "type": "fill", "source": "offline_cairo", "source-layer": "land", "filter": ["in", "kind", "forest", "park", "grass", "recreation_ground", "village_green", "meadow"], "paint": { "fill-color": "$landColor" } },
        { "id": "sites", "type": "fill", "source": "offline_cairo", "source-layer": "sites", "paint": { "fill-color": "$siteColor", "fill-opacity": 0.7 } },
        { "id": "water_polygons", "type": "fill", "source": "offline_cairo", "source-layer": "water_polygons", "paint": { "fill-color": "$water" } },
        { "id": "water_lines", "type": "line", "source": "offline_cairo", "source-layer": "water_lines", "paint": { "line-color": "$water", "line-width": 2.2 } },
        { "id": "buildings_3d", "type": "fill-extrusion", "source": "offline_cairo", "source-layer": "buildings", "minzoom": 13, "paint": { "fill-extrusion-color": "$building", "fill-extrusion-height": 12, "fill-extrusion-opacity": 0.85 } },
        { "id": "streets_casing", "type": "line", "source": "offline_cairo", "source-layer": "streets", "filter": ["in", "kind", "tertiary", "secondary", "primary", "trunk", "motorway"], "paint": { "line-color": "$roadCasing", "line-width": 5.2 } },
        { "id": "streets_minor", "type": "line", "source": "offline_cairo", "source-layer": "streets", "filter": ["in", "kind", "service", "residential", "living_street", "unclassified", "road"], "paint": { "line-color": "$roadMinor", "line-width": 1.8 } },
        { "id": "streets_mid", "type": "line", "source": "offline_cairo", "source-layer": "streets", "filter": ["in", "kind", "tertiary", "secondary"], "paint": { "line-color": "$roadMid", "line-width": 3.0 } },
        { "id": "streets_major", "type": "line", "source": "offline_cairo", "source-layer": "streets", "filter": ["in", "kind", "primary", "trunk", "motorway"], "paint": { "line-color": "$roadMajor", "line-width": 4.2 } }
        $labelLayers
      ]
    }
    """.trimIndent()
}

private fun openOfflineNavApp(context: Context, start: LatLng, dest: LatLng, label: String) {
    val encodedLabel = URLEncoder.encode(label, "UTF-8")
    // 1. Try Organic Maps direct route intent
    val omUri = Uri.parse(
        "om://route?sll=${start.latitude},${start.longitude}&saddr=موقعي" +
            "&dll=${dest.latitude},${dest.longitude}&daddr=$encodedLabel&type=vehicle"
    )
    try {
        val intent = Intent(Intent.ACTION_VIEW, omUri).apply {
            setPackage("app.organicmaps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return
    } catch (_: Exception) {}

    // 2. Try OsmAnd+ / OsmAnd geo intent
    val geoUri = Uri.parse("geo:${dest.latitude},${dest.longitude}?q=${dest.latitude},${dest.longitude}($encodedLabel)")
    for (pkg in listOf("net.osmand.plus", "net.osmand")) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, geoUri).apply {
                setPackage(pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return
        } catch (_: Exception) {}
    }

    // 3. Fallback to any map app on the car screen
    try {
        val intent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "ثبّت تطبيق Organic Maps أو OsmAnd للملاحة أوفلاين", Toast.LENGTH_LONG).show()
    }
}

private fun openOfflineNavSearch(context: Context, query: String) {
    val encoded = URLEncoder.encode(query.trim(), "UTF-8")
    val geoUri = Uri.parse("geo:0,0?q=$encoded")
    for (pkg in listOf("app.organicmaps", "net.osmand.plus", "net.osmand")) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, geoUri).apply {
                setPackage(pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return
        } catch (_: Exception) {}
    }
    try {
        val intent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "ثبّت تطبيق Organic Maps أو OsmAnd للملاحة أوفلاين", Toast.LENGTH_LONG).show()
    }
}


private fun defaultCairoGizaPlaces(): List<SearchPlace> = listOf(
    SearchPlace("أهرامات الجيزة", "الجيزة • معلم سياحي", LatLng(29.9792, 31.1342), "saved"),
    SearchPlace("المتحف المصري الكبير", "الهرم • الجيزة", LatLng(29.9949, 31.1194), "saved"),
    SearchPlace("ميدان التحرير", "وسط البلد • القاهرة", LatLng(30.0444, 31.2357), "saved"),
    SearchPlace("برج القاهرة", "الزمالك • القاهرة", LatLng(30.0459, 31.2243), "saved"),
    SearchPlace("مطار القاهرة الدولي", "مصر الجديدة • القاهرة", LatLng(30.1219, 31.4056), "saved"),
    SearchPlace("مول مصر", "6 أكتوبر • الجيزة", LatLng(29.9718, 31.0168), "saved"),
    SearchPlace("مول العرب", "6 أكتوبر • الجيزة", LatLng(30.0067, 30.9737), "saved"),
    SearchPlace("سيتي ستارز", "مدينة نصر • القاهرة", LatLng(30.0729, 31.3459), "saved"),
    SearchPlace("كايرو فيستيفال سيتي", "التجمع الخامس • القاهرة", LatLng(30.0299, 31.4084), "saved"),
    SearchPlace("مسجد الحسين", "الحسين • القاهرة", LatLng(30.0478, 31.2624), "saved"),
    SearchPlace("قلعة صلاح الدين", "القاهرة التاريخية", LatLng(30.0298, 31.2611), "saved"),
    SearchPlace("الزمالك", "القاهرة", LatLng(30.0609, 31.2197), "saved"),
    SearchPlace("الدقي", "الجيزة", LatLng(30.0385, 31.2121), "saved"),
    SearchPlace("المهندسين", "الجيزة", LatLng(30.0561, 31.2001), "saved"),
    SearchPlace("الهرم", "الجيزة", LatLng(29.9950, 31.1600), "saved"),
    SearchPlace("فيصل", "الجيزة", LatLng(30.0055, 31.1750), "saved"),
    SearchPlace("حدائق الأهرام", "الجيزة", LatLng(29.9698, 31.0956), "saved"),
    SearchPlace("الشيخ زايد", "الجيزة", LatLng(30.0445, 30.9850), "saved"),
    SearchPlace("المعادي", "القاهرة", LatLng(29.9602, 31.2569), "saved"),
    SearchPlace("مدينة نصر", "القاهرة", LatLng(30.0511, 31.3656), "saved"),
    SearchPlace("مستشفى قصر العيني", "القاهرة", LatLng(30.0315, 31.2294), "HOSPITALS"),
    SearchPlace("مستشفى دار الفؤاد", "6 أكتوبر • الجيزة", LatLng(29.9967, 30.9665), "HOSPITALS")
)

private fun loadBundledPlacesFromAssets(context: Context): List<SearchPlace> {
    val out = mutableListOf<SearchPlace>()
    try {
        context.assets.open("cairo_giza_places.csv").bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.forEachIndexed { idx, rawLine ->
                val line = rawLine.trim()
                if (line.isBlank()) return@forEachIndexed
                if (idx == 0 && (line.lowercase(Locale.ROOT).contains("lat") || line.lowercase(Locale.ROOT).contains("name"))) return@forEachIndexed
                val sep = if (line.contains('\t')) '\t' else ','
                val parts = line.split(sep).map { it.trim().trim('"') }
                if (parts.size >= 3) {
                    val latFirst = parts[0].toDoubleOrNull()
                    val lngSecond = parts[1].toDoubleOrNull()
                    if (latFirst != null && lngSecond != null && parts[2].isNotBlank()) {
                        out.add(SearchPlace(parts[2], parts.getOrNull(3).orEmpty(), LatLng(latFirst, lngSecond), parts.getOrNull(3).orEmpty()))
                    } else {
                        val lat = parts[1].toDoubleOrNull()
                        val lng = parts[2].toDoubleOrNull()
                        if (lat != null && lng != null && parts[0].isNotBlank()) {
                            out.add(SearchPlace(parts[0], parts.getOrNull(3).orEmpty(), LatLng(lat, lng), parts.getOrNull(3).orEmpty()))
                        }
                    }
                }
            }
        }
    } catch (_: Exception) {
        // Optional asset file not bundled yet
    }
    return out
}


private class OfflineRoadGraph(
    val nodeCount: Int,
    val lats: DoubleArray,
    val lngs: DoubleArray,
    val adjTo: Array<IntArray>,
    val adjDist: Array<IntArray>,
    val adjWeight: Array<IntArray>
)

private fun loadOfflineRoadGraph(context: Context): OfflineRoadGraph? {
    return try {
        val raw = context.assets.open("cairo_roads_graph.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val json = JSONObject(raw)
        val nArr = json.getJSONArray("n")
        val eArr = json.getJSONArray("e")
        val count = nArr.length() / 2
        if (count < 2 || eArr.length() < 4) return null

        val lats = DoubleArray(count)
        val lngs = DoubleArray(count)
        for (i in 0 until count) {
            lats[i] = nArr.getDouble(i * 2)
            lngs[i] = nArr.getDouble(i * 2 + 1)
        }

        val edgeCount = eArr.length() / 4
        val deg = IntArray(count)
        for (i in 0 until edgeCount) {
            val u = eArr.getInt(i * 4)
            val v = eArr.getInt(i * 4 + 1)
            if (u in 0 until count && v in 0 until count) {
                deg[u]++
                deg[v]++
            }
        }

        val adjTo = Array(count) { IntArray(deg[it]) }
        val adjDist = Array(count) { IntArray(deg[it]) }
        val adjWeight = Array(count) { IntArray(deg[it]) }
        val pos = IntArray(count)

        for (i in 0 until edgeCount) {
            val u = eArr.getInt(i * 4)
            val v = eArr.getInt(i * 4 + 1)
            val d = eArr.getInt(i * 4 + 2).coerceAtLeast(1)
            val w = eArr.getInt(i * 4 + 3).coerceAtLeast(1)
            if (u in 0 until count && v in 0 until count) {
                val pu = pos[u]++
                adjTo[u][pu] = v
                adjDist[u][pu] = d
                adjWeight[u][pu] = w
                val pv = pos[v]++
                adjTo[v][pv] = u
                adjDist[v][pv] = d
                adjWeight[v][pv] = w
            }
        }
        OfflineRoadGraph(count, lats, lngs, adjTo, adjDist, adjWeight)
    } catch (_: Exception) {
        null
    }
}

private fun findNearestGraphNode(graph: OfflineRoadGraph, target: LatLng): Int {
    var bestIdx = -1
    var bestD = Double.MAX_VALUE
    val tLat = target.latitude
    val tLng = target.longitude
    for (i in 0 until graph.nodeCount) {
        if (graph.adjTo[i].isEmpty()) continue
        val dLat = graph.lats[i] - tLat
        val dLng = graph.lngs[i] - tLng
        val d2 = dLat * dLat + dLng * dLng
        if (d2 < bestD) {
            bestD = d2
            bestIdx = i
        }
    }
    return bestIdx
}

private fun computeOfflineRoadRoute(
    graph: OfflineRoadGraph,
    start: LatLng,
    end: LatLng,
    targetName: String
): RouteInfo? {
    val startNode = findNearestGraphNode(graph, start)
    val endNode = findNearestGraphNode(graph, end)
    if (startNode < 0 || endNode < 0 || startNode == endNode) return null

    val n = graph.nodeCount
    val lats = graph.lats
    val lngs = graph.lngs
    val gScore = DoubleArray(n) { Double.POSITIVE_INFINITY }
    val cameFrom = IntArray(n) { -1 }
    val closed = BooleanArray(n)
    gScore[startNode] = 0.0

    val endLat = lats[endNode]
    val endLng = lngs[endNode]
    val cosLat = cos(Math.toRadians(endLat))
    // Fast equirectangular distance * 0.64 (strictly admissible <= min edge weight 0.65)
    fun heuristic(idx: Int): Double {
        val dLat = (lats[idx] - endLat) * 111_320.0
        val dLng = (lngs[idx] - endLng) * 111_320.0 * cosLat
        return sqrt(dLat * dLat + dLng * dLng) * 0.64
    }

    // Primitive binary min-heap (ZERO Pair/Double boxing -> zero GC lag!)
    var cap = 16_384
    var heapNode = IntArray(cap)
    var heapF = DoubleArray(cap)
    var heapSize = 0

    fun push(node: Int, fVal: Double) {
        if (heapSize >= cap) {
            cap *= 2
            heapNode = heapNode.copyOf(cap)
            heapF = heapF.copyOf(cap)
        }
        var i = heapSize++
        heapNode[i] = node
        heapF[i] = fVal
        while (i > 0) {
            val parent = (i - 1) ushr 1
            if (heapF[i] >= heapF[parent]) break
            val tn = heapNode[i]; heapNode[i] = heapNode[parent]; heapNode[parent] = tn
            val tf = heapF[i]; heapF[i] = heapF[parent]; heapF[parent] = tf
            i = parent
        }
    }

    fun popNode(): Int {
        val top = heapNode[0]
        heapSize--
        if (heapSize > 0) {
            heapNode[0] = heapNode[heapSize]
            heapF[0] = heapF[heapSize]
            var i = 0
            while (true) {
                val l = (i shl 1) + 1
                val r = l + 1
                var smallest = i
                if (l < heapSize && heapF[l] < heapF[smallest]) smallest = l
                if (r < heapSize && heapF[r] < heapF[smallest]) smallest = r
                if (smallest == i) break
                val tn = heapNode[i]; heapNode[i] = heapNode[smallest]; heapNode[smallest] = tn
                val tf = heapF[i]; heapF[i] = heapF[smallest]; heapF[smallest] = tf
                i = smallest
            }
        }
        return top
    }

    push(startNode, heuristic(startNode))

    var expanded = 0
    var reached = false
    val maxExpand = min(n, 300_000)
    while (heapSize > 0 && expanded < maxExpand) {
        val current = popNode()
        if (current == endNode) {
            reached = true
            break
        }
        if (closed[current]) continue
        closed[current] = true
        expanded++

        val neighbors = graph.adjTo[current]
        val weights = graph.adjWeight[current]
        val curG = gScore[current]
        for (i in neighbors.indices) {
            val nb = neighbors[i]
            if (closed[nb]) continue
            val tentative = curG + weights[i]
            if (tentative < gScore[nb]) {
                cameFrom[nb] = current
                gScore[nb] = tentative
                push(nb, tentative + heuristic(nb))
            }
        }
    }

    if (!reached) return null

    val pathIndices = mutableListOf<Int>()
    var cur = endNode
    while (cur != -1) {
        pathIndices.add(cur)
        if (cur == startNode) break
        cur = cameFrom[cur]
    }
    if (pathIndices.size < 2) return null
    pathIndices.reverse()

    val coordsList = mutableListOf<LatLng>()
    coordsList.add(start)
    for (idx in pathIndices) {
        coordsList.add(LatLng(lats[idx], lngs[idx]))
    }
    coordsList.add(end)

    var totalMeters = 0.0
    for (i in 0 until coordsList.lastIndex) {
        totalMeters += haversineMeters(coordsList[i], coordsList[i + 1])
    }

    val steps = mutableListOf<RouteStep>()
    val firstDir = arabicDirection(computeBearingDeg(coordsList[0], coordsList[1]))
    steps.add(RouteStep("ابدأ التحرك نحو $firstDir (أوفلاين)", totalMeters, coordsList[0], targetName))
    var accumDist = 0.0
    var prevBearing = computeBearingDeg(coordsList[0], coordsList[1])
    for (i in 1 until coordsList.lastIndex) {
        val segDist = haversineMeters(coordsList[i], coordsList[i + 1])
        accumDist += segDist
        val brg = computeBearingDeg(coordsList[i], coordsList[i + 1])
        val turn = ((brg - prevBearing + 540.0) % 360.0) - 180.0
        if (abs(turn) > 42.0 && accumDist > 60.0) {
            val inst = when {
                turn > 135.0 || turn < -135.0 -> "ارجع يو تيرن"
                turn > 42.0 -> "انعطف يميناً"
                else -> "انعطف يساراً"
            }
            steps.add(RouteStep(inst, accumDist, coordsList[i], ""))
            accumDist = 0.0
            prevBearing = brg
        } else if (segDist > 20.0) {
            prevBearing = brg
        }
    }
    steps.add(RouteStep("وصلت إلى $targetName", 0.0, end, targetName))

    val coordsJson = coordsList.joinToString(",") { "[${it.longitude},${it.latitude}]" }
    val geoJson = "{\"type\":\"FeatureCollection\",\"features\":[{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"LineString\",\"coordinates\":[$coordsJson]}}]}"
    val distText = if (totalMeters >= 1000) String.format(Locale.US, "%.1f كم", totalMeters / 1000.0) else "${totalMeters.roundToInt()} م"
    val mins = (totalMeters / (32_000.0 / 60.0)).roundToInt().coerceAtLeast(1)
    return RouteInfo(distText, "$mins د أوفلاين", geoJson, end, targetName, steps)
}


private var lastBRouterError: String = ""

private fun ensureBRouterData(context: Context): Pair<File, File>? {
    return try {
        val baseDir = File(context.filesDir, "brouter")
        val segmentsDir = File(baseDir, "segments4")
        val profilesDir = File(baseDir, "profiles2")
        segmentsDir.mkdirs()
        profilesDir.mkdirs()

        // CRITICAL: Copy lookups.dat alongside car-fast.brf so BRouter parses OSM tags properly
        val lookupsFile = File(profilesDir, "lookups.dat")
        if (!lookupsFile.exists() || lookupsFile.length() < 100L) {
            try {
                context.assets.open("brouter/profiles2/lookups.dat").use { input ->
                    lookupsFile.outputStream().use { output -> input.copyTo(output) }
                }
            } catch (e: Exception) {
                Log.w("BRouter", "lookups.dat missing in assets: ${e.message}")
            }
        }

        // Copy car-fast.brf profile once
        val profileFile = File(profilesDir, "car-fast.brf")
        if (!profileFile.exists() || profileFile.length() < 100L) {
            context.assets.open("brouter/profiles2/car-fast.brf").use { input ->
                profileFile.outputStream().use { output -> input.copyTo(output) }
            }
        }

        // Copy all bundled .rd5 routing segments once
        val assetSegments = context.assets.list("brouter/segments4") ?: emptyArray()
        var copiedAny = false
        for (name in assetSegments) {
            if (!name.endsWith(".rd5")) continue
            val outFile = File(segmentsDir, name)
            if (!outFile.exists() || outFile.length() < 1024L) {
                context.assets.open("brouter/segments4/$name").use { input ->
                    outFile.outputStream().use { output -> input.copyTo(output) }
                }
            }
            if (outFile.exists() && outFile.length() > 1024L) copiedAny = true
        }
        val existingRd5 = segmentsDir.listFiles()?.any { it.name.endsWith(".rd5") && it.length() > 1024L } == true
        if (!existingRd5 && !copiedAny) {
            lastBRouterError = "ملفات .rd5 غير موجودة"
            return null
        }
        if (!profileFile.exists()) {
            lastBRouterError = "بروفايل السيارة مفقود"
            return null
        }
        Pair(segmentsDir, profileFile)
    } catch (e: Throwable) {
        lastBRouterError = e.message?.take(40) ?: "خطأ نسخ بيانات BRouter"
        Log.e("BRouter", "ensureBRouterData failed", e)
        null
    }
}

private fun computeBRouterOfflineRoute(
    context: Context,
    start: LatLng,
    end: LatLng,
    targetName: String
): RouteInfo? {
    lastBRouterError = ""
    return try {
        val (segmentsDir, profileFile) = ensureBRouterData(context) ?: return null

        val from = OsmNodeNamed().apply {
            name = "from"
            ilon = ((start.longitude + 180.0) * 1_000_000.0 + 0.5).toInt()
            ilat = ((start.latitude + 90.0) * 1_000_000.0 + 0.5).toInt()
        }
        val to = OsmNodeNamed().apply {
            name = "to"
            ilon = ((end.longitude + 180.0) * 1_000_000.0 + 0.5).toInt()
            ilat = ((end.latitude + 90.0) * 1_000_000.0 + 0.5).toInt()
        }

        val rc = RoutingContext()
        rc.localFunction = profileFile.absolutePath
        rc.carMode = true

        val re = RoutingEngine(null, null, segmentsDir, listOf(from, to), rc, 0)
        re.quite = true
        re.doRun(30_000L)

        if (!re.errorMessage.isNullOrBlank()) {
            lastBRouterError = re.errorMessage.take(45)
            Log.e("BRouter", "Routing error: ${re.errorMessage}")
        }
        val track = re.foundTrack ?: run {
            if (lastBRouterError.isBlank()) lastBRouterError = "لم يعثر على مسار"
            return null
        }
        val nodes = track.nodes ?: return null
        if (nodes.size < 2) return null

        val coordsList = ArrayList<LatLng>(nodes.size + 2)
        for (node in nodes) {
            val lon = node.iLon / 1_000_000.0 - 180.0
            val lat = node.iLat / 1_000_000.0 - 90.0
            coordsList.add(LatLng(lat, lon))
        }

        var totalMeters = 0.0
        for (i in 0 until coordsList.lastIndex) {
            totalMeters += haversineMeters(coordsList[i], coordsList[i + 1])
        }

        val steps = mutableListOf<RouteStep>()
        val firstDir = arabicDirection(computeBearingDeg(coordsList[0], coordsList[1]))
        steps.add(RouteStep("ابدأ التحرك نحو $firstDir (BRouter)", totalMeters, coordsList[0], targetName))
        var accumDist = 0.0
        var prevBearing = computeBearingDeg(coordsList[0], coordsList[1])
        for (i in 1 until coordsList.lastIndex) {
            val segDist = haversineMeters(coordsList[i], coordsList[i + 1])
            accumDist += segDist
            val brg = computeBearingDeg(coordsList[i], coordsList[i + 1])
            val turn = ((brg - prevBearing + 540.0) % 360.0) - 180.0
            if (abs(turn) > 40.0 && accumDist > 55.0) {
                val inst = when {
                    turn > 135.0 || turn < -135.0 -> "ارجع يو تيرن"
                    turn > 40.0 -> "انعطف يميناً"
                    else -> "انعطف يساراً"
                }
                steps.add(RouteStep(inst, accumDist, coordsList[i], ""))
                accumDist = 0.0
                prevBearing = brg
            } else if (segDist > 18.0) {
                prevBearing = brg
            }
        }
        steps.add(RouteStep("وصلت إلى $targetName", 0.0, end, targetName))

        val coordsJson = coordsList.joinToString(",") { "[${it.longitude},${it.latitude}]" }
        val geoJson = "{\"type\":\"FeatureCollection\",\"features\":[{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"LineString\",\"coordinates\":[$coordsJson]}}]}"
        val distText = if (totalMeters >= 1000) String.format(Locale.US, "%.1f كم", totalMeters / 1000.0) else "${totalMeters.roundToInt()} م"
        val estSeconds = track.nodes.lastOrNull()?.time?.toDouble() ?: (totalMeters / (36_000.0 / 3600.0))
        val mins = (estSeconds / 60.0).roundToInt().coerceAtLeast(1)
        RouteInfo(distText, "$mins د BRouter", geoJson, end, targetName, steps)
    } catch (e: Throwable) {
        lastBRouterError = e.message?.take(40) ?: "خطأ في محرك BRouter"
        Log.e("BRouter", "computeBRouterOfflineRoute failed", e)
        null
    }
}


// =========================================================
// v3.1 ADDITIONS: Smooth Bearing Helper, Radio, Bluetooth Theme Dialog, Nissan Sunny N17 Dashboard
// =========================================================

private fun shortestAngleDelta(fromDeg: Float, toDeg: Float): Float {
    var diff = (toDeg - fromDeg) % 360f
    if (diff > 180f) diff -= 360f
    if (diff < -180f) diff += 360f
    return diff
}

data class RadioStation(
    val name: String,
    val freq: String,
    val url: String
)

private val egyptRadioStations = listOf(
    RadioStation("نجوم FM", "100.6", "https://audio.nrpstream.com/listen/nogoumfm/radio.mp3"),
    RadioStation("نايل FM", "104.2", "https://audio.nrpstream.com/listen/nile_fm/radio.mp3"),
    RadioStation("ميجا FM", "92.7", "https://nebula.shoutca.st/radio/8140/radio.mp3"),
    RadioStation("راديو مصر", "88.7", "https://live.radiomasr.net/RADIOMASR"),
    RadioStation("القرآن الكريم", "98.2", "https://n02.radiojar.com/8s5u5tpdtwzuv"),
    RadioStation("نغم FM", "105.3", "https://ahmsamir.radioca.st/stream"),
    RadioStation("أون سبورت FM", "93.7", "https://n0b.radiojar.com/1h35y6b3z8hvv"),
    RadioStation("راديو هيتس", "88.2", "https://radiohits882.radioca.st/stream")
)

private fun launchCarFmRadio(context: Context) {
    val fmPackages = listOf(
        "com.android.fmradio",
        "com.caf.fmradio",
        "com.mediatek.fmradio",
        "com.sec.android.app.fm",
        "com.xyauto.radio",
        "com.ts.MainUI",
        "com.syu.radio",
        "com.fyt.radio",
        "com.microntek.radio"
    )
    for (pkg in fmPackages) {
        val intent = context.packageManager.getLaunchIntentForPackage(pkg)
        if (intent != null) {
            try {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: Exception) {}
        }
    }
    Toast.makeText(context, "استخدم محطات الراديو المباشر بالأسفل أو شغّل تطبيق FM بالشاشة", Toast.LENGTH_SHORT).show()
}

@Composable
private fun RadioPlayerDialog(
    accent: Color,
    isPlaying: Boolean,
    isLoading: Boolean,
    currentIndex: Int,
    onSelectStation: (Int) -> Unit,
    onStop: () -> Unit,
    onOpenFmApp: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1B132B),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Radio, contentDescription = null, tint = accent)
                Text("راديو مصر المباشر", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val cur = egyptRadioStations.getOrElse(currentIndex) { egyptRadioStations.first() }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF281C40),
                    modifier = Modifier.fillMaxWidth().border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(cur.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                when {
                                    isLoading -> "جاري الاتصال بالبث..."
                                    isPlaying -> "شغّال الآن • ${cur.freq} FM"
                                    else -> "متوقف • ${cur.freq} FM"
                                },
                                color = accent,
                                fontSize = 11.sp
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { if (isPlaying || isLoading) onStop() else onSelectStation(currentIndex) },
                                colors = ButtonDefaults.buttonColors(containerColor = accent),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    if (isPlaying || isLoading) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                Column(
                    modifier = Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    egyptRadioStations.forEachIndexed { idx, st ->
                        val active = idx == currentIndex && (isPlaying || isLoading)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) accent.copy(alpha = 0.28f) else Color(0xFF241A38))
                                .clickable { onSelectStation(idx) }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(st.name, color = Color.White, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, fontSize = 13.sp)
                            Text("${st.freq} FM", color = if (active) Color.White else Color(0xFFC4B5FD), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                OutlinedButton(
                    onClick = onOpenFmApp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.SettingsInputAntenna, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("فتح راديو FM الأصلي بالشاشة (أوفلاين)", color = Color.White, fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق", color = accent, fontWeight = FontWeight.Bold) }
        }
    )
}

@Composable
private fun BluetoothThemeDialog(
    accent: Color,
    btConnected: Boolean,
    btDeviceName: String,
    mediaTitle: String,
    mediaArtist: String,
    mediaIsPlaying: Boolean,
    currentVolume: Float,
    onVolumeChange: (Float) -> Unit,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onOpenSystemBt: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1B132B),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier.size(32.dp).background(if (btConnected) Color(0xFF10B981) else accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Bluetooth, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
                Column {
                    Text("بلوتوث السيارة", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        if (btConnected) "متصل بـ $btDeviceName" else btDeviceName,
                        color = if (btConnected) Color(0xFF34D399) else Color(0xFFC4B5FD),
                        fontSize = 11.sp
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF281C40),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(mediaTitle.ifBlank { "صوت البلوتوث" }, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                        Text(mediaArtist.ifBlank { "تحكم مباشر جوه الثيم" }, color = Color(0xFFC4B5FD), fontSize = 11.sp, maxLines = 1)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onPrev) { Icon(Icons.Default.SkipPrevious, null, tint = Color.White) }
                            Box(
                                modifier = Modifier.size(48.dp).background(accent, CircleShape).clickable { onPlayPause() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(if (mediaIsPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                            IconButton(onClick = onNext) { Icon(Icons.Default.SkipNext, null, tint = Color.White) }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.VolumeUp, contentDescription = null, tint = Color.White)
                    Slider(value = currentVolume, onValueChange = onVolumeChange, modifier = Modifier.weight(1f))
                    Text("${(currentVolume * 100).roundToInt()}%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = onOpenSystemBt, modifier = Modifier.fillMaxWidth()) {
                    Text("إعدادات الاقتران لأول مرة فقط", color = Color(0xFFC4B5FD), fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("تم", color = accent, fontWeight = FontWeight.Bold) }
        }
    )
}

@Composable
private fun ColorWheelPickerDialog(
    currentHue: Float,
    onHueChange: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    var hue by remember { mutableStateOf(currentHue) }
    val selectedColor = Color.hsv(hue, 0.68f, 0.96f)
    val presetHues = listOf(272f, 210f, 160f, 38f, 0f, 325f)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF151024),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .background(selectedColor, CircleShape)
                        .border(2.dp, Color.White, CircleShape)
                )
                Text("عجلة ألوان الأيقونات والثيم", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val sweepColors = remember {
                    (0..360 step 15).map { Color.hsv(it.toFloat(), 0.85f, 1f) }
                }
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val angle = Math.toDegrees(atan2((offset.y - cy).toDouble(), (offset.x - cx).toDouble())).toFloat()
                                val newHue = (angle + 360f) % 360f
                                hue = newHue
                                onHueChange(newHue)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val ringWidth = 34.dp.toPx()
                        drawCircle(
                            brush = Brush.sweepGradient(sweepColors),
                            radius = (size.minDimension - ringWidth) / 2f,
                            style = Stroke(width = ringWidth)
                        )
                        val rad = Math.toRadians(hue.toDouble())
                        val r = (size.minDimension - ringWidth) / 2f
                        val tx = center.x + (cos(rad) * r).toFloat()
                        val ty = center.y + (sin(rad) * r).toFloat()
                        drawCircle(color = Color.White, radius = 14.dp.toPx(), center = Offset(tx, ty))
                        drawCircle(color = selectedColor, radius = 10.dp.toPx(), center = Offset(tx, ty))
                    }
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .background(Color.hsv(hue, 0.36f, 0.20f), CircleShape)
                            .border(2.dp, selectedColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "${hue.roundToInt()}°",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                }
                Slider(
                    value = hue,
                    onValueChange = {
                        hue = it
                        onHueChange(it)
                    },
                    valueRange = 0f..360f,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    presetHues.forEach { pHue ->
                        val c = Color.hsv(pHue, 0.72f, 0.96f)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(c, CircleShape)
                                .border(
                                    width = if (abs(hue - pHue) < 8f) 3.dp else 1.dp,
                                    color = if (abs(hue - pHue) < 8f) Color.White else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable {
                                    hue = pHue
                                    onHueChange(pHue)
                                }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = selectedColor)
            ) {
                Text("حفظ اللون", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    )
}


// =========================================================
// v5.0: Natural Arabic Speech Normalizer + 4 Custom Themes (CarPlay, Color Split, HMI Night, Pro Dark)
// =========================================================

private fun normalizeArabicForSpeech(input: String): String {
    return input
        .replace(Regex("\\([^)]*\\)"), " ")
        .replace("كم/س", "كيلومتر في الساعة")
        .replace("كم", "كيلومتر")
        .replace("BRouter", "")
        .replace("BT", "بلوتوث")
        .replace("3D", "ثري دي")
        .replace(Regex("\\bم\\b"), "متر")
        .replace(Regex("\\bد\\b"), "دقيقة")
        .replace(Regex("\\s+"), " ")
        .trim()
}

data class MashiThemeProps(
    val context: Context,
    val isNight: Boolean,
    val is3DView: Boolean,
    val currentLocation: LatLng,
    val currentBearing: Float,
    val speedKmh: Int,
    val tripDistanceKm: Double,
    val tripMinutes: Long,
    val weatherText: String,
    val mediaTitle: String,
    val mediaArtist: String,
    val mediaIsPlaying: Boolean,
    val btConnected: Boolean,
    val btDeviceName: String,
    val radioPlaying: Boolean,
    val radioIndex: Int,
    val activeRoute: RouteInfo?,
    val currentStepIndex: Int,
    val selectedPin: LatLng?,
    val selectedPinName: String,
    val iconTheme: IconTheme,
    val customHue: Float,
    val carMarkerStyle: CarMarkerStyle,
    val carMarkerColor: CarMarkerColor,
    val onMapReady: (MapLibreMap) -> Unit,
    val onMapTap: (LatLng) -> Unit,
    val onExpandMap: () -> Unit,
    val onOpenThemes: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onOpenApps: () -> Unit,
    val onOpenRecent: () -> Unit,
    val onOpenBluetooth: () -> Unit,
    val onOpenRadio: () -> Unit,
    val selectedCar: CarLibraryModel = CarLibraryModel.NISSAN_SUNNY,
    val onOpenCarLibrary: () -> Unit = {},
    val onOpenColorWheel: () -> Unit,
    val onPlayPauseRadio: () -> Unit,
    val onMediaPrev: () -> Unit,
    val onMediaPlayPause: () -> Unit,
    val onMediaNext: () -> Unit,
    val isEnglish: Boolean = false,
    val onToggleLanguage: () -> Unit = {}
)

@Composable
private fun rememberNowClock(): String {
    var txt by remember { mutableStateOf(SimpleDateFormat("h:mm", Locale.US).format(Date())) }
    LaunchedEffect(Unit) {
        while (true) {
            txt = SimpleDateFormat("h:mm", Locale.US).format(Date())
            kotlinx.coroutines.delay(5000L)
        }
    }
    return txt
}

// ---------- #1 THEME: APPLE CARPLAY (Redesigned v5.3 — exact proportions & silk wave wallpaper!) ----------
@Composable
private fun CarPlayThemeScreen(p: MashiThemeProps) {
    val clock = rememberNowClock()

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF060914))) {
            // Calmly animated Apple CarPlay silk-wave wallpaper (gentle breathing + slow drift)
            val bgAnim = rememberInfiniteTransition(label = "carplayBg")
            val bgScale by bgAnim.animateFloat(
                initialValue = 1.05f,
                targetValue = 1.13f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 16000, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "bgScale"
            )
            val bgShiftX by bgAnim.animateFloat(
                initialValue = -18f,
                targetValue = 18f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 19000, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "bgShiftX"
            )
            Image(
                painter = painterResource(id = R.drawable.carplay_bg),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = bgScale
                        scaleY = bgScale
                        translationX = bgShiftX
                    }
            )
            // Subtle headlight/night darkening wash when car lights are ON
            if (p.isNight) {
                Box(modifier = Modifier.fillMaxSize().background(Color(0x28020617)))
            }

            Row(modifier = Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // LEFT VERTICAL CARPLAY SIDEBAR DOCK
                Column(
                    modifier = Modifier
                        .width(90.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xBB090E1E))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                        .padding(vertical = 14.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Clock + Weather right underneath + compact BT indicator
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(clock, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(
                                if (p.isNight) Icons.Default.NightsStay else Icons.Default.WbSunny,
                                contentDescription = null,
                                tint = if (p.isNight) Color(0xFF93C5FD) else Color(0xFFFDE047),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = p.weatherText.ifBlank { "24° صافي" },
                                color = Color(0xFFE2E8F0),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(top = 2.dp).clickable { p.onOpenBluetooth() }
                        ) {
                            Icon(
                                Icons.Default.Bluetooth,
                                null,
                                tint = if (p.btConnected) Color(0xFF34D399) else Color(0xFF93C5FD),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                if (p.btConnected) "BT" else "—",
                                color = Color(0xFFCBD5E1),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        CarPlaySideIcon(R.drawable.ios_ic_phone, p.iconTheme, p.customHue) {
                            safeLaunch(p.context, Intent(Intent.ACTION_DIAL))
                        }
                        CarPlaySideIcon(R.drawable.ios_ic_music, p.iconTheme, p.customHue, p.onOpenRadio)
                        CarPlaySideIcon(R.drawable.cp_ic_maps, p.iconTheme, p.customHue, p.onExpandMap)
                    }

                    IconButton(onClick = p.onOpenApps, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Default.GridView, null, tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                }

                // MAIN SPLIT CONTENT: BIG 2x4 REAL CARPLAY ICON GRID + MAP & MUSIC
                Row(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // CENTER-LEFT: CRISP iOS CARPLAY ICONS + SPEED-ONLY PILL
                    Column(
                        modifier = Modifier.weight(1.28f).fillMaxHeight().padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(Modifier.height(4.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            verticalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                CarPlayBigIcon("الهاتف", R.drawable.ios_ic_phone, p.iconTheme, p.customHue) {
                                    safeLaunch(p.context, Intent(Intent.ACTION_DIAL))
                                }
                                CarPlayBigIcon("الموسيقى", R.drawable.ios_ic_music, p.iconTheme, p.customHue, p.onOpenRadio)
                                CarPlayBigIcon("الخرائط", R.drawable.cp_ic_maps, p.iconTheme, p.customHue, p.onExpandMap)
                                CarPlayBigIcon("شغال الآن", R.drawable.cp_ic_nowplaying, p.iconTheme, p.customHue) {
                                    safeLaunch(p.context, p.context.packageManager.getLaunchIntentForPackage("com.google.android.youtube") ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://youtube.com")))
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                CarPlayBigIcon("بلوتوث", R.drawable.cp_ic_podcasts, p.iconTheme, p.customHue, p.onOpenBluetooth)
                                CarPlayBigIcon("راديو", R.drawable.ios_ic_radio, p.iconTheme, p.customHue, p.onOpenRadio)
                                CarPlayBigIcon("المفتوحة", R.drawable.cp_ic_messages, p.iconTheme, p.customHue, p.onOpenRecent)
                                CarPlayBigIcon("الإعدادات", R.drawable.ios_ic_settings, p.iconTheme, p.customHue, p.onOpenSettings)
                            }
                        }

                        // Clean Speed-only Frosted Pill (color dots bar removed as requested)
                        Surface(
                            shape = RoundedCornerShape(30.dp),
                            color = Color(0xBB0A1024),
                            modifier = Modifier
                                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(30.dp))
                                .clickable { p.onOpenThemes() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 28.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "${p.speedKmh}",
                                    color = Color.White,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 30.sp
                                )
                                Text(
                                    "كم/س",
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }
                        }
                    }

                    // RIGHT COLUMN: BALANCED 3D MAP + RICH GRADIENT NOW PLAYING CARD
                    Column(
                        modifier = Modifier.weight(0.95f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color(0xFF1E293B),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1.38f)
                                .shadow(10.dp, RoundedCornerShape(24.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(24.dp))
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Real3DMapView(
                                    isNight = p.isNight,
                                    is3DView = p.is3DView,
                                    carLocation = p.currentLocation,
                                    carBearing = p.currentBearing,
                                    carMarkerStyle = p.carMarkerStyle,
                                    carMarkerColor = p.carMarkerColor,
                                    selectedPin = p.selectedPin,
                                    activeRouteGeoJson = p.activeRoute?.geoJson,
                                    onMapReady = p.onMapReady,
                                    onMapTap = p.onMapTap
                                )
                                IconButton(
                                    onClick = p.onExpandMap,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp)
                                        .size(36.dp)
                                        .background(Color(0xCC0F172A), CircleShape)
                                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                ) {
                                    Icon(Icons.Default.OpenInFull, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.72f)
                                .shadow(10.dp, RoundedCornerShape(24.dp))
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xEE8B1D55), Color(0xEE4A143A), Color(0xEE23102B))
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(24.dp))
                                .clickable { p.onOpenBluetooth() }
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ios_ic_music),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .shadow(6.dp, RoundedCornerShape(14.dp))
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(p.mediaTitle, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 1)
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            if (p.btConnected) "متصل • ${p.btDeviceName}" else p.mediaArtist,
                                            color = Color(0xFFFCE7F3),
                                            fontSize = 12.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = p.onMediaPrev, modifier = Modifier.size(44.dp)) {
                                        Icon(Icons.Default.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(32.dp))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .background(Color.White.copy(alpha = 0.22f), CircleShape)
                                            .clickable { p.onMediaPlayPause() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(if (p.mediaIsPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(32.dp))
                                    }
                                    IconButton(onClick = p.onMediaNext, modifier = Modifier.size(44.dp)) {
                                        Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(32.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CarPlayBigIcon(
    label: String,
    iconRes: Int,
    theme: IconTheme,
    customHue: Float,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val customAccent = Color.hsv(customHue, 0.72f, 0.96f)
    val borderColor = when (theme) {
        IconTheme.GLASS -> Color.White.copy(alpha = 0.78f)
        IconTheme.GOLD -> Color(0xFFFEF3C7)
        IconTheme.NEON -> customAccent
        else -> Color.White.copy(alpha = 0.26f)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .shadow(10.dp, shape)
                .clip(shape)
                .border(if (theme == IconTheme.NEON) 2.dp else 1.dp, borderColor, shape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                alpha = if (theme == IconTheme.GLASS) 0.72f else 1f
            )
            if (theme == IconTheme.GLASS) {
                Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.22f)))
            } else if (theme == IconTheme.CUSTOM) {
                Box(modifier = Modifier.fillMaxSize().background(customAccent.copy(alpha = 0.48f)))
            } else if (theme == IconTheme.GOLD) {
                Box(modifier = Modifier.fillMaxSize().background(Color(0x55D97706)))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun CarPlaySideIcon(
    iconRes: Int,
    theme: IconTheme,
    customHue: Float,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(15.dp)
    val customAccent = Color.hsv(customHue, 0.72f, 0.96f)
    Box(
        modifier = Modifier
            .size(54.dp)
            .shadow(6.dp, shape)
            .clip(shape)
            .border(1.dp, Color.White.copy(alpha = 0.34f), shape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = if (theme == IconTheme.GLASS) 0.75f else 1f
        )
        if (theme == IconTheme.CUSTOM) {
            Box(modifier = Modifier.fillMaxSize().background(customAccent.copy(alpha = 0.42f)))
        }
    }
}

// Reusable headlight / taillight glow overlay driven by car night/headlight wire (p.isNight)
@Composable
private fun CarLightsOverlay(isNight: Boolean, isTopDown: Boolean, modifier: Modifier = Modifier) {
    if (!isNight) return
    Canvas(modifier = modifier) {
        if (isTopDown) {
            // Twin smooth vertical headlight beams illuminating the road ahead (downward)
            val leftBeamPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(size.width * 0.22f, size.height * 0.72f)
                lineTo(size.width * 0.34f, size.height * 0.72f)
                lineTo(size.width * 0.44f, size.height * 1.0f)
                lineTo(size.width * 0.08f, size.height * 1.0f)
                close()
            }
            val rightBeamPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(size.width * 0.66f, size.height * 0.72f)
                lineTo(size.width * 0.78f, size.height * 0.72f)
                lineTo(size.width * 0.92f, size.height * 1.0f)
                lineTo(size.width * 0.56f, size.height * 1.0f)
                close()
            }
            val beamBrush = Brush.verticalGradient(
                colors = listOf(Color(0x33FEF9C3), Color(0x1AE0F2FE), Color(0x00E0F2FE)),
                startY = size.height * 0.70f,
                endY = size.height * 1.0f
            )
            drawPath(leftBeamPath, brush = beamBrush)
            drawPath(rightBeamPath, brush = beamBrush)
        } else {
            // Twin sleek vertical crimson taillight trails softly fading downward
            val leftTrail = androidx.compose.ui.graphics.Path().apply {
                moveTo(size.width * 0.19f, size.height * 0.52f)
                lineTo(size.width * 0.30f, size.height * 0.52f)
                lineTo(size.width * 0.36f, size.height * 0.96f)
                lineTo(size.width * 0.12f, size.height * 0.96f)
                close()
            }
            val rightTrail = androidx.compose.ui.graphics.Path().apply {
                moveTo(size.width * 0.70f, size.height * 0.52f)
                lineTo(size.width * 0.81f, size.height * 0.52f)
                lineTo(size.width * 0.88f, size.height * 0.96f)
                lineTo(size.width * 0.64f, size.height * 0.96f)
                close()
            }
            val tailBrush = Brush.verticalGradient(
                colors = listOf(Color(0x33FF2D20), Color(0x16EF4444), Color.Transparent),
                startY = size.height * 0.50f,
                endY = size.height * 0.96f
            )
            drawPath(leftTrail, brush = tailBrush)
            drawPath(rightTrail, brush = tailBrush)
        }
    }
}

// ---------- #2 THEME: COLOR SPLIT (Polished v5.3 — locked LTR + big car render!) ----------
@Composable
private fun ColorSplitThemeScreen(p: MashiThemeProps) {
    val clock = rememberNowClock()
    val dateStr = remember { SimpleDateFormat("yyyy/MM/dd  EEEE", Locale("ar")).format(Date()) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF070B22))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF111827),
                    modifier = Modifier.weight(1.05f).fillMaxHeight().border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(16.dp)).clickable { p.onOpenCarLibrary() },
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = p.selectedCar.rearResId),
                                contentDescription = p.selectedCar.displayName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                            CarLightsOverlay(isNight = p.isNight, isTopDown = false, modifier = Modifier.fillMaxSize())
                        }
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${p.speedKmh}", color = Color.White, fontWeight = FontWeight.Black, fontSize = 56.sp)
                            Text("كم/س", color = Color(0xFF60A5FA), fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(bottom = 12.dp))
                        }
                        Text("${p.selectedCar.displayName}  •  ${p.weatherText}", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f).fillMaxHeight().shadow(8.dp, RoundedCornerShape(24.dp)).clickable { p.onOpenBluetooth() }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFD946EF), Color(0xFFF43F5E)))).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Spacer(Modifier.height(4.dp))
                        Box(modifier = Modifier.size(104.dp).background(Color(0xEE18181B), CircleShape).border(3.dp, Color.White.copy(alpha = 0.35f), CircleShape), contentAlignment = Alignment.Center) {
                            Image(painter = painterResource(id = R.drawable.glyph_music), contentDescription = "موسيقى", contentScale = ContentScale.Fit, modifier = Modifier.size(84.dp))
                        }
                        Text(p.mediaTitle, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 1)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = p.onMediaPrev) { Icon(Icons.Default.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(32.dp)) }
                            Box(modifier = Modifier.size(54.dp).background(Color.White.copy(alpha = 0.25f), CircleShape).clickable { p.onMediaPlayPause() }, contentAlignment = Alignment.Center) {
                                Icon(if (p.mediaIsPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(34.dp))
                            }
                            IconButton(onClick = p.onMediaNext) { Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(32.dp)) }
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(0.95f).fillMaxHeight().shadow(8.dp, RoundedCornerShape(24.dp)).clickable { p.onOpenRadio() }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFFBBF24), Color(0xFFEA580C)))).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.Radio, null, tint = Color.White, modifier = Modifier.size(78.dp))
                        Spacer(Modifier.height(14.dp))
                        Text("راديو مصر", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                        Text(if (p.radioPlaying) "شغّال الآن" else "اضغط للتشغيل", color = Color.White.copy(alpha = 0.92f), fontSize = 13.sp)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(0.95f).fillMaxHeight().shadow(8.dp, RoundedCornerShape(24.dp)).clickable { p.onExpandMap() }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF22D3EE), Color(0xFF2563EB)))).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(clock, color = Color.White, fontWeight = FontWeight.Black, fontSize = 48.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(dateStr, color = Color.White.copy(alpha = 0.95f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().background(Color(0xFF11183A), RoundedCornerShape(18.dp)).padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CarPlaySideIcon(R.drawable.cp_ic_maps, p.iconTheme, p.customHue, p.onExpandMap)
                CarPlaySideIcon(R.drawable.cp_ic_themes, p.iconTheme, p.customHue, p.onOpenThemes)
                CarPlaySideIcon(R.drawable.cp_ic_apps, p.iconTheme, p.customHue, p.onOpenApps)
                CarPlaySideIcon(R.drawable.cp_ic_phone, p.iconTheme, p.customHue) { safeLaunch(p.context, Intent(Intent.ACTION_DIAL)) }
                CarPlaySideIcon(R.drawable.cp_ic_settings, p.iconTheme, p.customHue, p.onOpenSettings)
            }
        }
    }
}

// ---------- #3 THEME: HMI NIGHT CLUSTER (Polished v5.3 — locked LTR + crisp car render!) ----------
@Composable
private fun HmiNightThemeScreen(p: MashiThemeProps) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = Modifier.fillMaxSize().background(Color(0xFF070B14)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF111827),
                    modifier = Modifier.weight(0.85f).fillMaxHeight().border(1.dp, Color(0xFF1F2937), RoundedCornerShape(24.dp))
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(168.dp)) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(color = Color(0xFF1F2937), startAngle = 140f, sweepAngle = 260f, useCenter = false, style = Stroke(width = 16.dp.toPx()))
                                val sweep = (p.speedKmh.coerceIn(0, 180) / 180f) * 260f
                                drawArc(color = Color(0xFF3B82F6), startAngle = 140f, sweepAngle = sweep, useCenter = false, style = Stroke(width = 16.dp.toPx()))
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${p.speedKmh}", color = Color.White, fontWeight = FontWeight.Black, fontSize = 54.sp)
                                Text("كم/س", color = Color(0xFF94A3B8), fontSize = 13.sp)
                            }
                        }
                        Box(
                            modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(16.dp)).clickable { p.onOpenCarLibrary() },
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = p.selectedCar.rearResId),
                                contentDescription = p.selectedCar.displayName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                            CarLightsOverlay(isNight = p.isNight, isTopDown = false, modifier = Modifier.fillMaxSize())
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                            CarPlaySideIcon(R.drawable.cp_ic_radio, p.iconTheme, p.customHue, p.onOpenRadio)
                            CarPlaySideIcon(R.drawable.cp_ic_themes, p.iconTheme, p.customHue, p.onOpenThemes)
                            CarPlaySideIcon(R.drawable.cp_ic_settings, p.iconTheme, p.customHue, p.onOpenSettings)
                        }
                    }
                }
                Column(modifier = Modifier.weight(1.45f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xFF0F172A),
                        modifier = Modifier.fillMaxWidth().weight(1f).border(1.dp, Color(0xFF1F2937), RoundedCornerShape(24.dp))
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Real3DMapView(
                                isNight = true,
                                is3DView = p.is3DView,
                                carLocation = p.currentLocation,
                                carBearing = p.currentBearing,
                                carMarkerStyle = p.carMarkerStyle,
                                carMarkerColor = p.carMarkerColor,
                                selectedPin = p.selectedPin,
                                activeRouteGeoJson = p.activeRoute?.geoJson,
                                onMapReady = p.onMapReady,
                                onMapTap = p.onMapTap
                            )
                            IconButton(
                                onClick = p.onExpandMap,
                                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).size(36.dp).background(Color(0xCC090E1A), CircleShape)
                            ) { Icon(Icons.Default.OpenInFull, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF111827),
                        modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFF1F2937), RoundedCornerShape(20.dp)).clickable { p.onOpenBluetooth() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.mediaTitle, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                                Text(p.mediaArtist, color = Color(0xFF94A3B8), fontSize = 11.sp, maxLines = 1)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = p.onMediaPrev) { Icon(Icons.Default.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(28.dp)) }
                                IconButton(onClick = p.onMediaPlayPause) { Icon(if (p.mediaIsPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color(0xFF10B981), modifier = Modifier.size(32.dp)) }
                                IconButton(onClick = p.onMediaNext) { Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(28.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------- #4 THEME: PRO DARK (Polished v5.3 — locked LTR + giant top-down car!) ----------
@Composable
private fun ProDarkThemeScreen(p: MashiThemeProps) {
    val clock = rememberNowClock()
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(modifier = Modifier.fillMaxSize().background(Color(0xFF0D111A))) {
            Column(
                modifier = Modifier.width(78.dp).fillMaxHeight().background(Color(0xFF090D15)).padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CarPlaySideIcon(R.drawable.cp_ic_maps, p.iconTheme, p.customHue, p.onExpandMap)
                    CarPlaySideIcon(R.drawable.cp_ic_apps, p.iconTheme, p.customHue, p.onOpenApps)
                    CarPlaySideIcon(R.drawable.cp_ic_music, p.iconTheme, p.customHue, p.onOpenRadio)
                    CarPlaySideIcon(R.drawable.cp_ic_phone, p.iconTheme, p.customHue) { safeLaunch(p.context, Intent(Intent.ACTION_DIAL)) }
                }
                Column(verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CarPlaySideIcon(R.drawable.cp_ic_themes, p.iconTheme, p.customHue, p.onOpenThemes)
                    CarPlaySideIcon(R.drawable.cp_ic_settings, p.iconTheme, p.customHue, p.onOpenSettings)
                }
            }
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (p.btConnected) "LTE • BT: ${p.btDeviceName}" else "LTE • جاهز", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    Text("${p.weatherText}   $clock", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xFF1A202E),
                        modifier = Modifier.weight(0.85f).fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1.25f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { p.onOpenCarLibrary() },
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Image(
                                    painter = painterResource(id = p.selectedCar.topResId),
                                    contentDescription = p.selectedCar.displayName,
                                    contentScale = ContentScale.Crop,
                                    alignment = Alignment.BottomCenter,
                                    modifier = Modifier.fillMaxWidth().fillMaxHeight(1.55f)
                                )
                                CarLightsOverlay(isNight = p.isNight, isTopDown = true, modifier = Modifier.fillMaxSize())
                            }
                            Column {
                                Text(p.selectedCar.displayName, color = Color(0xFF94A3B8), fontSize = 12.sp)
                                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${p.speedKmh}", color = Color.White, fontWeight = FontWeight.Black, fontSize = 52.sp)
                                    Text("كم/س", color = Color(0xFF94A3B8), fontSize = 14.sp, modifier = Modifier.padding(bottom = 11.dp))
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFF242C3F), modifier = Modifier.weight(1f).clickable { p.onOpenRadio() }) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Icon(Icons.Default.Radio, null, tint = Color(0xFF3B82F6), modifier = Modifier.size(22.dp))
                                        Spacer(Modifier.height(4.dp))
                                        Text("راديو", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                                Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFF242C3F), modifier = Modifier.weight(1f).clickable { p.onOpenBluetooth() }) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Icon(Icons.Default.Bluetooth, null, tint = if (p.btConnected) Color(0xFF34D399) else Color(0xFF3B82F6), modifier = Modifier.size(22.dp))
                                        Spacer(Modifier.height(4.dp))
                                        Text("بلوتوث", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                            Text("الرحلة: ${String.format(Locale.US, "%.1f", p.tripDistanceKm)} كم • ${p.tripMinutes} د", color = Color(0xFF94A3B8), fontSize = 11.sp)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xFF1A202E),
                        modifier = Modifier.weight(1.45f).fillMaxHeight()
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Real3DMapView(
                                isNight = true,
                                is3DView = p.is3DView,
                                carLocation = p.currentLocation,
                                carBearing = p.currentBearing,
                                carMarkerStyle = p.carMarkerStyle,
                                carMarkerColor = p.carMarkerColor,
                                selectedPin = p.selectedPin,
                                activeRouteGeoJson = p.activeRoute?.geoJson,
                                onMapReady = p.onMapReady,
                                onMapTap = p.onMapTap
                            )
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color(0xE01A202E),
                                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(p.mediaTitle, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                                        Text(p.mediaArtist, color = Color(0xFF94A3B8), fontSize = 11.sp, maxLines = 1)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = p.onMediaPrev) { Icon(Icons.Default.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(24.dp)) }
                                        IconButton(onClick = p.onMediaPlayPause) { Icon(if (p.mediaIsPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(28.dp)) }
                                        IconButton(onClick = p.onMediaNext) { Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(24.dp)) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================
// v5.1: Car Library (مكتبة السيارات — Rear + Top-Down Studio Renders)
// =========================================================

enum class CarLibraryModel(
    val brand: String,
    val displayName: String,
    val colorLabel: String,
    val rearResId: Int,
    val topResId: Int
) {
    NISSAN_SUNNY("Nissan", "نيسان صني N17", "رمادي ميتاليك", R.drawable.car_sunny_rear, R.drawable.car_sunny_top),
    TOYOTA_COROLLA("Toyota", "تويوتا كورولا", "أبيض لؤلؤي", R.drawable.car_corolla_rear, R.drawable.car_corolla_top),
    HYUNDAI_ELANTRA("Hyundai", "هيونداي إلنترا", "أزرق ميتاليك", R.drawable.car_elantra_rear, R.drawable.car_elantra_top),
    KIA_SPORTAGE("Kia", "كيا سبورتاج SUV", "رمادي داكن", R.drawable.car_sportage_rear, R.drawable.car_sportage_top),
    MG_5("MG", "إم جي MG5", "أحمر ميتاليك", R.drawable.car_mg5_rear, R.drawable.car_mg5_top),
    SKODA_OCTAVIA("Skoda", "سكودا أوكتافيا", "رمادي داكن", R.drawable.car_octavia_rear, R.drawable.car_octavia_top),
    MERCEDES_C("Mercedes", "مرسيدس C-Class", "أسود لامع", R.drawable.car_mercedes_rear, R.drawable.car_mercedes_top),
    BMW_3("BMW", "BMW الفئة الثالثة", "فضي ميتاليك", R.drawable.car_bmw_rear, R.drawable.car_bmw_top),
    BYD_SEAL("BYD", "BYD Seal", "أبيض لؤلؤي", R.drawable.car_byd_rear, R.drawable.car_byd_top)
}

@Composable
private fun CarLibraryDialog(
    selected: CarLibraryModel,
    onSelect: (CarLibraryModel) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F172A),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = Color(0xFF38BDF8))
                Text("مكتبة السيارات", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("اختار عربيتك — هتظهر أوتوماتيك بالمنظور الخلفي والعلوي في الثيمات", color = Color(0xFF94A3B8), fontSize = 11.sp)
                CarLibraryModel.entries.forEach { car ->
                    val isSel = car == selected
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSel) Color(0xFF1E3A8A) else Color(0xFF1E293B),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(if (isSel) 2.dp else 1.dp, if (isSel) Color(0xFF38BDF8) else Color(0xFF334155), RoundedCornerShape(16.dp))
                            .clickable { onSelect(car) }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = car.rearResId),
                                contentDescription = car.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(width = 88.dp, height = 58.dp).clip(RoundedCornerShape(10.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(car.displayName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("${car.brand} • ${car.colorLabel}", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                            }
                            if (isSel) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF38BDF8))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold) }
        }
    )
}
