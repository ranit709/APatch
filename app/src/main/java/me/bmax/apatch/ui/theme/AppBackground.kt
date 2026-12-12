package me.bmax.apatch.ui.theme

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import java.io.File

/** User-selectable background image and in-app logo (stored privately in filesDir). */
object AppBackgroundStore {
    const val PREF_ENABLED = "custom_bg_enabled"
    const val BG_FILE = "custom_bg.img"
    const val LOGO_FILE = "custom_logo.img"

    var version by mutableIntStateOf(0)
        private set

    var enabled by mutableStateOf(
        APApplication.sharedPreferences.getBoolean(PREF_ENABLED, true)
    )
        private set

    fun updateEnabled(value: Boolean) {
        APApplication.sharedPreferences.edit().putBoolean(PREF_ENABLED, value).apply()
        enabled = value
    }

    fun import(context: Context, uri: Uri, name: String): Boolean = try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            File(context.filesDir, name).outputStream().use { input.copyTo(it) }
        }
        version++
        true
    } catch (e: Exception) {
        false
    }

    fun reset(context: Context, name: String) {
        File(context.filesDir, name).delete()
        version++
    }

    fun load(context: Context, name: String, maxSide: Int = 2048): ImageBitmap? {
        val f = File(context.filesDir, name)
        if (!f.exists()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.path, bounds)
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxSide) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(f.path, opts)?.asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }
}

@Composable
fun AppBackground(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val version = AppBackgroundStore.version
    val custom = remember(version) { AppBackgroundStore.load(context, AppBackgroundStore.BG_FILE) }
    Box(modifier.fillMaxSize().background(Color.Black)) {
        if (custom != null) {
            Image(
                bitmap = custom,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Image(
                painter = painterResource(R.drawable.bg_default),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(Modifier.fillMaxSize().background(Color(0x55000000)))
    }
}

/** Translucent "glass" palette so the background image shows through cards and screens. */
fun me.bmax.apatch.ui.theme.apatch.APatchColors.glass() = copy(
    background = Color.Transparent,
    backgroundElevated = Color(0x40101020),
    surface = Color(0x8C100C24),
    surfaceVariant = Color(0x99181432),
    surfacePressed = Color(0xB3241E44),
    surfaceDock = Color(0x2EFFFFFF),
)
