package me.bmax.apatch.data.backup.device

import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.bmax.apatch.util.rootShellForResult

internal fun shellQuote(value: String): String = "'" + value.replace("'", "'\"'\"'") + "'"

internal suspend fun runRootCommand(command: String): Shell.Result = withContext(Dispatchers.IO) {
    rootShellForResult(command)
}
