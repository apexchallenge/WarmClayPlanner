package com.warmclay.planner

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.warmclay.planner.ui.PlannerApp
import com.warmclay.planner.ui.theme.ClayTheme

class MainActivity : ComponentActivity() {

    private val vm: PlannerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent {
            ClayTheme {
                PlannerApp(vm)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refreshClock()
    }
}
