package org.gita.app

import android.content.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.util.Calendar

fun favorites(p: SharedPreferences): Set<String> = p.getStringSet("favorites", emptySet())!!.toSet()

private fun text(v: Verse) = "গীতা ${bn(v.chapter)}.${bn(v.verse)}\n\n${v.sanskrit}\n\n${v.translation}\n\n${v.source}"

fun Context.copy(v: Verse) = (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
    .setPrimaryClip(ClipData.newPlainText("Gita", text(v)))

fun Context.share(v: Verse) = startActivity(Intent.createChooser(
    Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text(v)), null))

@Composable private fun Item(title: String, body: String, onClick: () -> Unit) =
    Card(Modifier.fillMaxWidth().padding(top = 12.dp).clickable(onClick = onClick)) {
        Column(Modifier.padding(16.dp)) { Text(title, color = MaterialTheme.colorScheme.primary); Text(body, maxLines = 4) }
    }

@Composable fun Home(dao: VerseDao, prefs: SharedPreferences, open: (Int, Int?) -> Unit) {
    val all by produceState(emptyList<Verse>()) { value = dao.all() }
    val last = prefs.getInt("lastChapter", 0)
    Column(Modifier.padding(16.dp)) {
        val daily = all.getOrNull(Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % all.size.coerceAtLeast(1))
        if (daily == null) Text("যাচাইকৃত শ্লোক যোগ হলে এখানে আজকের শ্লোক দেখা যাবে।")
        else Item("আজকের শ্লোক ${bn(daily.chapter)}.${bn(daily.verse)}", daily.translation) { open(daily.chapter, daily.verse) }
        if (last > 0) Item("পড়া চালিয়ে যান", "অধ্যায় ${bn(last)}: ${names[last - 1]}") { open(last, null) }
    }
}

@Composable fun Search(dao: VerseDao, open: (Int, Int?) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val results by produceState(emptyList<Verse>(), query) {
        val q = query.trim().map { if (it in '০'..'৯') '0' + (it - '০') else it }.joinToString("")
        val ref = Regex("(\\d+)\\.(\\d+)").matchEntire(q)
        value = when {
            q.isEmpty() -> emptyList()
            ref != null -> dao.all().filter { "${it.chapter}.${it.verse}" == q }
            else -> dao.search("%${query.trim()}%")
        }
    }
    LazyColumn(Modifier.padding(16.dp)) {
        item { OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("শব্দ বা শ্লোক নম্বর (২.৪৭)") }) }
        val chapters = names.indices.filter { query.isNotBlank() && query.trim() in names[it] }
        items(chapters) { Item("অধ্যায় ${bn(it + 1)}", names[it]) { open(it + 1, null) } }
        items(results) { Item("${bn(it.chapter)}.${bn(it.verse)}", it.translation) { open(it.chapter, it.verse) } }
        if (query.isNotBlank() && results.isEmpty() && chapters.isEmpty()) item { Text("কিছু পাওয়া যায়নি।") }
    }
}

@Composable fun Library(dao: VerseDao, prefs: SharedPreferences, open: (Int, Int?) -> Unit) {
    val list by produceState(emptyList<Verse>()) {
        val saved = favorites(prefs)
        value = dao.all().filter { "${it.chapter}.${it.verse}" in saved }
    }
    LazyColumn(Modifier.padding(16.dp)) {
        if (list.isEmpty()) item { Text("কোনো শ্লোক সংরক্ষিত নেই। পড়ার সময় ☆ চাপুন।") }
        items(list) { Item("${bn(it.chapter)}.${bn(it.verse)}", it.translation) { open(it.chapter, it.verse) } }
    }
}
