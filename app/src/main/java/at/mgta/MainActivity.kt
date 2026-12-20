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
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import androidx.compose.material.icons.automirrored.filled.List

class Library(app: Application) : AndroidViewModel(app) {
    private val game = Room.databaseBuilder(app, GameDb::class.java, "game.db").build()
    private val users = Room.databaseBuilder(app, UserDb::class.java, "users.db")
        .addMigrations(USER_MIGRATION, USER_MIGRATION_3).build()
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
    var nearby by mutableStateOf(NearbyFilter())
    /** Personal entries that point to game data ids missing from the installed data version. */
    var orphans by mutableIntStateOf(0)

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

    private fun asset(path: String) = getApplication<Application>().assets.open(path).bufferedReader().use { it.readText() }
    lateinit var packs: PackStore
    /** Game data in use: the bundled pack or an installed one (see PackStore for the rules). */
    var pack by mutableStateOf(PackInfo.parse(asset("pack.json"), "mgta-gamedata"))
        private set
    var packOrigin by mutableStateOf("Mitgeliefert")
        private set
    /** Set when an installed pack could not be loaded and the bundled data is used instead. */
    var dataNote by mutableStateOf<String?>(null)
        private set
    val updates = Updates(this, app)

    private fun open(read: (String) -> String): List<Entry> {
        val next = Starter(read)
        val rows = game.load(next)
        starter = next
        licenses = (LICENSE_FILES.map(read) + asset("MapLibre-LICENSE.txt")).joinToString("\n")
        return rows
    }

    /** Loads the selected game data into game.db; never touches users.db. Falls back to the bundled data. */
    suspend fun reload() = withContext(Dispatchers.IO) {
        val chosen = packs.selected()
        var note: String? = null
        val installed = chosen?.let { p ->
            try {
                open { File(p.dir, it).readText() }
            } catch (e: Exception) {
                note = "Installiertes Datenpaket ${p.info.version} konnte nicht geladen werden. Die mitgelieferten Daten werden verwendet."
                null
            }
        }
        val rows = installed ?: open(::asset)
        val known = rows.mapTo(HashSet()) { it.id }
        val mine = players.dump()
        val nextIndex = DiscoverIndex(rows)
        withContext(Dispatchers.Main) {
            pack = if (installed != null) chosen.info else packs.bundled
            packOrigin = if (installed != null) chosen.origin else "Mitgeliefert"
            dataNote = note
            index = nextIndex
            // Kept, never deleted: ids may return in a later data version or come from a newer backup.
            orphans = (mine.progress.map { it.mission } + mine.marks.map { it.content } + mine.visits.map { it.content })
                .count { it !in known }
            lastSearch = null
            locationFilter = null
            entries = rows
        }
    }

