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
                   val x: Double? = null, val y: Double? = null)

enum class Status { Offen, Verfügbar, Aktiv, Erledigt }

@Entity(primaryKeys = ["profile", "mission"])
data class Progress(val profile: Long, val mission: String, val status: Status)

@Entity(primaryKeys = ["profile", "content"])
data class Mark(val profile: Long, val content: String, val favorite: Boolean = false,
                val found: Boolean = false, val owned: Boolean = false, val completed: Boolean = false)

val USER_MIGRATION = object : androidx.room.migration.Migration(1, 2) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("""CREATE TABLE Mark (
            profile INTEGER NOT NULL, content TEXT NOT NULL, favorite INTEGER NOT NULL,
            found INTEGER NOT NULL, owned INTEGER NOT NULL, completed INTEGER NOT NULL,
            PRIMARY KEY(profile, content))""")
    }
}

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

@Database(entities = [Profile::class, Progress::class, Mark::class], version = 2, exportSchema = false)
abstract class UserDb : RoomDatabase() {
    abstract fun players(): Players
}
