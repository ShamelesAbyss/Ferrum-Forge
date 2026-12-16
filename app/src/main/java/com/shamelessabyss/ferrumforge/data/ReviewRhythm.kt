package com.shamelessabyss.ferrumforge.data

private const val DAY = 86_400_000L
private val reviewDays = longArrayOf(1, 3, 7, 14, 30)
private val lessonKey = Regex("[a-z0-9-]{1,100}")

/** Local conceptual review evidence, not proof that a learner wrote working Rust. */
internal data class ReviewRhythm(
    val stage: Int,
    val checkedAtMillis: Long,
    val dueAtMillis: Long
) {
    fun isDue(atMillis: Long): Boolean = dueAtMillis <= atMillis

    companion object {
        fun record(previous: ReviewRhythm?, correct: Boolean, atMillis: Long): ReviewRhythm? {
            if (atMillis <= 0 || (previous != null && atMillis <= previous.checkedAtMillis)) return previous
            if (!correct) return ReviewRhythm(0, atMillis, atMillis)
            // Practicing early is allowed, but repeating an answer back-to-back
            // is not a demonstration that it was retained across a review interval.
            if (previous != null && !previous.isDue(atMillis)) return previous
            val stage = ((previous?.stage ?: 0) + 1).coerceAtMost(reviewDays.size)
            val delay = reviewDays[stage - 1] * DAY
            val due = if (atMillis > Long.MAX_VALUE - delay) Long.MAX_VALUE else atMillis + delay
            return ReviewRhythm(stage, atMillis, due)
        }

        private fun unpack(raw: String): Pair<String, ReviewRhythm>? {
            val fields = raw.split(':', limit = 5)
            if (fields.size != 4 || !lessonKey.matches(fields[0])) return null
            val stage = fields[1].toIntOrNull()?.takeIf { it in 0..reviewDays.size } ?: return null
            val checked = fields[2].toLongOrNull()?.takeIf { it > 0 } ?: return null
            val due = fields[3].toLongOrNull()?.takeIf { it >= checked } ?: return null
            if ((stage == 0) != (due == checked)) return null
            return fields[0] to ReviewRhythm(stage, checked, due)
        }

        fun unpackAll(raw: Set<String>): Map<String, ReviewRhythm> {
            val result = mutableMapOf<String, ReviewRhythm>()
            for ((id, candidate) in raw.mapNotNull(::unpack)) {
                val current = result[id]
                // In case of conflicting records, prefer newest evidence, then earlier review.
                if (current == null || candidate.checkedAtMillis > current.checkedAtMillis ||
                    candidate.checkedAtMillis == current.checkedAtMillis &&
                    candidate.dueAtMillis < current.dueAtMillis
                ) {
                    result[id] = candidate
                }
            }
            return result
        }

        fun recordInSet(raw: Set<String>, lessonId: String, correct: Boolean, atMillis: Long): Set<String> {
            if (!lessonKey.matches(lessonId)) return raw
            val previous = unpackAll(raw)[lessonId]
            val next = record(previous, correct, atMillis)
            if (next == null || next == previous) return raw
            return raw.filterNotTo(mutableSetOf()) { it.substringBefore(':') == lessonId }
                .apply { add("$lessonId:${next.stage}:${next.checkedAtMillis}:${next.dueAtMillis}") }
        }
    }
}
