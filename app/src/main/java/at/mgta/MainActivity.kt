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
    private val users = Room.databaseBuilder(app, UserDb::class.java, "users.db").addMigrations(USER_MIGRATION).build()
    val players = users.players()
    val profiles = players.profiles()
    private val settings = app.getSharedPreferences("local", 0)
    var selected by mutableLongStateOf(settings.getLong("profile", 1))
        private set
    var entries by mutableStateOf<List<Entry>?>(null)
    var error by mutableStateOf<String?>(null)
    lateinit var starter: Starter
    lateinit var licenses: String
    lateinit var index: DiscoverIndex
    val maps = MapPackages(app)
    var lastSearch: Set<String>? = null
    var locationFilter by mutableStateOf<Set<String>?>(null)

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
                    licenses = listOf("open-map/LICENSE.txt", "story/LICENSE.txt", "databank/LICENSE.txt",
                        "atlas/LICENSE.txt", "MapLibre-LICENSE.txt").joinToString("\n", transform = ::read)
                    game.load(starter).also { rows ->
                        index = DiscoverIndex(rows)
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
            Text(lib.error ?: "Offline-Daten werden geladen …", color = accent)
        }
        return
    }
    val progress by key(player.id) {
        remember { lib.players.progress(player.id).map { list -> list.associate { it.mission to it.status } } }
            .collectAsState(emptyMap())
    }
    val marks by key(player.id) {
        remember { lib.players.marks(player.id).map { list -> list.associateBy { it.content } } }
            .collectAsState(emptyMap())
    }
    var management by rememberSaveable { mutableStateOf(false) }
    var history by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    var info by rememberSaveable { mutableStateOf(false) }
    var page by rememberSaveable { mutableStateOf(Page.Home) }
    var detail by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var spoilers by rememberSaveable { mutableStateOf(false) }
    var target by rememberSaveable { mutableStateOf<String?>(null) }
    var focusRequest by rememberSaveable { mutableIntStateOf(0) }
    // Detail trail and page to restore when leaving a map opened from "Auf Karte zeigen".
    var mapReturn by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    var returnPage by rememberSaveable { mutableStateOf(Page.Home) }
    fun navigate(next: Page) {
        mapReturn = emptyList()
        management = false
        info = false
        history = emptyList()
        detail = null
        page = next
    }
    fun back() {
        when {
            info -> info = false
            management -> management = false
            history.isNotEmpty() -> {
                detail = history.last()
                history = history.dropLast(1)
            }
            detail != null -> detail = null
            page == Page.Map && mapReturn.isNotEmpty() -> {
                val trail = mapReturn
                navigate(returnPage)
                detail = trail.last()
                history = trail.dropLast(1)
            }
            else -> navigate(Page.Home)
        }
    }
    BackHandler(management || info || detail != null || page != Page.Home, onBack = ::back)
    val icons = listOf(Icons.Default.Home, Icons.Default.LocationOn, Icons.Default.Search,
        Icons.AutoMirrored.Filled.List, Icons.Default.Person)
    Scaffold(bottomBar = {
        NavigationBar(containerColor = panel) {
            Page.entries.forEachIndexed { index, item ->
                NavigationBarItem(selected = page == item, onClick = { navigate(item) },
                    icon = { Icon(icons[index], null) },
                    label = { Text(item.label, style = MaterialTheme.typography.labelSmall) })
            }
        }
    }) { padding ->
        val fullMap = page == Page.Map && detail == null && !info
        Column(Modifier.padding(padding).consumeWindowInsets(padding).imePadding()
            .padding(horizontal = if (fullMap) 0.dp else 14.dp).fillMaxSize()) {
            if (!fullMap) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (management || detail != null || info) TextButton(onClick = ::back) { Text("‹ Zurück") }
                    Column(Modifier.weight(1f)) {
                        Text(if (management) "Kartenverwaltung" else if (info) "Quellen" else if (detail != null) "Details" else page.label,
                            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Community · unbestätigt", color = rose, style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = { navigate(Page.Search) }) { Icon(Icons.Default.Search, "Suche", tint = accent) }
                }
            }
            lib.error?.let { Text(it, color = rose) }
            val open: (Entry) -> Unit = { entry ->
                detail?.let { history = history + it }
                detail = entry.id
            }
            val pages = rememberSaveableStateHolder()
            val item = detail?.let { id -> rows.find { it.id == id } }
            val missions = remember(rows) { orderedMissions(rows) }
            val primary = remember(missions) { missions.filterNot { it.optional() } }
            val main = remember(primary) { primary.map { it.id } }
            val graph = remember(missions) { StoryGraph(missions) }
            val play = Play(missions, progress, graph, lib.starter.notes)
            fun activate(id: String, previous: Set<String>) {
                lib.write { applyStory(player.id, main, id, previous, Status.Aktiv) }
            }
            if (management) MapManagement(lib.maps)
            else if (info) Information(lib, item)
            else if (item != null) {
                key(item.id, player.id) {
                    var requested by rememberSaveable { mutableStateOf<Status?>(null) }
                    val pending = requested
                    val current = progress[item.id] ?: Status.Offen
                    if (pending != null) {
                        Takeover(primary, progress, { requested = null }, item, pending) { id, previous ->
                            lib.write { applyStory(player.id, main, id, previous, pending) }
                            requested = null
                        }
                    } else Details(item, { info = true }, lib.index, player, play, marks,
                        { mark -> lib.write { save(mark) } }, current, { status ->
                        when {
                            status == current -> Unit
                            item.id in main && (status == Status.Aktiv || status == Status.Erledigt) &&
                                (current == Status.Erledigt || gaps(primary, item, progress).isNotEmpty()) ->
                                requested = status
                            item.id in main && status == Status.Aktiv -> activate(item.id, emptySet())
                            else -> lib.write { save(Progress(player.id, item.id, status)) }
                        }
                    }, open) { place ->
                        val trail = history + item.id
                        val from = page
                        target = place.id
                        focusRequest++
                        navigate(Page.Map)
                        mapReturn = trail
                        returnPage = from
                    }
                }
            } else pages.SaveableStateProvider(page.name) {
                when (page) {
                    Page.Home -> Home(player, play, spoilers, open, ::navigate)
                    Page.Map -> GridMap(rows, lib.locationFilter, target, focusRequest, player, marks, lib.maps,
                        { target = null; lib.locationFilter = null }, { lib.write { move(it) } }, open, { info = true })
                    Page.Search -> Discovery(lib.index, query, { query = it }, spoilers, { spoilers = it }, player,
                        marks, open) { ids ->
                        if (lib.lastSearch != ids) {
                            lib.lastSearch = ids
                            lib.locationFilter = ids
                            target = null
                        }
                    }
                    Page.Story -> key(player.id) {
                        Story(rows, play, spoilers, { spoilers = it }, open, ::activate)
                    }
                    Page.Player -> PlayerScreen(lib, profiles, player, lib.index, play, marks, spoilers, open,
                        { management = true }) { info = true }
                }
            }
        }
    }
}
