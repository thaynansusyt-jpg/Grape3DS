// Grape3DS v0.3: banco de cheats online por Title ID (GPLv3)
// Fonte: Sharkive (FlagBrew), banco Gateshark aberto, GPL-3.0:
// https://github.com/FlagBrew/Sharkive (arquivos 3ds/<TITLE_ID>.txt)
// Os cheats sao de contribuidores da comunidade e podem nao funcionar
// em toda regiao/versao do jogo; por isso entram desligados.

package org.citra.citra_emu.features.cheats.model

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object GrapeCheatDatabase {
    data class Entry(val name: String, val code: String)
    data class Result(val entries: List<Entry>, val fromCache: Boolean)

    private val codeLine = Regex("^[0-9A-Fa-f]{8} [0-9A-Fa-f]{8}$")

    fun titleIdHex(titleId: Long): String = "%016X".format(titleId)

    private fun cacheFile(context: Context, titleIdHex: String): File {
        val dir = File(context.filesDir, "grape-cheats-cache")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "$titleIdHex.txt")
    }

    /** Baixa do Sharkive; sem internet, usa o cache offline se existir. */
    fun fetch(context: Context, titleIdHex: String): Result {
        val cache = cacheFile(context, titleIdHex)
        return try {
            val url = URL(
                "https://raw.githubusercontent.com/FlagBrew/Sharkive/master/3ds/$titleIdHex.txt"
            )
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 15000
            conn.readTimeout = 20000
            conn.setRequestProperty("User-Agent", "Grape3DS")
            if (conn.responseCode != 200) {
                throw IllegalStateException("HTTP ${conn.responseCode}")
            }
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            if (text.isBlank()) throw IllegalStateException("vazio")
            // Cache offline: grava atomico via temporario.
            val tmp = File(cache.parentFile, "$titleIdHex.txt.tmp")
            tmp.writeText(text)
            tmp.renameTo(cache)
            Result(parse(text), fromCache = false)
        } catch (e: Exception) {
            if (cache.exists() && cache.length() > 0) {
                Result(parse(cache.readText()), fromCache = true)
            } else {
                throw e
            }
        }
    }

    /** Formato Gateshark/Sharkive: [Nome] seguido de linhas XXXXXXXX YYYYYYYY. */
    fun parse(text: String): List<Entry> {
        val entries = mutableListOf<Entry>()
        var name: String? = null
        val lines = mutableListOf<String>()
        fun flush() {
            val n = name
            if (n != null && lines.isNotEmpty()) {
                entries.add(Entry(n, lines.joinToString("\n")))
            }
            lines.clear()
        }
        for (raw in text.lines()) {
            val line = raw.trim()
            when {
                line.startsWith("[") && line.endsWith("]") -> {
                    flush()
                    name = line.substring(1, line.length - 1).trim()
                }
                codeLine.matches(line) -> lines.add(line.uppercase())
                // ignora comentarios, *citra_enabled e linhas invalidas
            }
        }
        flush()
        return entries
    }
}
