package com.example.nomedia

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val NOMEDIA = ".nomedia"
private const val ACCESS = Intent.FLAG_GRANT_READ_URI_PERMISSION or
        Intent.FLAG_GRANT_WRITE_URI_PERMISSION

data class Folder(val uri: Uri, val path: String, val active: Boolean)

// The persisted permissions are the folder list; the disk is the source of truth for state.
fun loadFolders(context: Context): List<Folder> =
    context.contentResolver.persistedUriPermissions.map { permission ->
        val uri = permission.uri
        val dir = DocumentFile.fromTreeUri(context, uri)
        Folder(
            uri = uri,
            path = uri.lastPathSegment?.replace("primary:", "/") ?: uri.toString(),
            active = dir?.findFile(NOMEDIA) != null
        )
    }.sortedBy { it.path }

// Returns true on success.
fun setNoMedia(context: Context, uri: Uri, active: Boolean): Boolean {
    val dir = DocumentFile.fromTreeUri(context, uri) ?: return false
    if (!dir.canWrite()) return false
    val existing = dir.findFile(NOMEDIA)
    if (!active) return existing?.delete() ?: true
    if (existing != null) return true
    val created = dir.createFile("application/octet-stream", NOMEDIA) ?: return false
    if (created.name == NOMEDIA) return true
    created.delete() // the system renamed it, so it would have no effect
    return false
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Screen(this) } }
    }
}

@Composable
fun Screen(context: Context) {
    val scope = rememberCoroutineScope()
    var folders by remember { mutableStateOf(emptyList<Folder>()) }
    var busy by remember { mutableStateOf(true) }

    fun run(action: () -> Boolean = { true }) {
        busy = true
        scope.launch {
            val (ok, list) = withContext(Dispatchers.IO) {
                val ok = runCatching(action).getOrDefault(false)
                ok to runCatching { loadFolders(context) }.getOrDefault(emptyList())
            }
            folders = list
            busy = false
            if (!ok) Toast.makeText(context, "Operation failed", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) { run() }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) run {
            context.contentResolver.takePersistableUriPermission(uri, ACCESS)
            true
        }
    }

    Scaffold { padding ->
        Column(Modifier.padding(padding).padding(16.dp).fillMaxSize()) {
            Button(onClick = { picker.launch(null) }, modifier = Modifier.fillMaxWidth()) {
                Text("Choose folder")
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            LazyColumn {
                items(folders, key = { it.uri.toString() }) { folder ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(folder.path)
                            Text(
                                if (folder.active) "Active (media hidden)" else "Inactive (media visible)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = folder.active,
                            enabled = !busy,
                            onCheckedChange = { on -> run { setNoMedia(context, folder.uri, on) } }
                        )
                        TextButton(enabled = !busy, onClick = {
                            run {
                                context.contentResolver
                                    .releasePersistableUriPermission(folder.uri, ACCESS)
                                true
                            }
                        }) { Text("Remove") }
                    }
                }
            }
        }
    }
}
