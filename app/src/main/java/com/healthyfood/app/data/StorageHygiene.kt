package com.healthyfood.app.data

import android.content.Context
import java.io.File

object StorageHygiene {
    fun trimScratch(context: Context) {
        deleteChildrenExcept(context.cacheDir) { file ->
            file.name.contains("glance", ignoreCase = true)
        }
        context.externalCacheDir?.let { deleteChildrenExcept(it) { false } }
    }

    private fun deleteChildrenExcept(dir: File, keep: (File) -> Boolean) {
        if (!dir.exists()) return
        dir.listFiles()?.forEach { file ->
            if (!keep(file)) file.deleteRecursively()
        }
    }
}
