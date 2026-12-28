package com.ynk.virtualdisplay.ui.components

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.annotation.SuppressLint
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.graphics.drawable.toBitmap
import com.ynk.virtualdisplay.data.model.AppInfo
import com.ynk.virtualdisplay.data.repository.RecentAppHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@SuppressLint("QueryPermissionsNeeded")
@Composable
fun AppSelectionDialog(onDismiss: () -> Unit, onAppSelected: (AppInfo) -> Unit) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var recentPkgs by remember { mutableStateOf<List<String>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val recents = RecentAppHelper.getRecentApps(context)
            recentPkgs = recents

            val installedApps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            val allApps = installedApps
                .filter { info -> (info.flags and ApplicationInfo.FLAG_SYSTEM == 0) || (pm.getLaunchIntentForPackage(info.packageName) != null) }
                .map { info -> AppInfo(info.loadLabel(pm).toString(), info.packageName) }

            val recentList = mutableListOf<AppInfo>()
            recents.forEach { pkg ->
                val app = allApps.find { it.packageName == pkg }
                if (app != null) {
                    recentList.add(app)
                }
            }
            val otherList = allApps.filter { it.packageName !in recents }.sortedBy { it.name }

            apps = recentList + otherList
            isLoading = false
        }
    }

    val query = searchQuery.trim()
    val filteredApps = if (query.isEmpty()) {
        apps
    } else {
        apps.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.8f),
            shape = MaterialTheme.shapes.medium
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "Select App to Launch", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("搜索应用名称或包名") }
                )
                Spacer(modifier = Modifier.height(8.dp))
                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    filteredApps.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (apps.isEmpty()) "No apps found" else "未找到匹配的应用")
                        }
                    }
                    else -> {
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            items(filteredApps, key = { it.packageName }) { app ->
                                val isRecent = remember(recentPkgs, app.packageName) {
                                    app.packageName in recentPkgs
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onAppSelected(app) }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AppIcon(packageName = app.packageName, contentDescription = app.name)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(text = app.name, style = MaterialTheme.typography.bodyLarge)
                                        Text(
                                            text = if (isRecent) "${app.packageName} • 最近启动" else app.packageName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isRecent) MaterialTheme.colorScheme.primary else Color.Gray
                                        )
                                    }
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppIcon(packageName: String, contentDescription: String) {
    val context = LocalContext.current
    var icon by remember(packageName) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(packageName) {
        icon = withContext(Dispatchers.IO) {
            val sizePx = (48 * context.resources.displayMetrics.density).roundToInt()
            context.packageManager.getApplicationIcon(packageName)
                .toBitmap(sizePx, sizePx)
                .asImageBitmap()
        }
    }

    val appIcon = icon
    if (appIcon != null) {
        Image(
            bitmap = appIcon,
            contentDescription = contentDescription,
            modifier = Modifier.size(48.dp)
        )
    } else {
        Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = contentDescription.take(1),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

