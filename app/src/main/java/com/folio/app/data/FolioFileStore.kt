package com.folio.app.data

import android.content.Context
import java.io.File

interface FolioStorage {
    fun load(): PersistedFolioState?
    fun save(state: PersistedFolioState)
}

class AndroidFileFolioStorage(context: Context) : FolioStorage {

    private val appContext = context.applicationContext
    private val stateFile: File
        get() = File(appContext.filesDir, STATE_FILE_NAME)

    override fun load(): PersistedFolioState? {
        return runCatching {
            val file = stateFile
            if (!file.exists()) return null
            val content = file.readText(Charsets.UTF_8)
            FolioStateSerializer.decode(content)
        }.getOrNull()
    }

    override fun save(state: PersistedFolioState) {
        runCatching {
            val target = stateFile
            val parent = target.parentFile
            if (parent != null && !parent.exists()) {
                parent.mkdirs()
            }
            val temp = File(parent, "$STATE_FILE_NAME.tmp")
            val json = FolioStateSerializer.encode(state)
            temp.writeText(json, Charsets.UTF_8)
            if (target.exists() && !target.delete()) {
                // Fall back to direct write if rename-replace fails
                target.writeText(json, Charsets.UTF_8)
                temp.delete()
            } else if (!temp.renameTo(target)) {
                target.writeText(json, Charsets.UTF_8)
                temp.delete()
            }
        }
    }

    private companion object {
        const val STATE_FILE_NAME = "folio_state_v1.json"
    }
}
