package com.example.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.example.music.data.MusicDatabase
import com.example.music.data.SongRepositoryImpl
import com.example.music.ui.SongPerformanceScreen
import com.example.music.ui.SongViewModel
import com.example.music.ui.SongViewModelFactory
import com.example.music.ui.theme.MusicTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Instantiate Room Database and Repository
        val database = MusicDatabase.getDatabase(applicationContext)
        val repository = SongRepositoryImpl(database.songDao(), applicationContext)
        
        // Retrieve ViewModel via Factory
        val viewModel = ViewModelProvider(
            this,
            SongViewModelFactory(repository, applicationContext)
        )[SongViewModel::class.java]

        enableEdgeToEdge()
        setContent {
            MusicTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    SongPerformanceScreen(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}