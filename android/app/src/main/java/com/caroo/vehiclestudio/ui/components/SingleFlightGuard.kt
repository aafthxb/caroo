package com.caroo.vehiclestudio.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * Prevents duplicate navigation or action triggers caused by rapid double-taps.
 * Allows at most one invocation per [cooldownMs] window.
 */
class SingleFlightGuard(
    private val cooldownMs: Long = DEFAULT_COOLDOWN_MS,
    private val nowMs: () -> Long = { System.currentTimeMillis() }
) {
    private var lastAcceptedMs: Long = Long.MIN_VALUE

    fun tryAcquire(): Boolean {
        val now = nowMs()
        if (lastAcceptedMs != Long.MIN_VALUE && (now - lastAcceptedMs) < cooldownMs) {
            return false
        }
        lastAcceptedMs = now
        return true
    }

    inline fun run(action: () -> Unit): Boolean {
        if (!tryAcquire()) return false
        action()
        return true
    }

    fun reset() {
        lastAcceptedMs = Long.MIN_VALUE
    }

    companion object {
        const val DEFAULT_COOLDOWN_MS = 500L
    }
}

@Composable
fun rememberSingleFlightGuard(
    cooldownMs: Long = SingleFlightGuard.DEFAULT_COOLDOWN_MS
): SingleFlightGuard = remember(cooldownMs) { SingleFlightGuard(cooldownMs = cooldownMs) }
