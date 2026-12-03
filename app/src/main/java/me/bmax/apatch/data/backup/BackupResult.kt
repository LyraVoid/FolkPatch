package me.bmax.apatch.data.backup

import kotlinx.coroutines.CancellationException

internal inline fun <T> backupResult(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Throwable) {
    Result.failure(e)
}
