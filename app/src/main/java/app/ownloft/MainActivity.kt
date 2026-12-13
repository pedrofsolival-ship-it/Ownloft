package app.ownloft

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.ownloft.ui.OwnloftRoot
import app.ownloft.ui.theme.OwnloftTheme

class MainActivity : ComponentActivity() {

    private val container get() = (application as OwnloftApp).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OwnloftTheme {
                OwnloftRoot(container)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        container.playerConnection.connect()
    }

    override fun onStop() {
        container.playerConnection.disconnect()
        super.onStop()
    }
}
