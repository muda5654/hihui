package com.netguard.app

import com.topjohnwu.superuser.Shell

/**
 * Тонкая обёртка над libsu. Запрашивает root один раз при первом использовании.
 */
object RootShell {

    init {
        Shell.enableVerboseLogging = false
        Shell.setDefaultBuilder(
            Shell.Builder.create()
                .setFlags(Shell.FLAG_REDIRECT_STDERR)
                .setTimeout(15)
        )
    }

    fun isRootAvailable(): Boolean = Shell.getShell().isRoot

    /** Выполняет команду и ждёт завершения, возвращает stdout построчно. */
    fun exec(cmd: String): List<String> {
        val result = Shell.cmd(cmd).exec()
        return result.out
    }

    /**
     * Запускает ДОЛГОЖИВУЩИЙ процесс от root напрямую через ProcessBuilder("su").
     * В отличие от libsu Shell.cmd(), это даёт нам java.lang.Process, который можно
     * принудительно завершить (process.destroy()) — нужно для режима "block",
     * который должен работать, пока пользователь не нажмёт "Разблокировать".
     */
    fun execPersistent(cmd: String): Process {
        val pb = ProcessBuilder("su", "-c", cmd)
        pb.redirectErrorStream(true)
        return pb.start()
    }
}
