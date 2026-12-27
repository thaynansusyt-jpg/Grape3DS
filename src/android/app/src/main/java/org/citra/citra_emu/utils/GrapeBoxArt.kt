// Grape3DS: BoxArt (caixa do jogo) baixada pela internet pelo Title ID.
// Mapa Title ID -> codigo da caixa e capas WebP: thor-3ds-db (nq-910),
// base aberta servida por CDN; arte promocional dos respectivos donos,
// baixada so para o aparelho do jogador, nada vai embutido no APK.

package org.citra.citra_emu.utils

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

object GrapeBoxArt {
    private fun dir(context: Context): File {
        val d = File(context.filesDir, "grape-boxart")
        if (!d.exists()) d.mkdirs()
        return d
    }

    fun cachedCover(context: Context, titleIdHex: String): File? {
        val f = File(dir(context), "$titleIdHex.webp")
        return if (f.exists() && f.length() > 0) f else null
    }

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences("grape3ds", Context.MODE_PRIVATE)
            .getBoolean("grape_boxart_enabled", false)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences("grape3ds", Context.MODE_PRIVATE)
            .edit().putBoolean("grape_boxart_enabled", enabled).apply()
    }

    private fun download(url: String): ByteArray {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 30000
        conn.setRequestProperty("User-Agent", "Grape3DS")
        if (conn.responseCode != 200) throw IllegalStateException("HTTP ${conn.responseCode}")
        return conn.inputStream.use { it.readBytes() }
    }

    private fun database(context: Context): File {
        val db = File(dir(context), "3dsdb.sqlite")
        val stale = !db.exists() ||
            System.currentTimeMillis() - db.lastModified() > 7L * 24 * 60 * 60 * 1000
        if (stale) {
            try {
                val gz = download(
                    "https://cdn.jsdelivr.net/gh/nq-910/thor-3ds-db@main/data/3dsdb.sqlite.gz"
                )
                val tmp = File(dir(context), "3dsdb.sqlite.tmp")
                GZIPInputStream(gz.inputStream()).use { input ->
                    tmp.outputStream().use { input.copyTo(it) }
                }
                tmp.renameTo(db)
            } catch (e: Exception) {
                if (!db.exists()) throw e // sem internet e sem cache: falha honesta
            }
        }
        return db
    }

    /** Baixa a caixa do jogo pelo Title ID e guarda no cache offline. */
    fun fetchCover(context: Context, titleIdHex: String): File {
        val dbFile = database(context)
        var gameId: String? = null
        SQLiteDatabase.openDatabase(
            dbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY
        ).use { db ->
            db.rawQuery(
                "SELECT id FROM titles WHERE title_id = ? AND has_cover = 1 LIMIT 1",
                arrayOf(titleIdHex)
            ).use { cursor ->
                if (cursor.moveToFirst()) gameId = cursor.getString(0)
            }
        }
        val id = gameId ?: throw IllegalStateException("sem caixa para $titleIdHex")
        val bytes = download(
            "https://cdn.jsdelivr.net/gh/nq-910/thor-3ds-db@main/covers/$id.webp"
        )
        if (bytes.isEmpty()) throw IllegalStateException("caixa vazia")
        val out = File(dir(context), "$titleIdHex.webp")
        val tmp = File(dir(context), "$titleIdHex.webp.tmp")
        tmp.writeBytes(bytes)
        tmp.renameTo(out)
        return out
    }
}
