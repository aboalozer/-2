package com.alamer.bakery

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.alamer.bakery.ui.home.AppRoot
import com.alamer.bakery.ui.theme.AlamerTheme

/** نقطة الدخول — الواجهة العربية RTL بالثيم الداكن المعتمد. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as AlAmerApplication).container
        setContent {
            AlamerTheme {
                AppRoot(container)
            }
        }
    }
}
