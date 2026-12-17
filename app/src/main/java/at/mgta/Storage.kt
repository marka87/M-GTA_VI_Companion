package at.mgta

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity
data class Entry(
    @PrimaryKey val id: String, val title: String, val category: String,
    val chapter: String?, val alias: String?, val x: Double?, val y: Double?,
    val search: String, val payload: String
)

@Entity
data class Snapshot(@PrimaryKey val version: String)

@Dao
interface Catalogue {
    @Query("SELECT * FROM Entry WHERE alias IS NULL ORDER BY rowid")
    fun all(): List<Entry>

    @Query("SELECT version FROM Snapshot")
    fun version(): String?

    @Query("DELETE FROM Entry")
    fun clear()

    @Query("DELETE FROM Snapshot")
    fun resetVersion()

    @Insert fun insert(entries: List<Entry>)
    @Insert fun stamp(snapshot: Snapshot)
}

@Database(entities = [Entry::class, Snapshot::class], version = 1, exportSchema = false)
abstract class GameDb : RoomDatabase() {
    abstract fun catalogue(): Catalogue

    fun load(starter: Starter): List<Entry> {
        val dao = catalogue()
        if (dao.version() != starter.version) {
            val rows = starter.parse()
            runInTransaction {
                dao.clear()
                dao.resetVersion()
                dao.insert(rows)
                dao.stamp(Snapshot(starter.version))
            }
        }
        return dao.all()
    }
}

@Entity
data class Profile(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String,
                   val x: Double? = null, val y: Double? = null,
                   @ColumnInfo(defaultValue = "0") val spoilers: Boolean = false)

enum class Status { Offen, Verfügbar, Aktiv, Erledigt }

@Entity(primaryKeys = ["profile", "mission"])
data class Progress(val profile: Long, val mission: String, val status: Status)

@Entity(primaryKeys = ["profile", "content"])
data class Mark(val profile: Long, val content: String, val favorite: Boolean = false,
                val found: Boolean = false, val owned: Boolean = false, val completed: Boolean = false)

/** Personal map marker. Coordinates use the same 0–1024 grid as the community points. */
@Entity(indices = [Index("profile")])
data class Pin(@PrimaryKey(autoGenerate = true) val id: Long = 0, val profile: Long, val name: String,
               val note: String = "", val kind: String = PinKind.Ort.name, val color: Int = 0,
               val x: Double, val y: Double, val created: Long, val updated: Long, val done: Boolean = false)

/** Recently opened detail views per profile. */
@Entity(primaryKeys = ["profile", "content"])
data class Visit(val profile: Long, val content: String, val time: Long)

const val HISTORY_LIMIT = 30

val USER_MIGRATION = object : androidx.room.migration.Migration(1, 2) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("""CREATE TABLE Mark (
            profile INTEGER NOT NULL, content TEXT NOT NULL, favorite INTEGER NOT NULL,
            found INTEGER NOT NULL, owned INTEGER NOT NULL, completed INTEGER NOT NULL,
            PRIMARY KEY(profile, content))""")
    }
}

val USER_MIGRATION_3 = object : androidx.room.migration.Migration(2, 3) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE Profile ADD COLUMN spoilers INTEGER NOT NULL DEFAULT 0")
        db.execSQL("""CREATE TABLE Pin (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, profile INTEGER NOT NULL,
            name TEXT NOT NULL, note TEXT NOT NULL, kind TEXT NOT NULL, color INTEGER NOT NULL, x REAL NOT NULL,
            y REAL NOT NULL, created INTEGER NOT NULL, updated INTEGER NOT NULL, done INTEGER NOT NULL)""")
        db.execSQL("CREATE INDEX index_Pin_profile ON Pin (profile)")
        db.execSQL("""CREATE TABLE Visit (profile INTEGER NOT NULL, content TEXT NOT NULL, time INTEGER NOT NULL,
            PRIMARY KEY(profile, content))""")
    }
}

/** Complete personal data, used by the JSON backup. */
data class UserData(val profiles: List<Profile>, val progress: List<Progress>, val marks: List<Mark>,
                    val pins: List<Pin>, val visits: List<Visit>)

@Dao
interface Players {
    @Query("SELECT * FROM Mark WHERE profile = :id")
    fun marks(id: Long): Flow<List<Mark>>

