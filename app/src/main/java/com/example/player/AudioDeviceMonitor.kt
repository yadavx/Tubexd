package com.example.player

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

enum class AudioOutputKind {
    SPEAKER,
    BLUETOOTH,
    WIRED_HEADPHONES,
    USB_AUDIO
}

data class ActiveAudioOutput(
    val label: String,
    val kind: AudioOutputKind
)

/**
 * Observes the active Android audio output device (Bluetooth headset, wired headphones, USB, or Speaker).
 */
fun observeActiveAudioOutput(context: Context): Flow<ActiveAudioOutput> = callbackFlow {
    val audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun resolveCurrent(): ActiveAudioOutput {
        val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val bt = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    (it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                        it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER))
        }
        if (bt != null) {
            val name = bt.productName?.toString()?.trim()?.takeIf { it.isNotBlank() } ?: "Bluetooth"
            return ActiveAudioOutput(label = name, kind = AudioOutputKind.BLUETOOTH)
        }
        val wired = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
        }
        if (wired != null) {
            return ActiveAudioOutput(label = "Headphones", kind = AudioOutputKind.WIRED_HEADPHONES)
        }
        val usb = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    it.type == AudioDeviceInfo.TYPE_USB_HEADSET)
        }
        if (usb != null) {
            val name = usb.productName?.toString()?.trim()?.takeIf { it.isNotBlank() } ?: "USB Audio"
            return ActiveAudioOutput(label = name, kind = AudioOutputKind.USB_AUDIO)
        }
        return ActiveAudioOutput(label = "Phone speaker", kind = AudioOutputKind.SPEAKER)
    }

    trySend(resolveCurrent())

    val callback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            trySend(resolveCurrent())
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            trySend(resolveCurrent())
        }
    }
    audioManager.registerAudioDeviceCallback(callback, null)
    awaitClose {
        audioManager.unregisterAudioDeviceCallback(callback)
    }
}

/**
 * Opens Android's native audio output switcher panel (with Bluetooth settings fallback).
 */
fun openSystemAudioOutputSwitcher(context: Context) {
    val candidates = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            add(Intent("android.settings.panel.action.AUDIO_OUTPUT"))
        }
        add(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
        add(Intent(Settings.ACTION_SOUND_SETTINGS))
    }
    for (intent in candidates) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return
        } catch (_: Exception) {
            // Try next fallback
        }
    }
}
