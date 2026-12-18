package com.example.feature.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.OpenableColumns
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

enum class AlarmAudioSourceType(val key: String, val label: String) {
    SYSTEM("SYSTEM", "Tono del sistema"),
    RECORDED("RECORDED", "Nota de voz grabada"),
    IMPORTED("IMPORTED", "Audio / canción del teléfono");

    companion object {
        fun fromKey(raw: String?): AlarmAudioSourceType =
            entries.firstOrNull { it.key == raw } ?: SYSTEM
    }
}

data class ImportedAudioInfo(
    val internalFilePath: String,
    val displayName: String
)

@Singleton
class AlarmAudioManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var mediaRecorder: MediaRecorder? = null
    private var activeRecordingFile: File? = null
    private var mediaPlayer: MediaPlayer? = null
    private var isPlayingSound = false

    private fun alarmsDir(): File {
        val dir = File(context.filesDir, "alarms")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun startVoiceRecording(alarmId: String): Result<File> {
        stopVoiceRecording()
        return runCatching {
            val outFile = File(alarmsDir(), "voice_${alarmId}_${System.currentTimeMillis()}.m4a")
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            activeRecordingFile = outFile
            outFile
        }
    }

    fun stopVoiceRecording(): Result<File> {
        val recorder = mediaRecorder
        val file = activeRecordingFile
        mediaRecorder = null
        activeRecordingFile = null
        if (recorder == null || file == null) {
            return Result.failure(IllegalStateException("No hay grabación activa."))
        }
        return runCatching {
            runCatching { recorder.stop() }
            recorder.release()
            check(file.exists() && file.length() > 0L) {
                "El audio grabado está vacío. Intenta hablar más cerca del micrófono."
            }
            file
        }
    }

    fun importAudioFromUri(uri: Uri, alarmId: String): Result<ImportedAudioInfo> {
        return runCatching {
            val displayName = resolveDisplayName(uri) ?: "Audio personalizado"
            val ext = displayName.substringAfterLast('.', "").take(6).ifBlank { "mp3" }
            val outFile = File(alarmsDir(), "import_${alarmId}_${System.currentTimeMillis()}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            } ?: error("No se pudo abrir el archivo de audio seleccionado.")
            check(outFile.exists() && outFile.length() > 0L) {
                "El archivo copiado está vacío."
            }
            ImportedAudioInfo(
                internalFilePath = outFile.absolutePath,
                displayName = displayName
            )
        }
    }

    fun playAlarmLoop(
        audioSourceType: String,
        audioUriOrPath: String?,
        intenseVibration: Boolean
    ) {
        stopAlarmLoop()
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        val sourceType = AlarmAudioSourceType.fromKey(audioSourceType)
        val started = runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(attributes)
                isLooping = true
                when (sourceType) {
                    AlarmAudioSourceType.RECORDED,
                    AlarmAudioSourceType.IMPORTED -> {
                        val file = audioUriOrPath?.let { File(it) }
                        if (file != null && file.exists() && file.length() > 0L) {
                            setDataSource(file.absolutePath)
                        } else {
                            setDataSource(context, defaultSystemAlarmUri())
                        }
                    }
                    AlarmAudioSourceType.SYSTEM -> {
                        val uri = audioUriOrPath?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
                            ?: defaultSystemAlarmUri()
                        setDataSource(context, uri)
                    }
                }
                prepare()
                start()
            }
            mediaPlayer = player
            isPlayingSound = true
        }.isSuccess

        if (!started) {
            runCatching {
                mediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(attributes)
                    isLooping = true
                    setDataSource(context, defaultSystemAlarmUri())
                    prepare()
                    start()
                }
                isPlayingSound = true
            }
        }

        startVibration(intenseVibration)
    }

    fun previewAudio(audioSourceType: String, audioUriOrPath: String?) {
        stopAlarmLoop()
        playAlarmLoop(audioSourceType, audioUriOrPath, intenseVibration = false)
    }

    fun stopAlarmLoop() {
        isPlayingSound = false
        runCatching {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                reset()
                release()
            }
        }
        mediaPlayer = null
        stopVibration()
    }

    fun isPlaying(): Boolean = isPlayingSound

    private fun startVibration(intense: Boolean) {
        val pattern = if (intense) {
            longArrayOf(0L, 450L, 180L, 450L, 220L)
        } else {
            longArrayOf(0L, 350L, 650L)
        }
        runCatching {
            val vibrator = getVibrator()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        }
    }

    private fun stopVibration() {
        runCatching { getVibrator()?.cancel() }
    }

    private fun getVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun defaultSystemAlarmUri(): Uri {
        return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
    }
}
