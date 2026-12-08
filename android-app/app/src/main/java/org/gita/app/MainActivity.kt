package org.gita.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.room.Room

val names = listOf("অর্জুনবিষাদ যোগ","সাংখ্য যোগ","কর্ম যোগ","জ্ঞান যোগ","কর্মসন্ন্যাস যোগ","ধ্যান যোগ",
    "জ্ঞানবিজ্ঞান যোগ","অক্ষরব্রহ্ম যোগ","রাজবিদ্যা-রাজগুহ্য যোগ","বিভূতি যোগ","বিশ্বরূপদর্শন যোগ","ভক্তি যোগ",
    "ক্ষেত্র-ক্ষেত্রজ্ঞ বিভাগ যোগ","গুণত্রয়বিভাগ যোগ","পুরুষোত্তম যোগ","দৈবাসুরসম্পদ বিভাগ যোগ","শ্রদ্ধাত্রয়বিভাগ যোগ","মোক্ষ যোগ")
val counts = listOf(47,72,43,42,29,47,30,28,34,42,55,20,34,27,20,24,28,78)
val modes = listOf("বাংলা", "সংস্কৃত + বাংলা")

fun bn(n: Int) = n.toString().map { '০' + (it - '0') }.joinToString("")

class MainActivity : ComponentActivity() {
    private val db by lazy { Room.databaseBuilder(applicationContext, GitaDb::class.java, "gita.db").build() }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Color(0xFF17120D), surface = Color(0xFF241B13), primary = Color(0xFFD6B36A),
                onPrimary = Color(0xFF17120D), onBackground = Color(0xFFFFF5E5), onSurface = Color(0xFFFFF5E5))) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    var tab by rememberSaveable { mutableIntStateOf(0) }
                    var chapter by rememberSaveable { mutableIntStateOf(0) }
                    var ready by remember { mutableStateOf(false) }
                    val prefs = remember { getSharedPreferences("reader", MODE_PRIVATE) }
                    LaunchedEffect(Unit) { seed(applicationContext, db.verses()); ready = true }
                    fun open(c: Int, v: Int? = null) {
                        if (v != null) prefs.edit().putInt("v$c", v).apply()
                        prefs.edit().putInt("lastChapter", c).apply()
                        chapter = c
                    }
                    Scaffold(bottomBar = {
                        NavigationBar {
                            listOf("হোম" to "⌂", "গীতা" to "ॐ", "মন্ত্র" to "❀", "খোঁজ" to "⌕", "সংগ্রহ" to "★").forEachIndexed { i, (label, icon) ->
                                NavigationBarItem(tab == i, { tab = i; chapter = 0 }, { Text(icon, fontSize = 20.sp) }, label = { Text(label) })
                            }
                        }
                    }) { pad ->
                        Box(Modifier.padding(pad)) {
                            if (!ready) CircularProgressIndicator()
                            else if (chapter != 0) { BackHandler { chapter = 0 }; Reader(chapter) }
                            else when (tab) {
                                0 -> Home(db.verses(), prefs, ::open)
                                1 -> Chapters { open(it) }
                                2 -> Devotion()
                                3 -> Search(db.verses(), ::open)
                                else -> Library(db.verses(), prefs, ::open)
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable fun Chapters(open: (Int) -> Unit) = LazyColumn(Modifier.padding(16.dp)) {
        item { Text("শ্রীমদ্ভগবদ্গীতা", fontSize = 28.sp, color = MaterialTheme.colorScheme.primary) }
        items(18) { i ->
            Card(Modifier.fillMaxWidth().padding(top = 12.dp).clickable { open(i + 1) }) {
                Column(Modifier.padding(16.dp)) {
                    Text("অধ্যায় ${bn(i + 1)}: ${names[i]}", fontSize = 18.sp)
                    Text("${bn(counts[i])}টি শ্লোক")
                }
            }
        }
    }

    @Composable fun Reader(chapter: Int) {
        val prefs = remember { getSharedPreferences("reader", MODE_PRIVATE) }
        var mode by remember { mutableIntStateOf(prefs.getInt("mode", 0)) }
        var number by rememberSaveable(chapter) { mutableIntStateOf(prefs.getInt("v$chapter", 1)) }
        var size by remember { mutableFloatStateOf(prefs.getFloat("size", 18f)) }
        var saved by remember { mutableStateOf(favorites(prefs)) }
        val verses by produceState<List<Verse>?>(null, chapter) { value = db.verses().chapter(chapter) }
        val list = verses ?: return
        Column(Modifier.padding(16.dp)) {
            Row { modes.forEachIndexed { i, label ->
                FilterChip(mode == i, { mode = i; prefs.edit().putInt("mode", i).apply() }, { Text(label) }, Modifier.padding(end = 8.dp))
            } }
            if (list.isEmpty()) { Text("এই অধ্যায়ের যাচাইকৃত পাঠ এখনো যোগ করা হয়নি।"); return@Column }
            val i = list.indexOfFirst { it.verse == number }.coerceAtLeast(0)
            val v = list[i]
            fun go(n: Int) { number = list[n].verse; prefs.edit().putInt("v$chapter", number).apply() }
            val id = "${v.chapter}.${v.verse}"
            fun resize(d: Float) { size = (size + d).coerceIn(14f, 30f); prefs.edit().putFloat("size", size).apply() }
            Row {
                TextButton({
                    saved = if (id in saved) saved - id else saved + id
                    prefs.edit().putStringSet("favorites", saved).apply()
                }) { Text(if (id in saved) "★" else "☆") }
                TextButton({ copy(v) }) { Text("কপি") }
                TextButton({ share(v) }) { Text("শেয়ার") }
                TextButton({ resize(-2f) }) { Text("অ−") }
                TextButton({ resize(2f) }) { Text("অ+") }
            }
            key(i) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    Text("${bn(v.chapter)}.${bn(v.verse)}", color = MaterialTheme.colorScheme.primary)
                    val parts = if (mode == 1) listOf(v.sanskrit, v.pronunciation, v.translation, v.explanation)
                        else listOf(v.translation, v.explanation)
                    parts.forEach { Text(it, Modifier.padding(top = 16.dp), fontSize = size.sp, lineHeight = (size * 1.65f).sp) }
                    Text("${v.source} (${v.license})", Modifier.padding(top = 24.dp), fontSize = 12.sp)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Button({ go(i - 1) }, enabled = i > 0) { Text("আগের শ্লোক") }
                Button({ go(i + 1) }, enabled = i < list.lastIndex) { Text("পরের শ্লোক") }
            }
        }
    }
}
