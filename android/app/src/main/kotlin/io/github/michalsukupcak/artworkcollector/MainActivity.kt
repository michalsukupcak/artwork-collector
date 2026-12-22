package io.github.michalsukupcak.artworkcollector

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.michalsukupcak.artworkcollector.ui.CollectorApp
import io.github.michalsukupcak.artworkcollector.ui.LumenTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // The app is always dark, so the system icons are always light.
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        super.onCreate(savedInstanceState)
        setContent {
            val model: AppViewModel = viewModel()
            LifecycleStartEffect(model) {
                model.refreshIfOld()
                onStopOrDispose { }
            }
            LumenTheme { CollectorApp(model) }
        }
    }
}
