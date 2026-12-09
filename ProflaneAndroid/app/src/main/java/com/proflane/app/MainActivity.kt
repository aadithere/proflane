package com.proflane.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.proflane.app.data.Session
import com.proflane.app.navigation.ProflaneApp
import com.proflane.app.ui.theme.ProflaneTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Session.init(this)
        enableEdgeToEdge()
        setContent {
            ProflaneTheme {
                ProflaneApp()
            }
        }
    }
}
