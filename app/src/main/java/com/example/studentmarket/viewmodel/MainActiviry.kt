package com.example.studentmarket

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.studentmarket.navigation.AppNavGraph
import com.example.studentmarket.ui.theme.StudentMarketTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            StudentMarketTheme {
                AppNavGraph()
            }
        }
    }
}