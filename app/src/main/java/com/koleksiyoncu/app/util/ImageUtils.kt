package com.koleksiyoncu.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Ürün fotoğrafları Firestore belgesinin içinde Base64 metni olarak saklanır.
 * Böylece ücretli Firebase Storage planına gerek kalmaz. Firestore belgesi en fazla
 * 1 MB olabildiği için fotoğraf küçültülüp JPEG olarak sıkıştırılır (~50-150 KB).
 */
object ImageUtils {

    private const val MAX_SIDE_PX = 800
    private const val MAX_BYTES = 700 * 1024

    /** Galeriden seçilen fotoğrafı küçültür, sıkıştırır ve Base64 metnine çevirir. */
    fun uriToBase64(context: Context, uri: Uri): String {
        val resolver = context.contentResolver

        // 1) Önce sadece boyutları oku (belleğe tüm resmi yüklemeden)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw AppException("Seçilen dosya okunamadı.")
        }

        // 2) 2'nin katları şeklinde ön küçültme oranı hesapla
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE_PX) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: throw AppException("Seçilen fotoğraf açılamadı.")

        // 3) Uzun kenarı MAX_SIDE_PX olacak şekilde tam ölçekle
        val scale = MAX_SIDE_PX.toFloat() / max(decoded.width, decoded.height)
        val bitmap = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).roundToInt(),
                (decoded.height * scale).roundToInt(),
                true
            )
        } else decoded

        // 4) Boyut sınırına inene kadar kaliteyi düşürerek JPEG'e sıkıştır
        var quality = 80
        var bytes: ByteArray
        do {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            bytes = out.toByteArray()
            quality -= 10
        } while (bytes.size > MAX_BYTES && quality >= 30)

        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    // Aynı fotoğrafı listede her çizimde tekrar çözmemek için küçük bir bellek önbelleği
    private val cache = object : LruCache<Int, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: Int, value: Bitmap) = value.byteCount
    }

    /** Base64 metnini Bitmap'e çevirir. Hatalı veri varsa null döner. */
    fun base64ToBitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        val key = base64.hashCode()
        cache.get(key)?.let { return it }
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.also { cache.put(key, it) }
        } catch (e: IllegalArgumentException) {
            null
        }
    }
}
