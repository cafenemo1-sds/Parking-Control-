package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.AppDatabase
import com.example.data.RecordRepository
import com.example.ui.ParkingApp
import com.example.ui.ParkingViewModel
import com.example.ui.ParkingViewModelFactory
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    
    // Initialize Room Database, DAO and Repository
    val database = AppDatabase.getDatabase(applicationContext)
    val dao = database.recordDao()
    val repository = RecordRepository(dao)
    
    // Factory-based ViewModel injection
    val viewModelFactory = ParkingViewModelFactory(repository)
    val viewModel = ViewModelProvider(this, viewModelFactory)[ParkingViewModel::class.java]
    
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        ParkingApp(viewModel = viewModel)
      }
    }
  }
}
