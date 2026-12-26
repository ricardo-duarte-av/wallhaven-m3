package pt.aguiarvieira.fram3

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import pt.aguiarvieira.fram3.data.linkIn
import pt.aguiarvieira.fram3.data.wallpaperIdIn
import pt.aguiarvieira.fram3.ui.Fram3App
import pt.aguiarvieira.fram3.ui.theme.Fram3Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val link = linkIn(intent)
        val linkedWallpaper = link?.let(::wallpaperIdIn)
        if (link != null && linkedWallpaper == null) {
            // Any text can be shared with the app.
            Toast.makeText(this, R.string.link_unknown, Toast.LENGTH_LONG).show()
            finish()
            return
        }
        val container = (application as Fram3Application).container
        setContent {
            Fram3Theme { Fram3App(container, linkedWallpaper) }
        }
    }
}
