package com.example.catchup

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.widget.Switch
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.focusRequester
import com.example.catchup.MainViewModel
import com.example.catchup.Show
import com.example.catchup.ShowEntity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.material3.Switch
import androidx.core.content.ContextCompat
import android.content.Intent
import android.net.Uri

@Composable
fun ShowRow(
    show: ShowEntity,
    onDelete: (Int) ->Unit,
    onCheckEpisode: (ShowEntity) -> Unit
) {
    Card(
        modifier = Modifier.padding(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(modifier = Modifier.padding(8.dp).fillMaxWidth()) {
            AsyncImage(
                model = show.image,
                contentDescription = "Poster",
                modifier=Modifier.size(width = 60.dp, height = 90.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(show.name)
            }
            Column {
                Button(
                    onClick = { onDelete(show.id) },
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Text("Remove")
                }
                Button (
                    onClick = {onCheckEpisode(show)}
                ) {
                    Text("Check New Ep")
                }
            }
        }
    }
}

@Composable
fun CatchUpApp(
    notificationsEnabled: Boolean,
    saveNotificationsEnabled: (Boolean) -> Unit,
    viewModel: MainViewModel) {
    val shows = viewModel.showsList
    val currScreen by remember {mutableStateOf("My Shows")}
    Scaffold (
        bottomBar = {}
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            when (currScreen) {
                "My Shows" -> MyShowsScreen(viewModel)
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

@Composable
fun SearchScreen (
    viewModel: MainViewModel
) {
    var searchQuery by remember {mutableStateOf("")}
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {focusRequester.requestFocus() }
    Column(modifier = Modifier.padding(16.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = {searchQuery = it},
            label = { Text("Search for a show:")},
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
        )
        Spacer(modifier = Modifier.height(8.dp))

            //val keyboardController = LocalSoftwareKeyboardController.current
        Button (
            onClick = {
                viewModel.searchForShow(searchQuery)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Search")
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(viewModel.searchResults) {showItem ->
                SearchResultRow(
                    show = showItem,
                    onAdd = {name ->
                        viewModel.followShow(name)
                    }
                )
            }
        }

    }
}

@Composable
fun SearchResultRow(
    show: Show,
    onAdd: (String) ->Unit
) {
    Card(
        modifier = Modifier.padding(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(modifier = Modifier.padding(8.dp).fillMaxWidth()) {
            AsyncImage(
                model = show.image?.medium,
                contentDescription = "Poster",
                modifier=Modifier.size(width = 60.dp, height = 90.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(show.name)
                //Text(show.nextEpisode?: "No upcoming episodes.")
            }
            Button(onClick = { onAdd(show.name)}) {
                Text("Add")
            }
        }
    }
}

@Composable
fun MyShowsScreen(viewModel: MainViewModel) {
    val shows = viewModel.showsList

    Column {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(shows) {show ->
                ShowRow (
                    show = show,
                    onDelete = {viewModel.unfollowShow(show.id)},
                    onCheckEpisode = {viewModel.checkEpisode(it)}

                )
            }
        }
        if (viewModel.episodeMessage != null) {
            AlertDialog(
                onDismissRequest = { viewModel.clearMessages() },
                title = { Text("Episode Info") },
                text = { Text(viewModel.episodeMessage!!) },
                confirmButton = {
                    TextButton(onClick = { viewModel.clearEpisodeMessage()}) {
                        Text("OK")
                    }
                }
            )
        }


    }
}

@Composable
fun AboutScreen(
    viewModel: MainViewModel,
    notificationsEnabled: Boolean,
    onToggleNotifications: (Boolean) -> Unit
) {
    val context = LocalContext.current
    Column(modifier = Modifier
        .fillMaxSize()
        .padding(16.dp)
    ) {
        Text(
            text ="About CatchUp",
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "CatchUp helps you track your favorite TV shows and their upcoming episodes"+
                   "This app utilizes TVMaze API to fetch information about shows and their episodes",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Created by Mirshod S.",
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(modifier = Modifier.height(24.dp))
        //notification toggle
        val hasPermission = if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Episode Notifications",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            Switch (
                checked = notificationsEnabled,
                onCheckedChange = { isChecked: Boolean ->
                    if (isChecked && !hasPermission) {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        context.startActivity(intent)
                    } else {
                        onToggleNotifications(isChecked)
                    }
                }
            )
        }
        if (!hasPermission) {
            Text(
                text = "Notification permission is disabled. Tap the toggle to enable in settings.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
fun UpdateResultsDialog(
    messages: List<String>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {Text("Update Results")},
        text = {
            Column {
                if (messages.isEmpty()) {
                    Text("Everything is up to date!")
                }
                else {
                    messages.forEach {msg ->
                        Text(". $msg", modifier = Modifier.padding(vertical=4.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("OK")
            }
        }
    )
}