    init {
        viewModelScope.launch {
            try {
                if (players.allProfiles().isEmpty()) players.create(Profile(1, "Spielstand 1"))
                withContext(Dispatchers.IO) {
                    packs = PackStore(File(app.filesDir, "gamedata"), pack, BuildConfig.VERSION_CODE.toLong())
                    packs.cleanup()
                }
                reload()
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
    // Falls back to the first profile, e.g. after restoring a backup without the selected id.
    val player = profiles.find { it.id == lib.selected } ?: profiles.firstOrNull()
    val rows = lib.entries
    if (rows == null || player == null) {
        Box(Modifier.safeDrawingPadding().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(lib.error ?: "Offline-Daten werden geladen …", color = accent)
        }
        return
    }
    val loadedProgress by key(player.id) {
        remember { lib.players.progress(player.id).map { list -> list.associate { it.mission to it.status } } }
            .collectAsState(initial = null)
    }
    val marks by key(player.id) {
        remember { lib.players.marks(player.id).map { list -> list.associateBy { it.content } } }
            .collectAsState(emptyMap())
    }
    val pins by key(player.id) { remember { lib.players.pins(player.id) }.collectAsState(emptyList()) }
    val visits by key(player.id) { remember { lib.players.visits(player.id) }.collectAsState(emptyList()) }
    var view by rememberSaveable { mutableStateOf<View?>(null) }
    var pinEditing by remember { mutableStateOf<Pin?>(null) }
    var collection by rememberSaveable(player.id) { mutableStateOf<String?>(null) }
    var management by rememberSaveable { mutableStateOf(false) }
    var history by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    var info by rememberSaveable { mutableStateOf(false) }
    var page by rememberSaveable { mutableStateOf(Page.Home) }
    var detail by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    // Stored per profile, so it survives restarts and is part of the backup.
    val spoilers = player.spoilers
    val spoil: (Boolean) -> Unit = { on -> lib.write { move(player.copy(spoilers = on)) } }
    var target by rememberSaveable { mutableStateOf<String?>(null) }
    var focusRequest by rememberSaveable { mutableIntStateOf(0) }
    // Detail trail and page to restore when leaving a map opened from "Auf Karte zeigen".
    var mapReturn by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    var returnPage by rememberSaveable { mutableStateOf(Page.Home) }
    val pages = rememberSaveableStateHolder()
    val progress = loadedProgress ?: run {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    fun navigate(next: Page) {
        pinEditing = null
        mapReturn = emptyList()
        view = null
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
            view != null -> view = null
            page == Page.Map && mapReturn.isNotEmpty() -> {
                val trail = mapReturn
                navigate(returnPage)
                detail = trail.last()
                history = trail.dropLast(1)
            }
            else -> navigate(Page.Home)
        }
    }
    BackHandler(management || info || detail != null || view != null || page != Page.Home, onBack = ::back)
    val icons = listOf(Icons.Default.Home, Icons.Default.LocationOn, Icons.Default.Search,
        Icons.AutoMirrored.Filled.List, Icons.Default.Person)
    Scaffold(bottomBar = {
        NavigationBar(containerColor = panel) {
            Page.entries.forEachIndexed { index, item ->
                NavigationBarItem(selected = page == item, onClick = { navigate(item) },
                    colors = NavigationBarItemDefaults.colors(selectedIconColor = accent, selectedTextColor = accent,
                        indicatorColor = raised, unselectedIconColor = muted, unselectedTextColor = muted),
                    icon = { Icon(icons[index], null) },
                    label = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(item.label, style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (page == item) FontWeight.Bold else FontWeight.Normal)
                        }
                    })
            }
        }
    }) { padding ->
        val fullMap = page == Page.Map && detail == null && !info
        Column(Modifier.padding(padding).consumeWindowInsets(padding).imePadding()
            .padding(horizontal = if (fullMap) 0.dp else 14.dp).fillMaxSize()) {
            if (!fullMap && (management || detail != null || info || view != null)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (management || detail != null || info || view != null) TextButton(onClick = ::back) { Text("‹ Zurück") }
                    Column(Modifier.weight(1f)) {
                        if (management || detail != null || info || view != null) Text(if (management) "Kartenverwaltung" else if (info) "Quellen" else if (detail != null) "Details"
                            else view?.label ?: page.label,
                            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(communityNotice, color = rose, style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = { navigate(Page.Search) }) { Icon(Icons.Default.Search, "Suche", tint = accent) }
                }
            }
            lib.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            val open: (Entry) -> Unit = { entry ->
                detail?.let { history = history + it }
                detail = entry.id
                lib.write { visit(player.id, entry.id, System.currentTimeMillis()) }
            }
            fun locate(place: Entry) {
                val trail = detail?.let { history + it }.orEmpty()
                val from = page
                target = place.id
                focusRequest++
                navigate(Page.Map)
                mapReturn = trail
                returnPage = from
            }
            fun focusPin(pin: Pin) {
                target = "pin:${pin.id}"
                lib.locationFilter = null
                focusRequest++
                navigate(Page.Map)
            }
            fun showOnMap(ids: Set<String>) {
                lib.locationFilter = ids
                lib.lastSearch = null
                target = null
                navigate(Page.Map)
            }
            val byId = remember(rows) { rows.associateBy { it.id } }
            val item = detail?.let { byId[it] }
            val missions = remember(rows) { orderedMissions(rows) }
            val primary = remember(missions) { missions.filterNot { it.optional() } }
            val main = remember(primary) { primary.map { it.id } }
            val graph = remember(missions) { StoryGraph(missions) }
            val play = Play(missions, progress, graph, lib.starter.notes)
            fun activate(id: String, previous: Set<String>) {
                lib.write { applyStory(player.id, main, id, previous, Status.Aktiv) }
            }
            val editingPin = pinEditing
            if (editingPin != null) PinEditor(editingPin, { lib.write { save(it) } }, { lib.write { remove(it) } },
                move = null, focus = ::focusPin, close = { pinEditing = null })
            else if (management) MapManagement(lib.maps)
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
                    }, open, ::locate)
                }
            } else if (view != null) when (view!!) {
                View.Nearby -> NearbyView(progress, lib, lib.index, pins, player, marks, open, { pinEditing = it },
                    { navigate(Page.Map) }, ::showOnMap)
                View.History -> HistoryView(lib.index, visits, spoilers, open, { id -> lib.write { forget(player.id, id) } },
                    { lib.write { clearVisits(player.id) } })
                View.Pins -> PinsView(pins, player, { pinEditing = it }, ::focusPin)
                View.Cheats -> if (spoilers) CheatList(lib.index, play, marks, open) else Caption("Durch den Spoilerschutz verborgen.")
                View.Completion -> if (spoilers) CompletionList(lib.index, play, marks, open) else Caption("Durch den Spoilerschutz verborgen.")
            } else pages.SaveableStateProvider(page.name) {
                when (page) {
                    Page.Home -> Home(lib, profiles, player, play, lib.index, marks, pins, visits, spoilers, spoil, open,
                        ::locate, ::navigate, { collection = it; navigate(Page.Player) }, { view = it }) { pinEditing = it }
                    Page.Map -> GridMap(lib.index, progress, rows, lib.locationFilter, target, focusRequest, player, marks, lib.maps,
                        { target = null; lib.locationFilter = null }, { lib.write { move(it) } }, open, { info = true },
                        { mark -> lib.write { save(mark) } }, pins, { pin -> lib.write { save(pin) } }, { pin -> lib.write { remove(pin) } })
                    Page.Search -> Discovery(lib.maps, progress, lib.index, query, { query = it }, spoilers, spoil, player,
                        marks, open) { ids ->
                        if (lib.lastSearch != ids) {
                            lib.lastSearch = ids
                            lib.locationFilter = ids
                            target = null
                        }
                    }
                    Page.Story -> key(player.id) {
                        Story(rows, play, spoilers, spoil, open, ::activate)
                    }
                    Page.Player -> PlayerScreen(lib, play, spoil, collection, { collection = it }, profiles, player, lib.index, marks, pins, spoilers, open,
                        { management = true }, { view = it }) { info = true }
                }
            }
        }
    }
}
