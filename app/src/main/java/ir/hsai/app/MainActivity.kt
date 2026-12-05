package ir.hsai.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ir.hsai.app.ui.navigation.HaqSanjNavHost
import ir.hsai.app.ui.theme.HaqSanjTheme

class MainActivity : ComponentActivity() {

    private val appContainer: AppContainer
        get() = (application as HaqSanjApplication).container

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            appContainer.appState.handleDeepLink(intent?.data)
        }

        setContent {
            HaqSanjTheme {
                HaqSanjNavHost(container = appContainer)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        appContainer.appState.handleDeepLink(intent.data)
    }
}
