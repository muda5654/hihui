package com.netguard.app

import android.content.Context
import android.os.Build
import java.io.File

object NativeTool {

    private const val BIN_NAME = "arp_tool"

    /** Копирует бинарник нужной архитектуры из assets во внутреннее хранилище и делает его исполняемым. */
    fun ensureInstalled(context: Context): String {
        val outFile = File(context.filesDir, BIN_NAME)

        val abi = Build.SUPPORTED_ABIS.firstOrNull {
            context.assets.list("bin/$it")?.contains(BIN_NAME) == true
        } ?: throw IllegalStateException(
            "Нет бинарника arp_tool для ABI ${Build.SUPPORTED_ABIS.joinToString()}. " +
            "Соберите его через GitHub Actions (см. .github/workflows/build.yml)."
        )

        context.assets.open("bin/$abi/$BIN_NAME").use { input ->
            outFile.outputStream().use { output -> input.copyTo(output) }
        }
        outFile.setExecutable(true, false)
        outFile.setReadable(true, false)

        // su нужен, т.к. файл в filesDir приложения, а исполняется он от root
        RootShell.exec("chmod 755 ${outFile.absolutePath}")
        return outFile.absolutePath
    }
}
