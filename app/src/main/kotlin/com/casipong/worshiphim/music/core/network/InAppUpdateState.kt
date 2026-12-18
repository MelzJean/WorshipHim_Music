package com.casipong.worshiphim.music.core.network

import java.io.File

sealed interface InAppUpdateState {
    data object Idle : InAppUpdateState

    data class Downloading(
        val version: String,
        val bytesDownloaded: Long,
        val totalBytes: Long?
    ) : InAppUpdateState

    data class ReadyToInstall(
        val version: String,
        val apkFile: File
    ) : InAppUpdateState

    data class Error(
        val version: String,
        val message: String
    ) : InAppUpdateState
}
