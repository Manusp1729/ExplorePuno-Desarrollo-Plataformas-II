package unap.epis.x.explorepuno

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import unap.epis.x.explorepuno.ui.screens.home.HomeScreen
import unap.epis.x.explorepuno.ui.theme.ExplorePunoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ExplorePunoTheme {
                HomeScreen()
            }
        }
    }
}
