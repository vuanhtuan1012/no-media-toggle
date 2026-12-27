package com.example.nomedia

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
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
private const val RELEASES_URL = "https://github.com/vuanhtuan1012/nomedia-toggle/releases/latest"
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

private val Teal = Color(0xFF00695C)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Light status bar icons on top of the teal header
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        val colors = lightColorScheme(
            primary = Teal,
            background = Color(0xFFF3F7F6),
            onSurfaceVariant = Color(0xFF4F605D)
        )
        setContent { MaterialTheme(colorScheme = colors) { Screen(this) } }
    }
}

fun openReleases(context: Context) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES_URL)))
    }.onFailure {
        Toast.makeText(context, "No browser found", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun Header(allHidden: Boolean, enabled: Boolean, onEyeClick: () -> Unit) {
    val context = LocalContext.current
    val version = remember {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }
    Row(
        Modifier.fillMaxWidth().background(Teal).statusBarsPadding().padding(20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Slashed eye only when every folder is hidden
        IconButton(onClick = onEyeClick, enabled = enabled) {
            Image(
                painterResource(if (allHidden) R.drawable.ic_eye_off else R.drawable.ic_eye),
                contentDescription = if (allHidden) "Show all" else "Hide all"
            )
        }
        Spacer(Modifier.width(4.dp))
        Column(Modifier.weight(1f)) {
            Text("NoMedia Toggle", color = Color.White, style = MaterialTheme.typography.titleLarge)
            Text("Version $version", color = Color.White, style = MaterialTheme.typography.bodySmall)
        }
        // Opens the browser, so the app itself needs no INTERNET permission
        FilledIconButton(
            onClick = { openReleases(context) },
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = Color.White.copy(alpha = 0.18f)
            )
        ) {
            Icon(
                painterResource(R.drawable.ic_update),
                contentDescription = "Check for updates",
                tint = Color.White
            )
        }
    }
}

@Composable
fun FolderCard(folder: Folder, enabled: Boolean, onToggle: (Boolean) -> Unit, onRemove: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(folder.path, fontWeight = FontWeight.SemiBold)
                Text(
                    if (folder.active) "Media hidden" else "Media visible",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Switch(checked = folder.active, enabled = enabled, onCheckedChange = onToggle)
            TextButton(
                onClick = onRemove,
                enabled = enabled,
                modifier = Modifier.semantics { contentDescription = "Remove ${folder.path}" }
            ) { Text("×", style = MaterialTheme.typography.titleLarge) }
        }
    }
}

@Composable
fun Screen(context: Context) {
    val scope = rememberCoroutineScope()
    var folders by remember { mutableStateOf(emptyList<Folder>()) }
    var busy by remember { mutableStateOf(true) }

    var confirmShowAll by remember { mutableStateOf(false) }

    fun run(failure: () -> String = { "Operation failed" }, action: () -> Boolean = { true }) {
        busy = true
        scope.launch {
            val (ok, list) = withContext(Dispatchers.IO) {
                val ok = runCatching(action).getOrDefault(false)
                ok to runCatching { loadFolders(context) }.getOrDefault(emptyList())
            }
            folders = list
            busy = false
            if (!ok) Toast.makeText(context, failure(), Toast.LENGTH_SHORT).show()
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

    fun setAll(active: Boolean) {
        val targets = folders
        var updated = 0
        run(failure = { "$updated of ${targets.size} updated" }) {
            // One failing folder must not stop the others
            updated = targets.count {
                runCatching { setNoMedia(context, it.uri, active) }.getOrDefault(false)
            }
            updated == targets.size
        }
    }

    if (confirmShowAll) {
        AlertDialog(
            onDismissRequest = { confirmShowAll = false },
            title = { Text("Show all media?") },
            text = { Text("Media in all ${folders.size} folders will become visible in gallery apps.") },
            confirmButton = {
                Button(onClick = { confirmShowAll = false; setAll(false) }) { Text("Show all") }
            },
            dismissButton = {
                TextButton(onClick = { confirmShowAll = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            val everythingHidden = folders.isNotEmpty() && folders.all { it.active }
            Header(
                allHidden = everythingHidden,
                enabled = !busy && folders.isNotEmpty(),
                onEyeClick = { if (everythingHidden) confirmShowAll = true else setAll(true) }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { picker.launch(null) },
                containerColor = Teal,
                contentColor = Color.White
            ) { Text("+ Add folder") }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (!busy && folders.isEmpty()) {
                Text("No folders yet. Tap + Add folder.", Modifier.padding(16.dp))
            }
            if (folders.isNotEmpty()) {
                val hidden = folders.count { it.active }
                val allHidden = hidden == folders.size
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("$hidden of ${folders.size} hidden")
                    OutlinedButton(
                        enabled = !busy,
                        onClick = { if (allHidden) confirmShowAll = true else setAll(true) }
                    ) { Text(if (allHidden) "Show all" else "Hide all") }
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, top = 10.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(folders, key = { it.uri.toString() }) { folder ->
                    FolderCard(
                        folder = folder,
                        enabled = !busy,
                        onToggle = { on -> run { setNoMedia(context, folder.uri, on) } },
                        onRemove = {
                            run {
                                context.contentResolver
                                    .releasePersistableUriPermission(folder.uri, ACCESS)
                                true
                            }
                        }
                    )
                }
            }
        }
    }
}
