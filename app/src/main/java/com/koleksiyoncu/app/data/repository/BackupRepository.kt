package com.koleksiyoncu.app.data.repository

import android.content.Context
import android.net.Uri
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Veritabanı yedeği: Tüm Firestore koleksiyonlarını JSON dosyasına aktarır.
 * Çıktı biçimi:
 * {
 *   "exportedAt": "...",
 *   "collections": {
 *     "users":    { "<uid>": { ...alanlar } },
 *     "products": { "<id>":  { ... } },
 *     "orders":   { "<id>":  { ... } },
 *     "carts":    { "<uid>": { "items": { "<productId>": { ... } } } }
 *   }
 * }
 */
class BackupRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    /** Firestore değerlerini JSON'a uygun değerlere çevirir (iç içe liste/haritalar dahil). */
    private fun toJsonValue(value: Any?): Any = when (value) {
        null -> JSONObject.NULL
        is Timestamp -> isoFormat.format(value.toDate())
        is Map<*, *> -> JSONObject().apply { value.forEach { (k, v) -> put(k.toString(), toJsonValue(v)) } }
        is List<*> -> JSONArray().apply { value.forEach { put(toJsonValue(it)) } }
        else -> value
    }

    private suspend fun exportCollection(path: String): JSONObject {
        val result = JSONObject()
        db.collection(path).get().await().documents.forEach { doc ->
            result.put(doc.id, toJsonValue(doc.data))
        }
        return result
    }

    suspend fun exportToJson(context: Context, target: Uri): Int {
        val collections = JSONObject()
        var count = 0
        for (name in listOf("users", "products", "orders")) {
            val json = exportCollection(name)
            count += json.length()
            collections.put(name, json)
        }

        // Sepetler alt koleksiyon olduğu için her kullanıcı için ayrı okunur
        val carts = JSONObject()
        collections.getJSONObject("users").keys().forEach { uid ->
            val items = exportCollection("carts/$uid/items")
            if (items.length() > 0) {
                carts.put(uid, JSONObject().put("items", items))
                count += items.length()
            }
        }
        collections.put("carts", carts)

        val root = JSONObject()
            .put("project", "Koleksiyoncu")
            .put("exportedAt", isoFormat.format(java.util.Date()))
            .put("collections", collections)

        withContext(Dispatchers.IO) {
            context.contentResolver.openOutputStream(target)?.use { out ->
                out.write(root.toString(2).toByteArray(Charsets.UTF_8))
            } ?: error("Dosya yazılamadı")
        }
        return count
    }
}
