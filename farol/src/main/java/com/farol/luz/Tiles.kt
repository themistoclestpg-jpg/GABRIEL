package com.farol.luz

import android.accessibilityservice.AccessibilityService
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.service.notification.NotificationListenerService

/** Um botão do painel. [opens] = o Android só deixa abrir a tela de ajuste, não ligar direto. */
class Tile(val id: String, val name: String, val icon: Int, val opens: Boolean)

val TILES = listOf(
    Tile("wifi", "Wi-Fi", R.drawable.ic_wifi, true), Tile("data", "Internet", R.drawable.ic_data, true),
    Tile("bt", "Bluetooth", R.drawable.ic_bt, true), Tile("plane", "Avião", R.drawable.ic_plane, true),
    Tile("torch", "Lanterna", R.drawable.ic_torch, false), Tile("dnd", "Não perturbe", R.drawable.ic_dnd, false),
    Tile("sound", "Som", R.drawable.ic_sound, false), Tile("rotate", "Girar tela", R.drawable.ic_rotate, false),
    Tile("camera", "Câmera", R.drawable.ic_camera, true), Tile("shot", "Captura", R.drawable.ic_shot, false),
    Tile("timer", "Timer", R.drawable.ic_timer, true), Tile("lock", "Bloquear", R.drawable.ic_lock, false),
    Tile("place", "Local", R.drawable.ic_place, true), Tile("dark", "Tema escuro", R.drawable.ic_dark, true),
    Tile("saver", "Economia", R.drawable.ic_saver, true), Tile("hotspot", "Roteador", R.drawable.ic_hotspot, true),
)

val INFOS = listOf("Nada", "Hora", "Data", "Bateria", "Próximo alarme", "Não lidas", "Meu texto")
val ACTIONS = listOf("Nada", "Painel de controle", "Linha de apps", "Abrir notificações", "Lanterna", "Captura de tela", "Bloquear", "Câmera", "Tela do Farol")

/** Lê e muda os controles rápidos do celular. */
class Controls(private val svc: AccessibilityService, private val changed: () -> Unit) {
    private val audio = svc.getSystemService(AudioManager::class.java)
    private val cams = svc.getSystemService(CameraManager::class.java)
    private val nm = svc.getSystemService(NotificationManager::class.java)
    private var torch = false
    private val flash by lazy {
        runCatching { cams.cameraIdList.firstOrNull { cams.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true } }.getOrNull()
    }
    private val torchWatch = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(id: String, on: Boolean) { if (id == flash) { torch = on; changed() } }
    }

    fun start() { runCatching { cams.registerTorchCallback(torchWatch, null) } }
    fun stop() { runCatching { cams.unregisterTorchCallback(torchWatch) } }

    fun on(id: String): Boolean = when (id) {
        "wifi" -> global("wifi_on"); "bt" -> global("bluetooth_on"); "plane" -> global("airplane_mode_on"); "data" -> global("mobile_data")
        "torch" -> torch
        "dnd" -> nm.currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL
        "sound" -> audio.ringerMode == AudioManager.RINGER_MODE_NORMAL
        "rotate" -> system(Settings.System.ACCELEROMETER_ROTATION, 0) == 1
        "dark" -> svc.resources.configuration.isNight()
        "saver" -> svc.getSystemService(android.os.PowerManager::class.java).isPowerSaveMode
        "place" -> svc.getSystemService(android.location.LocationManager::class.java).isLocationEnabled
        else -> false
    }

    fun icon(t: Tile) = if (t.id != "sound") t.icon else when (audio.ringerMode) {
        AudioManager.RINGER_MODE_VIBRATE -> R.drawable.ic_vibrate; AudioManager.RINGER_MODE_SILENT -> R.drawable.ic_mute; else -> t.icon
    }

    /** Devolve verdadeiro quando sai da ilha para outra tela. */
    fun press(id: String): Boolean {
        when (id) {
            "torch" -> { flash?.let { runCatching { cams.setTorchMode(it, !torch) } }; return false }
            "dnd" -> {
                Hub.listener?.requestInterruptionFilter(if (on(id)) NotificationListenerService.INTERRUPTION_FILTER_ALL else NotificationListenerService.INTERRUPTION_FILTER_PRIORITY)
                return false
            }
            "sound" -> {
                val next = when (audio.ringerMode) { AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
                    AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_SILENT; else -> AudioManager.RINGER_MODE_NORMAL }
                return runCatching { audio.ringerMode = next }.isFailure && go(Settings.ACTION_SOUND_SETTINGS)
            }
            "rotate" -> return if (Settings.System.canWrite(svc)) {
                Settings.System.putInt(svc.contentResolver, Settings.System.ACCELEROMETER_ROTATION, if (on(id)) 0 else 1); false
            } else askWrite()
            "shot" -> { android.os.Handler(svc.mainLooper).postDelayed({ svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT) }, 700); return true }
            "lock" -> { svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN); return true }
            "camera" -> return go(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
            "timer" -> return go(AlarmClock.ACTION_SHOW_TIMERS, AlarmClock.ACTION_SHOW_ALARMS)
            "wifi" -> return if (Build.VERSION.SDK_INT >= 29) go(Settings.Panel.ACTION_WIFI, Settings.ACTION_WIFI_SETTINGS) else go(Settings.ACTION_WIFI_SETTINGS)
            "data" -> return if (Build.VERSION.SDK_INT >= 29) go(Settings.Panel.ACTION_INTERNET_CONNECTIVITY, Settings.ACTION_WIRELESS_SETTINGS) else go(Settings.ACTION_WIRELESS_SETTINGS)
            "bt" -> return go(Settings.ACTION_BLUETOOTH_SETTINGS)
            "plane" -> return go(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
            "place" -> return go(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            "dark" -> return go(Settings.ACTION_DISPLAY_SETTINGS)
            "saver" -> return go(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            "hotspot" -> return go("android.settings.TETHER_SETTINGS", Settings.ACTION_WIRELESS_SETTINGS)
        }
        return false
    }

    var volume: Float
        get() = audio.getStreamVolume(AudioManager.STREAM_MUSIC) / audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).toFloat()
        set(v) { runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, (v * audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC) + .5f).toInt(), 0) } }

    // O brilho do sistema não é linear para o olho; o quadrado deixa o controle mais natural.
    var brightness: Float
        get() = kotlin.math.sqrt(system(Settings.System.SCREEN_BRIGHTNESS, 128) / 255f)
        set(v) {
            if (!Settings.System.canWrite(svc)) return
            Settings.System.putInt(svc.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, 0)
            Settings.System.putInt(svc.contentResolver, Settings.System.SCREEN_BRIGHTNESS, (v * v * 255).toInt().coerceIn(1, 255))
        }
    val canBrightness get() = Settings.System.canWrite(svc)

    fun askWrite(): Boolean {
        runCatching { svc.startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${svc.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        return true
    }

    private fun global(k: String) = Settings.Global.getInt(svc.contentResolver, k, 0) != 0
    private fun system(k: String, d: Int) = runCatching { Settings.System.getInt(svc.contentResolver, k, d) }.getOrDefault(d)
    private fun go(vararg actions: String): Boolean {
        actions.any { runCatching { svc.startActivity(Intent(it).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess }
        return true
    }
}

fun android.content.res.Configuration.isNight() = uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK == android.content.res.Configuration.UI_MODE_NIGHT_YES
