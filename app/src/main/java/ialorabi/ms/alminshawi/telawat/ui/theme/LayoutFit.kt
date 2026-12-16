package ialorabi.ms.alminshawi.telawat.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.core.content.edit

internal object LayoutFitPreference {
    private const val KEY = "layout_auto_fit"

    private fun preferences(context: Context) =
        context.applicationContext.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    fun setEnabled(context: Context, enabled: Boolean) {
        preferences(context).edit { putBoolean(KEY, enabled) }
    }

    @Composable
    fun enabledState(): State<Boolean> {
        val context = LocalContext.current
        val prefs = remember(context) { preferences(context) }
        val enabled = remember(prefs) { mutableStateOf(prefs.getBoolean(KEY, true)) }
        DisposableEffect(prefs) {
            val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                if (key == KEY || key == null) enabled.value = prefs.getBoolean(KEY, true)
            }
            prefs.registerOnSharedPreferenceChangeListener(listener)
            enabled.value = prefs.getBoolean(KEY, true)
            onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
        }
        return enabled
    }
}

@Composable
internal fun AutoFitLayout(content: @Composable () -> Unit) {
    val enabled = LayoutFitPreference.enabledState().value
    val systemDensity = LocalDensity.current
    val windowWidthPx = LocalWindowInfo.current.containerSize.width
    val widthDp = windowWidthPx / systemDensity.density
    // Keep Android's sizing on wider windows and when larger accessibility text is requested.
    val scale = if (enabled && widthDp > 0f && systemDensity.fontScale <= 1f) {
        (widthDp / 390f).coerceIn(0.90f, 1f)
    } else {
        1f
    }

    val fitDensity = remember(systemDensity, scale) {
        if (scale == 1f) systemDensity else Density(systemDensity.density * scale, systemDensity.fontScale)
    }
    val viewConfiguration = LocalViewConfiguration.current
    val fitViewConfiguration = remember(viewConfiguration, scale) {
        if (scale == 1f) viewConfiguration else object : ViewConfiguration by viewConfiguration {
            // Keep Compose's minimum touch region the same physical size.
            override val minimumTouchTargetSize: DpSize
                get() = DpSize(
                    viewConfiguration.minimumTouchTargetSize.width / scale,
                    viewConfiguration.minimumTouchTargetSize.height / scale
                )
        }
    }
    CompositionLocalProvider(
        LocalDensity provides fitDensity,
        LocalViewConfiguration provides fitViewConfiguration,
        content = content
    )
}
