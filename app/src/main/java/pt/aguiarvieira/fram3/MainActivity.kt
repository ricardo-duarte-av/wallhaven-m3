package pt.aguiarvieira.fram3

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import pt.aguiarvieira.fram3.ui.Fram3App
import pt.aguiarvieira.fram3.ui.theme.Fram3Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as Fram3Application).container
        setContent {
            Fram3Theme { Fram3App(container) }
        }
    }
}
