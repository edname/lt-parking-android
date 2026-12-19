package io.github.edname.ltparking

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.edname.ltparking.parking.ParkingController
import io.github.edname.ltparking.ui.LtParkingTheme
import io.github.edname.ltparking.ui.MainScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // An order may have ended while the app was closed and the alarm could not run.
        ParkingController.restore(this)
        setContent { LtParkingTheme { MainScreen() } }
    }
}
