package org.gita.app

import android.content.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.json.*
import java.io.File
import java.net.*

// Set this to your Firebase project ID.
const val PROJECT_ID = "YOUR_PROJECT_ID"

/** Downloads published documents. The old cache is replaced only after a successful, parsed response. */
suspend fun sync(context: Context, kind: String) = withContext(Dispatchers.IO) {
    val url = URL("https://firestore.googleapis.com/v1/projects/$PROJECT_ID/databases/(default)/documents:runQuery")
    val query = """{"structuredQuery":{"from":[{"collectionId":"$kind"}],"where":{"fieldFilter":{"field":{"fieldPath":"published"},"op":"EQUAL","value":{"booleanValue":true}}}}}"""
    val c = url.openConnection() as HttpURLConnection
    c.connectTimeout = 10000; c.readTimeout = 10000; c.doOutput = true
    c.setRequestProperty("Content-Type", "application/json")
    c.outputStream.use { it.write(query.toByteArray()) }
    check(c.responseCode == 200)
    val body = c.inputStream.bufferedReader().use { it.readText() }
    JSONArray(body)
    File(context.filesDir, "$kind.json").writeText(body)
}

private fun load(context: Context, kind: String): List<Pair<String, String>> {
    val file = File(context.filesDir, "$kind.json")
    if (!file.exists()) return emptyList()
    val a = JSONArray(file.readText())
    return (0 until a.length()).mapNotNull { i ->
        val f = a.getJSONObject(i).optJSONObject("document")?.optJSONObject("fields") ?: return@mapNotNull null
        fun s(k: String) = f.optJSONObject(k)?.optString("stringValue").orEmpty()
        val keys = if (kind == "mantras") listOf("deity", "category", "sanskrit", "pronunciation", "meaning")
            else listOf("text", "category", "attribution", "source")
        s("title") to keys.map(::s).filter { it.isNotBlank() }.joinToString("\n\n")
    }
}

@Composable fun Devotion() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var kind by remember { mutableStateOf("mantras") }
    var version by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("") }
    val list = remember(kind, version) { load(context, kind) }
    LazyColumn(Modifier.padding(16.dp)) {
        item {
            Row {
                listOf("mantras" to "মন্ত্র", "quotes" to "বাণী").forEach { (k, label) ->
                    FilterChip(kind == k, { kind = k }, { Text(label) }, Modifier.padding(end = 8.dp))
                }
                TextButton({
                    scope.launch {
                        status = "আপডেট হচ্ছে…"
                        status = try { sync(context, "mantras"); sync(context, "quotes"); version++; "আপডেট হয়েছে" }
                        catch (e: CancellationException) { throw e }
                        catch (e: Exception) { "আপডেট করা যায়নি। আগের তথ্য রাখা আছে।" }
                    }
                }) { Text("আপডেট") }
            }
            Text(status)
            if (list.isEmpty()) Text("এখনো কিছু নেই। ইন্টারনেট চালু করে আপডেট চাপুন।")
        }
        items(list) { (title, body) ->
            Card(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text(title, color = MaterialTheme.colorScheme.primary); Text(body)
                    TextButton({
                        (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                            .setPrimaryClip(ClipData.newPlainText(title, "$title\n\n$body"))
                    }) { Text("কপি") }
                }
            }
        }
    }
}
