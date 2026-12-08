package org.gita.app

import android.content.Context
import androidx.room.*
import org.json.JSONArray

@Entity(tableName = "verses", primaryKeys = ["chapter", "verse"])
data class Verse(val chapter: Int, val verse: Int, val sanskrit: String, val pronunciation: String,
    val translation: String, val explanation: String, val source: String, val license: String)

@Dao interface VerseDao {
    @Query("SELECT * FROM verses WHERE chapter = :c ORDER BY verse") suspend fun chapter(c: Int): List<Verse>
    @Query("SELECT * FROM verses ORDER BY chapter, verse") suspend fun all(): List<Verse>
    @Query("SELECT * FROM verses WHERE sanskrit LIKE :q OR translation LIKE :q OR explanation LIKE :q OR pronunciation LIKE :q ORDER BY chapter, verse LIMIT 50")
    suspend fun search(q: String): List<Verse>
    @Query("SELECT COUNT(*) FROM verses") suspend fun count(): Int
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insert(v: List<Verse>)
}

@Database(entities = [Verse::class], version = 1, exportSchema = false)
abstract class GitaDb : RoomDatabase() { abstract fun verses(): VerseDao }

suspend fun seed(context: Context, dao: VerseDao) {
    if (dao.count() > 0) return
    val a = JSONArray(context.assets.open("verses.json").bufferedReader().use { it.readText() })
    dao.insert(List(a.length()) { i ->
        a.getJSONObject(i).run {
            Verse(getInt("chapter"), getInt("verse"), getString("sanskrit"), optString("pronunciation"),
                getString("translation"), optString("explanation"), getString("source"), getString("license"))
        }
    })
}
