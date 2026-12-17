package com.linkvault.data.backup

import android.content.Context
import android.net.Uri
import com.linkvault.domain.backup.BackupFileStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class AndroidBackupFileStore @Inject constructor(
    @ApplicationContext private val context: Context,
) : BackupFileStore {

    override suspend fun write(location: String, content: String) = withContext(Dispatchers.IO) {
        val uri = Uri.parse(location)
        val stream = context.contentResolver.openOutputStream(uri, "wt")
            ?: throw IOException("Cannot open output for $uri")
        stream.bufferedWriter(Charsets.UTF_8).use { writer -> writer.write(content) }
    }

    override suspend fun read(location: String): String = withContext(Dispatchers.IO) {
        val uri = Uri.parse(location)
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Cannot open input for $uri")
        stream.bufferedReader(Charsets.UTF_8).use { reader -> reader.readText() }
    }
}
