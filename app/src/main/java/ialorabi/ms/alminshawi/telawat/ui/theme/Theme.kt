package ialorabi.ms.alminshawi.telawat.ui.theme

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

internal val LightColors = lightColorScheme(
    primary = Color(0xFF405F47),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC2EBCB),
    onPrimaryContainer = Color(0xFF0C2816),
    secondaryContainer = Color(0xFFDCE7D7),
    onSecondaryContainer = Color(0xFF232F24),
    tertiaryContainer = Color(0xFFECE4C8),
    onTertiaryContainer = Color(0xFF302819)
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFFA6CFB0),
    onPrimary = Color(0xFF163622),
    primaryContainer = Color(0xFF2D4934),
    onPrimaryContainer = Color(0xFFCEEDD4),
    secondaryContainer = Color(0xFF3B483D),
    onSecondaryContainer = Color(0xFFDCE7D7),
    tertiaryContainer = Color(0xFF4B422D),
    onTertiaryContainer = Color(0xFFECE4C8)
)

@RequiresApi(Build.VERSION_CODES.S)
private fun wallpaperColors(context: Context, darkTheme: Boolean) =
    if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AlMinshawiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        wallpaperColors(context, darkTheme)
    } else {
        if (darkTheme) DarkColors else LightColors
    }

    AutoFitLayout {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
