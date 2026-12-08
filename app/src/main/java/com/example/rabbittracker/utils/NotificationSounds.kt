package com.example.rabbittracker.utils

import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import androidx.annotation.RawRes
import com.example.rabbittracker.R

/** A bundled notification sound. [resourceName] is what gets persisted in DataStore. */
data class NotificationSound(
    val resourceName: String,
    val displayName: String,
    @RawRes val rawResId: Int
)

/**
 * Single source of truth for the notification sounds bundled in res/raw and the
 * "Default" system sound. The audio resource name is also used to build the
 * NotificationChannel id, because Android fixes a channel's sound at creation.
 */
object NotificationSounds {

    const val DEFAULT_RESOURCE_NAME = "default"
    private const val CHANNEL_PREFIX = "rabbit_reminders_"

    val Default = NotificationSound(
        resourceName = DEFAULT_RESOURCE_NAME,
        displayName = "Default",
        rawResId = 0
    )

    val All: List<NotificationSound> = listOf(
        Default,
        NotificationSound("aabe_yarr", "Aabe Yarr", R.raw.aabe_yarr),
        NotificationSound("amongus", "Amongus", R.raw.amongus),
        NotificationSound("bankai", "Bankai", R.raw.bankai),
        NotificationSound("blah_blah_blah", "Blah Blah Blah", R.raw.blah_blah_blah),
        NotificationSound("death_note", "Death Note", R.raw.death_note),
        NotificationSound("estornudo", "Estornudo", R.raw.estornudo),
        NotificationSound("ping_message", "Ping Message", R.raw.ping_message),
        NotificationSound("tuturu", "Tuturu", R.raw.tuturu),
        NotificationSound("dna", "Dna", R.raw.dna)
    )

    fun byResourceName(resourceName: String?): NotificationSound =
        All.firstOrNull { it.resourceName == resourceName } ?: Default

    fun channelIdFor(resourceName: String?): String =
        CHANNEL_PREFIX + byResourceName(resourceName).resourceName

    fun soundUri(context: Context, sound: NotificationSound): Uri =
        if (sound.rawResId == 0) {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        } else {
            Uri.parse("android.resource://${context.packageName}/${sound.rawResId}")
        }
}
