package com.example.player

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer

/**
 * Real-time stereo-to-mono AudioProcessor attached to ExoPlayer's AudioSink.
 * When [monoEnabled] is true and input is 2-channel 16-bit PCM, averages Left and Right
 * samples into both channels cleanly without modifying channel count or restarting AudioTrack.
 */
@UnstableApi
class MonoMixAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var monoEnabled: Boolean = false

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        return if (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT && inputAudioFormat.channelCount == 2) {
            inputAudioFormat
        } else {
            AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return

        val output = replaceOutputBuffer(remaining)
        if (!monoEnabled) {
            output.put(inputBuffer)
            output.flip()
            return
        }

        val frameCount = remaining / 4
        for (i in 0 until frameCount) {
            val left = inputBuffer.short.toInt()
            val right = inputBuffer.short.toInt()
            val mono = ((left + right) / 2).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            output.putShort(mono)
            output.putShort(mono)
        }
        // Copy any trailing bytes safely if buffer wasn't 4-byte aligned
        while (inputBuffer.hasRemaining()) {
            output.put(inputBuffer.get())
        }
        output.flip()
    }
}
