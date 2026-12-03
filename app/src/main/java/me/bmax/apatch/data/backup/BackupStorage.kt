package me.bmax.apatch.data.backup

interface BackupStorage {

    suspend fun test(): Result<Unit>

    suspend fun put(relativePath: String, bytes: ByteArray): Result<Unit>

    suspend fun put(relativePath: String, content: BackupContent): Result<Unit> =
        put(relativePath, content.readBytes())

    suspend fun get(relativePath: String): Result<ByteArray>

    suspend fun open(relativePath: String): Result<BackupContent> =
        get(relativePath).map { BackupContent.Bytes(it) }

    suspend fun list(prefix: String): Result<List<RemoteEntry>>

    suspend fun delete(relativePath: String): Result<Unit>
}
