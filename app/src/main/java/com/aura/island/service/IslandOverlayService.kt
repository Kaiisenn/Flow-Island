package com.aura.island.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.RuntimeShader
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.lifecycle.ViewTreeLifecycleOwner
import androidx.lifecycle.ViewTreeViewModelStoreOwner
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.LifecycleService
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.ViewTreeSavedStateRegistryOwner
import com.aura.island.MainActivity
import com.aura.island.R
import com.aura.island.ui.AuraIslandTheme
import com.aura.island.ui.OverlayIsland

class IslandOverlayService : LifecycleService(), ViewModelStoreOwner, SavedStateRegistryOwner {
    private val serviceViewModelStore = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)
    private var overlayView: ComposeView? = null
    private var windowManager: WindowManager? = null

    override val viewModelStore: ViewModelStore
        get() = serviceViewModelStore

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry

    override fun onCreate() {
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        super.onCreate()
        createNotificationChannel()
        startForeground(OVERLAY_NOTIFICATION_ID, buildNotification())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && android.provider.Settings.canDrawOverlays(this)) {
            showOverlay()
        } else {
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        return START_STICKY
    }

    private fun showOverlay() {
        val manager = getSystemService(WINDOW_SERVICE) as WindowManager
        windowManager = manager
        val composeView = ComposeView(this).apply {
            ViewTreeLifecycleOwner.set(this, this@IslandOverlayService)
            ViewTreeViewModelStoreOwner.set(this, this@IslandOverlayService)
            ViewTreeSavedStateRegistryOwner.set(this, this@IslandOverlayService)
            setContent {
                AuraIslandTheme {
                    OverlayIsland()
                }
            }
        }
        if (Build.VERSION.SDK_INT >= 33) {
            val shader = RuntimeShader(LIQUID_GLASS_SHADER)
            shader.setFloatUniform("resolution", 720f, 160f)
            shader.setFloatUniform("refraction", 0.32f)
            shader.setFloatUniform("distortion", 0.18f)
            composeView.setRenderEffect(android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "content"))
        }
        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = (8 * resources.displayMetrics.density).toInt()
        }
        manager.addView(composeView, layoutParams)
        overlayView = composeView
    }

    private fun buildNotification(): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, OVERLAY_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(getString(R.string.overlay_notification_title))
            .setContentText(getString(R.string.overlay_notification_text))
            .setContentIntent(openApp)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            OVERLAY_CHANNEL_ID,
            getString(R.string.overlay_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun onDestroy() {
        overlayView?.let { view ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) view.setRenderEffect(null)
            windowManager?.removeView(view)
        }
        overlayView = null
        IslandEventHub.clear()
        serviceViewModelStore.clear()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent): IBinder? = super.onBind(intent)

    companion object {
        private const val OVERLAY_NOTIFICATION_ID = 47
        private const val OVERLAY_CHANNEL_ID = "aura_island_overlay"

        private const val LIQUID_GLASS_SHADER = """
            uniform shader content;
            uniform float2 resolution;
            uniform float refraction;
            uniform float distortion;
            half4 main(float2 coord) {
                float2 uv = coord / resolution;
                float wave = sin((uv.x + uv.y) * 36.0) * distortion * 4.0;
                float2 offset = float2((uv.x - 0.5) * refraction * 4.0 + wave,
                                       (uv.y - 0.5) * refraction * 3.0 - wave);
                half4 base = content.eval(coord + offset);
                half red = content.eval(coord + offset + float2(1.0, 0.0)).r;
                half blue = content.eval(coord + offset - float2(1.0, 0.0)).b;
                return half4(red, base.g, blue, base.a);
            }
        """
    }
}