    @Upsert suspend fun save(mark: Mark)

    @Query("SELECT * FROM Profile ORDER BY id")
    fun profiles(): Flow<List<Profile>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun create(profile: Profile): Long

    @Update suspend fun move(profile: Profile)

    @Query("SELECT * FROM Progress WHERE profile = :id")
    fun progress(id: Long): Flow<List<Progress>>

    @Upsert suspend fun save(progress: Progress)

    @Query("UPDATE Progress SET status='Offen' WHERE profile=:profile AND mission IN (:main) AND status='Aktiv'")
    suspend fun deactivate(profile: Long, main: List<String>)

    @Query("SELECT * FROM Pin WHERE profile = :id ORDER BY updated DESC")
    fun pins(id: Long): Flow<List<Pin>>

    @Upsert suspend fun save(pin: Pin)

    @Delete suspend fun remove(pin: Pin)

    @Query("SELECT * FROM Visit WHERE profile = :id ORDER BY time DESC")
    fun visits(id: Long): Flow<List<Visit>>

    @Upsert suspend fun save(visit: Visit)

    @Query("DELETE FROM Visit WHERE profile = :profile AND content NOT IN " +
        "(SELECT content FROM Visit WHERE profile = :profile ORDER BY time DESC LIMIT $HISTORY_LIMIT)")
    suspend fun trimVisits(profile: Long)

    @Query("DELETE FROM Visit WHERE profile = :profile AND content = :content")
    suspend fun forget(profile: Long, content: String)

    @Query("DELETE FROM Visit WHERE profile = :profile")
    suspend fun clearVisits(profile: Long)

    @Transaction
    suspend fun visit(profile: Long, content: String, time: Long) {
        save(Visit(profile, content, time))
        trimVisits(profile)
    }

    @Query("SELECT * FROM Profile ORDER BY id") suspend fun allProfiles(): List<Profile>
    @Query("SELECT * FROM Progress") suspend fun allProgress(): List<Progress>
    @Query("SELECT * FROM Mark") suspend fun allMarks(): List<Mark>
    @Query("SELECT * FROM Pin") suspend fun allPins(): List<Pin>
    @Query("SELECT * FROM Visit") suspend fun allVisits(): List<Visit>
    @Query("DELETE FROM Profile") suspend fun clearProfiles()
    @Query("DELETE FROM Progress") suspend fun clearProgress()
    @Query("DELETE FROM Mark") suspend fun clearMarks()
    @Query("DELETE FROM Pin") suspend fun clearPins()
    @Query("DELETE FROM Visit") suspend fun clearAllVisits()
    @Insert suspend fun insertProfiles(rows: List<Profile>)
    @Insert suspend fun insertProgress(rows: List<Progress>)
    @Insert suspend fun insertMarks(rows: List<Mark>)
    @Insert suspend fun insertPins(rows: List<Pin>)
    @Insert suspend fun insertVisits(rows: List<Visit>)

    @Transaction
    suspend fun dump() = UserData(allProfiles(), allProgress(), allMarks(), allPins(), allVisits())

    /** Replaces all personal data in one transaction; any failure rolls back to the previous state. */
    @Transaction
    suspend fun replaceAll(data: UserData) {
        clearProfiles(); clearProgress(); clearMarks(); clearPins(); clearAllVisits()
        insertProfiles(data.profiles); insertProgress(data.progress); insertMarks(data.marks)
        insertPins(data.pins); insertVisits(data.visits)
    }

    @Transaction
    suspend fun applyStory(profile: Long, main: List<String>, current: String, completed: Set<String>, state: Status) {
        require(state == Status.Aktiv || state == Status.Erledigt)
        val index = main.indexOf(current)
        require(index >= 0 && main.take(index).containsAll(completed))
        if (state == Status.Aktiv) deactivate(profile, main)
        completed.forEach { save(Progress(profile, it, Status.Erledigt)) }
        save(Progress(profile, current, state))
    }
}

@Database(entities = [Profile::class, Progress::class, Mark::class, Pin::class, Visit::class], version = 3, exportSchema = false)
abstract class UserDb : RoomDatabase() {
    abstract fun players(): Players
}
