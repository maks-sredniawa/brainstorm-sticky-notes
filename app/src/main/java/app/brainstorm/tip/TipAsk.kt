package app.brainstorm.tip

import java.time.Duration
import java.time.Instant

const val TIP_ASK_AFTER_NOTES = 30

val TIP_ASK_AFTER: Duration = Duration.ofDays(30)

/**
 * Whether the Board should mention the tip: once, to someone who already uses the app (ADR-0007).
 * [notes] counts the Notes on the device, across every Board. [installedAt] is `firstInstallTime`,
 * which a restore does not carry, so a restored install waits its own month.
 */
fun tipAskDue(
    asked: Boolean,
    notes: Int,
    installedAt: Instant,
    now: Instant,
): Boolean =
    !asked &&
        notes >= TIP_ASK_AFTER_NOTES &&
        Duration.between(installedAt, now) >= TIP_ASK_AFTER
