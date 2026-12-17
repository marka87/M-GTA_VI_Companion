package at.mgta

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.activity.viewModels
import androidx.core.content.edit
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.room.Room
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import androidx.compose.material.icons.automirrored.filled.List

class Library(app: Application) : AndroidViewModel(app) {
    private val game = Room.databaseBuilder(app, GameDb::class.java, "game.db").build()
    private val users = Room.databaseBuilder(app, UserDb::class.java, "users.db").build()
    val players = users.players()
    val profiles = players.profiles()
    private val settings = app.getSharedPreferences("local", 0)
    var selected by mutableLongStateOf(settings.getLong("profile", 1))
        private set
    var entries by mutableStateOf<List<Entry>?>(null)
    var error by mutableStateOf<String?>(null)
    lateinit var starter: Starter
    lateinit var licenses: String
    lateinit var groups: List<String>

    fun select(id: Long) {
        selected = id
        settings.edit { putLong("profile", id) }
    }

    fun write(block: suspend Players.() -> Unit) {
        viewModelScope.launch {
            try {
                players.block()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                error = "Speichern fehlgeschlagen · ${e.message}"
            }
        }
    }

    init {
        viewModelScope.launch {
            try {
                players.create(Profile(1, "Spielstand 1"))
                entries = withContext(Dispatchers.IO) {
                    fun read(path: String) = app.assets.open(path).bufferedReader().use { it.readText() }
                    starter = Starter(::read)
                    licenses = read("open-map/LICENSE.txt") + "\n" + read("story/LICENSE.txt")
                    game.load(starter).also { rows ->
                        groups = rows.map { it.category }.distinct().sorted()
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                error = "Start fehlgeschlagen · ${e.message}"
            }
        }
    }

    override fun onCleared() {
        game.close()
        users.close()
    }
}

val mint = Color(0xFF66F2CD)
val coral = Color(0xFFFFAC87)
val muted = Color(0xFFA9B8C9)
val panel = Color(0xFF192534)
private val appColors = darkColorScheme(primary = mint, secondary = coral,
    background = Color(0xFF0B111B), surface = panel, secondaryContainer = Color(0xFF154943),
    onSecondaryContainer = mint, onPrimary = Color(0xFF052C24))

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val library by viewModels<Library>()
        setContent {
            MaterialTheme(colorScheme = appColors) {
                Surface(Modifier.fillMaxSize(), color = appColors.background) { CompanionApp(library) }
            }
        }
    }
}

enum class Page(val label: String) {
    Home("Home"), Map("Karte"), Search("Entdecken"), Story("Story"), Player("Mein Spiel")
}

@Composable
fun CompanionApp(lib: Library) {
    val profiles by lib.profiles.collectAsState(emptyList())
    val player = profiles.find { it.id == lib.selected }
    val rows = lib.entries
    if (rows == null || player == null) {
        Box(Modifier.safeDrawingPadding().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(lib.error ?: "Offline-Daten werden geladen …", color = mint)
        }
        return
    }
    val progress by key(player.id) {
        remember { lib.players.progress(player.id).map { list -> list.associate { it.mission to it.status } } }
            .collectAsState(emptyMap())
    }
    var page by rememberSaveable { mutableStateOf(Page.Home) }
    var detail by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("") }
    var spoilers by rememberSaveable { mutableStateOf(false) }
    var target by rememberSaveable { mutableStateOf<String?>(null) }
    val filtered = remember(query, category, spoilers, rows) {
        filterEntries(rows, query, category, spoilers)
    }
    fun navigate(next: Page) {
        detail = null
        page = next
    }
    BackHandler(detail != null || page != Page.Home) {
        if (detail != null) detail = null else navigate(Page.Home)
    }
    val icons = listOf(Icons.Default.Home, Icons.Default.LocationOn, Icons.Default.Search,
        Icons.AutoMirrored.Filled.List, Icons.Default.Person)
    Scaffold(bottomBar = {
        NavigationBar(containerColor = Color(0xFF101A27)) {
            Page.entries.forEachIndexed { index, item ->
                NavigationBarItem(selected = page == item, onClick = { navigate(item) },
                    icon = { Icon(icons[index], null) },
                    label = { Text(item.label, style = MaterialTheme.typography.labelSmall) })
            }
        }
    }) { padding ->
        Column(Modifier.padding(padding).padding(horizontal = 16.dp).fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (detail != null) TextButton(onClick = { detail = null }) { Text("‹ Zurück") }
                Text(if (detail != null) "Details" else page.label, Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                IconButton(onClick = { navigate(Page.Search) }) { Icon(Icons.Default.Search, "Suche", tint = mint) }
            }
            Text("Community-Daten · unbestätigt", color = coral, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(10.dp))
            lib.error?.let { Text(it, color = coral) }
            val open: (Entry) -> Unit = { detail = it.id }
            val pages = rememberSaveableStateHolder()
            val item = detail?.let { id -> rows.find { it.id == id } }
            val missions = remember(rows) { rows.filter { it.chapter != null } }
            if (item != null) {
                key(item.id) {
                    Details(item, lib, progress[item.id] ?: Status.Offen, { status ->
                        lib.write { save(Progress(player.id, item.id, status)) }
                    }) {
                        category = item.category
                        query = ""
                        target = item.id
                        navigate(Page.Map)
                    }
                }
            } else pages.SaveableStateProvider(page.name) {
                when (page) {
                    Page.Home -> Home(player, missions, progress, spoilers, open, ::navigate)
                    Page.Map -> key(target) {
                        GridMap(filtered, category, query, target, player, {
                            category = ""
                            query = ""
                            target = null
                        }, { lib.write { move(it) } }, open)
                    }
                    Page.Search -> Discovery(filtered, query, { query = it }, lib.groups,
                        category, { category = it }, spoilers, { spoilers = it }, open)
                    Page.Story -> Story(rows, missions, progress, spoilers, { spoilers = it }, open)
                    Page.Player -> PlayerScreen(lib, profiles, player)
                }
            }
        }
    }
}
