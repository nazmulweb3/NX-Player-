package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

object ShareHelper {

    fun shareVideo(context: Context, uriString: String, title: String, mimeType: String = "video/*") {
        val uri = Uri.parse(uriString)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType.ifBlank { "video/*" }
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun shareMultipleVideos(context: Context, uriStrings: List<String>, chooserTitle: String) {
        if (uriStrings.isEmpty()) return
        if (uriStrings.size == 1) {
            shareVideo(context, uriStrings.first(), chooserTitle)
            return
        }
        val uris = ArrayList(uriStrings.map { Uri.parse(it) })
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "video/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun openWifiDirectSettings(context: Context) {
        val wifiDirectIntent = Intent("android.settings.WIFI_P2P_SETTINGS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val wifiFallbackIntent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(wifiDirectIntent) }
            .onFailure {
                runCatching { context.startActivity(wifiFallbackIntent) }
            }
    }

    fun installApk(context: Context, localFilePath: String?, fallbackUriString: String?): Boolean {
        return runCatching {
            val uri = when {
                !localFilePath.isNullOrBlank() && java.io.File(localFilePath).exists() -> {
                    androidx.core.content.FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        java.io.File(localFilePath)
                    )
                }
                !fallbackUriString.isNullOrBlank() -> {
                    val parsed = Uri.parse(fallbackUriString)
                    if (parsed.scheme == "file" && parsed.path != null) {
                        val f = java.io.File(parsed.path!!)
                        if (f.exists()) {
                            androidx.core.content.FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                f
                            )
                        } else parsed
                    } else parsed
                }
                else -> return false
            }

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(permIntent)
                return true
            }

            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            true
        }.getOrDefault(false)
    }

    fun openReceivedFile(context: Context, localFilePath: String?, fallbackUriString: String?, mimeType: String): Boolean {
        return runCatching {
            val uri = when {
                !localFilePath.isNullOrBlank() && java.io.File(localFilePath).exists() -> {
                    androidx.core.content.FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        java.io.File(localFilePath)
                    )
                }
                !fallbackUriString.isNullOrBlank() -> {
                    val parsed = Uri.parse(fallbackUriString)
                    if (parsed.scheme == "file" && parsed.path != null) {
                        val f = java.io.File(parsed.path!!)
                        if (f.exists()) {
                            androidx.core.content.FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                f
                            )
                        } else parsed
                    } else parsed
                }
                else -> return false
            }
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(viewIntent, "Open with").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }
}
