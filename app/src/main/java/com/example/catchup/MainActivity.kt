package com.example.catchup

import android.Manifest
import android.R.attr.label
import android.R.attr.onClick
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import java.util.concurrent.TimeUnit
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.catchup.ui.theme.CatchUpTheme
import kotlinx.coroutines.launch
import java.util.Calendar

@Composable
fun AppBottomNavigation(currentScreen: String, onScreenSelected: (String)->Unit) {
    NavigationBar {
        NavigationBarItem(
            selected = currentScreen == "MyShows",
            onClick = {onScreenSelected("MyShows")},
            label = {Text("My Shows")},
            icon = {Icon(Icons.Default.List, contentDescription="My Shows")}
        )
        NavigationBarItem(
            selected = currentScreen == "Search",
            onClick = {onScreenSelected("Search")},
            label = {Text("Search")},
            icon = {Icon(Icons.Default.Search, contentDescription="Search")}
        )
        NavigationBarItem(
            selected = currentScreen == "About",
            onClick = {onScreenSelected("About")},
            label = {Text("About")},
            icon = {Icon(Icons.Default.Info, contentDescription="About")}
        )
    }
}
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 1. Initialize ViewModel
        val database = AppDatabase.getDatabase(applicationContext)
        val repo = TvRepository(RetrofitClient.api,database.showDao())
        val viewModel = MainViewModel(repo)

        //noti variables
        val prefs = getSharedPreferences("app_prefs", Context.MODE_PRIVATE)

        // notification channel
        val channel = NotificationChannel(
            "episode_channel",
            "Episode Notifications",
            NotificationManager.IMPORTANCE_DEFAULT
        )
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)

        enableEdgeToEdge()
        setContent {
            CatchUpTheme {

                //compose state variables
                var hasSeenNotiPrompt by remember {mutableStateOf(prefs.getBoolean("has_seen_noti_prompt", false))}
                var notificationsEnabled by remember {mutableStateOf(prefs.getBoolean("notifications_enabled", false))}
                var showNotiDialog by remember { mutableStateOf(false) }

                //function that updates state + prefs
                fun saveHasSeenNotiPrompt(value: Boolean) {
                    hasSeenNotiPrompt = value
                    prefs.edit().putBoolean("has_seen_noti_prompt", value).apply()
                }

                fun saveNotificationsEnabled(value: Boolean) {
                    notificationsEnabled = value
                    prefs.edit().putBoolean("notifications_enabled", value).apply()
                }
                // notification scheduling
                val permissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { isGranted ->
                    saveHasSeenNotiPrompt(true)
                    if(isGranted) {
                        saveNotificationsEnabled(true)
                        val firstWork = OneTimeWorkRequestBuilder<EpisodeCheckWorker>()
                            .setInitialDelay(60, TimeUnit.SECONDS)
                            .build()

                        WorkManager.getInstance(applicationContext).enqueue(firstWork)
                        Log.d("Episode Worker", "one time worker scheduled")

                        val periodicWork = PeriodicWorkRequestBuilder<EpisodeCheckWorker>(3, TimeUnit.HOURS)
                            .build()

                        WorkManager.getInstance(applicationContext).enqueueUniquePeriodicWork(
                            "episode_check",
                            ExistingPeriodicWorkPolicy.KEEP,
                            periodicWork
                        )
                    }
                }
                LaunchedEffect(Unit) {
                    // show dialog on first launch
                    if(!hasSeenNotiPrompt) {showNotiDialog = true}
                }

                //alert dialog ui
                if(showNotiDialog) {
                    AlertDialog(
                        onDismissRequest = {showNotiDialog = false},
                        title = { Text("Enable Notifications")},
                        text = {Text("Get notified when your tracked shows air new episodes!")},
                        confirmButton = {
                            TextButton(onClick = {
                                showNotiDialog = false
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    saveHasSeenNotiPrompt(true)
                                }
                            }) {Text("Allow")}
                        },
                        dismissButton = {
                            TextButton(onClick = {
                                showNotiDialog = false
                                saveHasSeenNotiPrompt(true)
                            }) {Text("Not Now")}
                        }
                    )
                }

                // 2. State for the current screen
                var currentScreen by remember { mutableStateOf("MyShows") }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        // 3. Simple Bottom Navigation
                        AppBottomNavigation(
                            currentScreen = currentScreen,
                            onScreenSelected = { currentScreen = it }
                        )
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        // 4. Screen Switcher
                        when (currentScreen) {
                            "MyShows" -> MyShowsScreen(viewModel)
                            "Search" -> SearchScreen(viewModel)
                            "About" -> AboutScreen(
                                viewModel = viewModel,
                                notificationsEnabled = notificationsEnabled,
                                onToggleNotifications = {
                                    saveNotificationsEnabled(it)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

