package com.example.ui.player

import android.content.Context
import android.webkit.WebResourceResponse
import androidx.webkit.WebViewAssetLoader
import java.io.File
import java.io.FileInputStream
import java.net.URLConnection

object GameWebViewAssetHelper {

    fun createAssetLoader(context: Context): WebViewAssetLoader {
        val importedDir = File(context.filesDir, "imported_games").apply { mkdirs() }
        return WebViewAssetLoader.Builder()
            .setDomain("appassets.androidplatform.net")
            .addPathHandler("/assets/", SafeAssetsPathHandler(context))
            .addPathHandler("/imported/", ImportedGamesPathHandler(importedDir))
            .build()
    }

    private class SafeAssetsPathHandler(
        private val context: Context
    ) : WebViewAssetLoader.PathHandler {
        private val delegate = WebViewAssetLoader.AssetsPathHandler(context)

        override fun handle(path: String): WebResourceResponse? {
            val cleanPath = path.trimStart('/')
            val response = delegate.handle(cleanPath) ?: return null
            val mime = guessMimeType(cleanPath)
            response.mimeType = mime
            if (mime.startsWith("text/") || mime == "application/javascript" || mime == "application/json") {
                response.encoding = "UTF-8"
            }
            val headers = response.responseHeaders?.toMutableMap() ?: mutableMapOf()
            headers["Access-Control-Allow-Origin"] = "*"
            headers["Cross-Origin-Resource-Policy"] = "cross-origin"
            response.responseHeaders = headers
            return response
        }
    }

    private class ImportedGamesPathHandler(
        private val rootDir: File
    ) : WebViewAssetLoader.PathHandler {

        override fun handle(path: String): WebResourceResponse? {
            val cleanPath = path.trimStart('/')
            val targetFile = File(rootDir, cleanPath).canonicalFile
            val canonicalRoot = rootDir.canonicalFile
            if (!targetFile.path.startsWith(canonicalRoot.path + File.separator) &&
                targetFile.path != canonicalRoot.path
            ) {
                return null
            }
            if (!targetFile.exists() || !targetFile.isFile) {
                return null
            }
            val mimeType = guessMimeType(targetFile.name)
            return runCatching {
                val headers = mapOf(
                    "Access-Control-Allow-Origin" to "*",
                    "Cross-Origin-Resource-Policy" to "cross-origin"
                )
                WebResourceResponse(
                    mimeType,
                    if (mimeType.startsWith("text/") || mimeType == "application/javascript") "UTF-8" else null,
                    200,
                    "OK",
                    headers,
                    FileInputStream(targetFile)
                )
            }.getOrNull()
        }
    }

    private fun guessMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "html", "htm" -> "text/html"
            "js", "mjs" -> "application/javascript"
            "css" -> "text/css"
            "json" -> "application/json"
            "wasm" -> "application/wasm"
            "data" -> "application/octet-stream"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "gif" -> "image/gif"
            "svg" -> "image/svg+xml"
            "webp" -> "image/webp"
            "mp3" -> "audio/mpeg"
            "ogg" -> "audio/ogg"
            "wav" -> "audio/wav"
            "swf" -> "application/x-shockwave-flash"
            "zip", "jsdos" -> "application/zip"
            "woff" -> "font/woff"
            "woff2" -> "font/woff2"
            "ttf" -> "font/ttf"
            else -> URLConnection.guessContentTypeFromName(fileName) ?: "application/octet-stream"
        }
    }
}
