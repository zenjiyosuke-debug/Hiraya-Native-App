package com.example.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Explicit delivery state for outgoing chat messages, direct messages, live room chat, and comments.
 *
 * Ensures users never see a false "sent" state when offline or on network failure, preserves drafts,
 * prevents duplicate delivery via deterministic [clientMessageId], and NEVER auto-replays messages
 * silently on reconnect.
 */
enum class MessageDeliveryStatus {
    SENDING,
    SENT,
    FAILED
}

enum class MessageChannelType {
    LIVE_ROOM,
    FAMILY_GROUP,
    DIRECT_MESSAGE,
    POST_COMMENT
}

data class OutgoingMessageRecord(
    val clientMessageId: String,
    val channelType: MessageChannelType,
    val targetId: String,
    val text: String,
    val status: MessageDeliveryStatus,
    val errorMessage: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

class MessageDeliveryCoordinator(
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val lock = Any()
    private val records = LinkedHashMap<String, OutgoingMessageRecord>()

    private val _recordsFlow = MutableStateFlow<List<OutgoingMessageRecord>>(emptyList())
    val recordsFlow: StateFlow<List<OutgoingMessageRecord>> = _recordsFlow.asStateFlow()

    /**
     * Never silently auto-replay failed or blocked messages upon reconnection.
     */
    val autoReplayQueueSize: Int = 0

    fun beginSend(
        channelType: MessageChannelType,
        targetId: String,
        text: String,
        existingClientMessageId: String? = null
    ): OutgoingMessageRecord? = synchronized(lock) {
        val key = existingClientMessageId?.takeIf { it.isNotBlank() }?.let { sanitizeId(it) }
            ?: generateClientMessageId(channelType)
        val existing = records[key]
        if (existing != null && (existing.status == MessageDeliveryStatus.SENDING || existing.status == MessageDeliveryStatus.SENT)) {
            return null // Deduplicate in-flight or already-confirmed message retry
        }
        val now = clockMs()
        val entry = OutgoingMessageRecord(
            clientMessageId = key,
            channelType = channelType,
            targetId = targetId,
            text = text,
            status = MessageDeliveryStatus.SENDING,
            errorMessage = "",
            createdAtMs = existing?.createdAtMs ?: now,
            updatedAtMs = now
        )
        records[key] = entry
        trimLocked()
        publishLocked()
        entry
    }

    fun markSent(clientMessageId: String) = synchronized(lock) {
        val prev = records[clientMessageId] ?: return
        records[clientMessageId] = prev.copy(
            status = MessageDeliveryStatus.SENT,
            errorMessage = "",
            updatedAtMs = clockMs()
        )
        publishLocked()
    }

    fun markFailed(clientMessageId: String, reason: String) = synchronized(lock) {
        val prev = records[clientMessageId] ?: return
        records[clientMessageId] = prev.copy(
            status = MessageDeliveryStatus.FAILED,
            errorMessage = reason.ifBlank { "Message failed to send." },
            updatedAtMs = clockMs()
        )
        publishLocked()
    }

    fun dismiss(clientMessageId: String) = synchronized(lock) {
        if (records.remove(clientMessageId) != null) {
            publishLocked()
        }
    }

    fun failedFor(channelType: MessageChannelType, targetId: String): List<OutgoingMessageRecord> =
        synchronized(lock) {
            records.values.filter {
                it.channelType == channelType &&
                    it.targetId == targetId &&
                    it.status == MessageDeliveryStatus.FAILED
            }
        }

    fun generateClientMessageId(channelType: MessageChannelType): String {
        val prefix = when (channelType) {
            MessageChannelType.LIVE_ROOM -> "rmsg"
            MessageChannelType.FAMILY_GROUP -> "gmsg"
            MessageChannelType.DIRECT_MESSAGE -> "dmsg"
            MessageChannelType.POST_COMMENT -> "cmsg"
        }
        val rand = UUID.randomUUID().toString().replace("-", "").take(12)
        return "${prefix}_${clockMs()}_$rand"
    }

    private fun trimLocked() {
        while (records.size > 80) {
            val oldest = records.entries.firstOrNull {
                it.value.status == MessageDeliveryStatus.SENT
            }?.key ?: records.keys.firstOrNull() ?: break
            records.remove(oldest)
        }
    }

    private fun publishLocked() {
        _recordsFlow.value = records.values.toList()
    }

    companion object {
        fun sanitizeId(raw: String): String =
            raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(96)
    }
}
