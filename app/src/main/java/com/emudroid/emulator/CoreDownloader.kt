package com.emudroid.emulator

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.emudroid.Console
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Baixa núcleos de emulação (.so) do buildbot oficial do libretro e guarda na pasta
 * privada do app. Cada núcleo é baixado uma vez e reutilizado.
 *
 * O usuário testa no celular; se algum .so não funcionar, ele pode substituir
 * manualmente o arquivo na pasta privada do app.
 */
object CoreDownloader {
    private const val CORES_DIR_NAME = "emudroid_cores"

    /** Pasta privada onde os núcleos .so são guardados. */
    fun coresDir(context: Context): File {
        val dir = File(context.getDir(CORES_DIR_NAME, Context.MODE_PRIVATE), "cores")
        dir.mkdirs()
        return dir
    }

    /** Caminho esperado do .so de um console. */
    fun coreFile(context: Context, console: Console): File? {
        val name = CorePaths.coreFileName(console) ?: return null
        return File(coresDir(context), name)
    }

    /** Verifica se o núcleo já está disponível localmente. */
    fun isCoreAvailable(context: Context, console: Console): Boolean {
        return coreFile(context, console)?.exists() == true
    }

    /**
     * Baixa o núcleo de emulação do console (se ainda não estiver presente).
     * Roda em thread de background. Retorna o arquivo local ou null em caso de falha.
     */
    suspend fun downloadIfNeeded(
        context: Context,
        console: Console,
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): File? {
        val file = coreFile(context, console) ?: return null
        if (file.exists()) return file

        val urlStr = CorePaths.coreUrl(console) ?: return null
        return withContext(Dispatchers.Default) {
            try {
                downloadFile(urlStr, file, onProgress)
            } catch (e: Exception) {
                file.delete()
                null
            }
        }
    }

    private suspend fun downloadFile(
        urlStr: String,
        dest: File,
        onProgress: (Int, Int) -> Unit
    ): File? {
        var connection: HttpURLConnection? = null
        var input: InputStream? = null
        return try {
            val url = URL(urlStr)
            connection = url.openConnection() as HttpURLConnection
            connection.connectTimeout = 30000
            connection.readTimeout = 30000
            connection.requestMethod = "GET"
            connection.connect()

            if (connection.responseCode != 200) {
                return@downloadFile null
            }

            val contentLength = connection.contentLength
            input = connection.inputStream
            dest.parentFile.mkdirs()
            FileOutputStream(dest).use { out ->
                val buffer = ByteArray(8192)
                var total = 0L
                var read: Int
                while (true) {
                    read = input!!.read(buffer)
                    if (read < 0) break
                    out.write(buffer, 0, read)
                    total += read
                    if (contentLength > 0) {
                        val cur = total
                        val tot = contentLength
                        Handler(Looper.getMainLooper()).post {
                            onProgress(cur.toInt(), tot.toInt())
                        }
                    }
                }
            }
            dest
        } catch (e: Exception) {
            null
        } finally {
            input?.close()
            connection?.disconnect()
        }
    }
}
