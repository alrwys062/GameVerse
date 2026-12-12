package com.example.ui.player

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.PixelCopy
import android.view.Surface
import android.webkit.WebView
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume

data class CaptureResult(
    val uri: Uri,
    val fileName: String
)

object MediaCaptureHelper {

    suspend fun captureWebViewScreenshot(
        activity: Activity?,
        webView: WebView?,
        title: String
    ): Result<CaptureResult> = withContext(Dispatchers.Main) {
        runCatching {
            val act = activity ?: error("Activity unavailable")
            val wv = webView ?: error("WebView unavailable")
            if (wv.width <= 0 || wv.height <= 0) error("View not laid out")

            val bitmap = Bitmap.createBitmap(wv.width, wv.height, Bitmap.Config.ARGB_8888)
            val loc = IntArray(2)
            wv.getLocationInWindow(loc)
            val rect = Rect(loc[0], loc[1], loc[0] + wv.width, loc[1] + wv.height)

            val copied = suspendCancellableCoroutine { cont ->
                PixelCopy.request(
                    act.window,
                    rect,
                    bitmap,
                    { resultCode ->
                        if (cont.isActive) cont.resume(resultCode == PixelCopy.SUCCESS)
                    },
                    Handler(Looper.getMainLooper())
                )
            }

            if (!copied) {
                val canvas = Canvas(bitmap)
                wv.draw(canvas)
            }

            val safeName = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "game" }
            val fileName = "${safeName}_${System.currentTimeMillis()}.png"

            withContext(Dispatchers.IO) {
                val capturesDir = File(act.filesDir, "captures").apply { mkdirs() }
                val outFile = File(capturesDir, fileName)
                FileOutputStream(outFile).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
                }

                // Also publish to MediaStore on Android 10+ (zero permissions needed)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    runCatching {
                        val values = ContentValues().apply {
                            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/GameVerse")
                        }
                        val resolver = act.contentResolver
                        resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)?.let { mediaUri ->
                            resolver.openOutputStream(mediaUri)?.use { os ->
                                outFile.inputStream().use { it.copyTo(os) }
                            }
                        }
                    }
                }

                bitmap.recycle()
                val providerUri = FileProvider.getUriForFile(act, "${act.packageName}.fileprovider", outFile)
                CaptureResult(uri = providerUri, fileName = fileName)
            }
        }
    }
}

class WebViewScreenRecorder(private val context: Context) {

    private var mediaRecorder: MediaRecorder? = null
    private var inputSurface: Surface? = null
    private var recordingJob: Job? = null
    private var outputFile: File? = null
    private var isRecording = false

    fun active(): Boolean = isRecording

    fun start(
        activity: Activity?,
        webView: WebView?,
        title: String,
        scope: CoroutineScope,
        onError: (String) -> Unit
    ): Boolean {
        if (isRecording) return false
        val act = activity ?: return false
        val wv = webView ?: return false
        if (wv.width < 16 || wv.height < 16) return false

        return runCatching {
            val recDir = File(context.filesDir, "recordings").apply { mkdirs() }
            val safeName = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "gameplay" }
            val file = File(recDir, "${safeName}_${System.currentTimeMillis()}.mp4")
            outputFile = file

            // Align dimensions to even integers as required by H.264 encoder
            val width = ((wv.width.coerceAtMost(1280)) / 2) * 2
            val height = ((wv.height.coerceAtMost(1280)) / 2) * 2

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder.apply {
                setVideoSource(MediaRecorder.VideoSource.SURFACE)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setOutputFile(file.absolutePath)
                setVideoEncoder(MediaRecorder.VideoEncoder.H264)
                setVideoEncodingBitRate(2_500_000)
                setVideoFrameRate(18)
                setVideoSize(width, height)
                prepare()
            }

            val surface = recorder.surface
            recorder.start()

            mediaRecorder = recorder
            inputSurface = surface
            isRecording = true

            val frameBitmap = Bitmap.createBitmap(wv.width, wv.height, Bitmap.Config.ARGB_8888)
            val destRect = Rect(0, 0, width, height)
            val srcRect = Rect()
            val loc = IntArray(2)
            val handler = Handler(Looper.getMainLooper())

            recordingJob = scope.launch(Dispatchers.Main) {
                try {
                    while (isActive && isRecording) {
                        wv.getLocationInWindow(loc)
                        srcRect.set(loc[0], loc[1], loc[0] + wv.width, loc[1] + wv.height)
                        val ok = suspendCancellableCoroutine { cont ->
                            runCatching {
                                PixelCopy.request(
                                    act.window,
                                    srcRect,
                                    frameBitmap,
                                    { code -> if (cont.isActive) cont.resume(code == PixelCopy.SUCCESS) },
                                    handler
                                )
                            }.onFailure {
                                if (cont.isActive) cont.resume(false)
                            }
                        }
                        if (ok) {
                            runCatching {
                                val canvas = surface.lockCanvas(null)
                                canvas.drawBitmap(frameBitmap, null, destRect, null)
                                surface.unlockCanvasAndPost(canvas)
                            }
                        }
                        delay(55L)
                    }
                } finally {
                    frameBitmap.recycle()
                }
            }
            true
        }.getOrElse { err ->
            cleanupRecorderOnly()
            onError(err.localizedMessage ?: "Recording start failed")
            false
        }
    }

    suspend fun stop(): CaptureResult? = withContext(Dispatchers.IO) {
        if (!isRecording) return@withContext null
        isRecording = false
        recordingJob?.cancel()
        recordingJob = null
        cleanupRecorderOnly()

        val file = outputFile ?: return@withContext null
        if (!file.exists() || file.length() == 0L) return@withContext null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, file.name)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/GameVerse")
                }
                context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)?.let { uri ->
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        file.inputStream().use { it.copyTo(out) }
                    }
                }
            }
        }

        val providerUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        CaptureResult(uri = providerUri, fileName = file.name)
    }

    fun release() {
        isRecording = false
        recordingJob?.cancel()
        recordingJob = null
        cleanupRecorderOnly()
    }

    private fun cleanupRecorderOnly() {
        runCatching { mediaRecorder?.stop() }
        runCatching { mediaRecorder?.release() }
        runCatching { inputSurface?.release() }
        mediaRecorder = null
        inputSurface = null
    }
}
