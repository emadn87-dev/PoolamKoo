package com.poolamko.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.poolamko.app.domain.model.AppSettings
import com.poolamko.app.ui.navigation.PoolamBottomBar
import com.poolamko.app.ui.navigation.PoolamNavHost
import com.poolamko.app.ui.theme.PoolamTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as PoolamApp).container
        setContent {
            val settings by container.settingsRepository.observe()
                .collectAsStateWithLifecycle(initialValue = AppSettings())
            PoolamTheme(themeMode = settings.themeMode) {
                val navController = rememberNavController()
                Scaffold(bottomBar = { PoolamBottomBar(navController) }) { padding ->
                    PoolamNavHost(
                        navController = navController,
                        container = container,
                        modifier = Modifier.padding(padding),
                    )
                }
            }
        }
    }
}