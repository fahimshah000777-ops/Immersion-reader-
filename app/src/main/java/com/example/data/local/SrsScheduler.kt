package com.example.data.local

import com.example.data.model.SrsGrade
import kotlin.math.max
import kotlin.math.roundToInt

object SrsScheduler {
  private const val ONE_MINUTE_MS = 60_000L
  private const val TEN_MINUTES_MS = 10 * ONE_MINUTE_MS
  private const val ONE_DAY_MS = 86_400_000L

  data class ScheduleResult(
    val nextEaseFactor: Double,
    val nextIntervalDays: Int,
    val nextRepetitions: Int,
    val nextDueAtEpochMs: Long,
    val previewLabel: String,
  )

  fun schedule(card: SrsCardEntity, grade: SrsGrade, nowMs: Long = System.currentTimeMillis()): ScheduleResult {
    var ease = card.easeFactor
    var reps = card.repetitions
    var intervalDays = card.intervalDays

    val q = grade.quality
    ease = max(1.3, ease + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02)))

    return when (grade) {
      SrsGrade.AGAIN -> {
        ScheduleResult(
          nextEaseFactor = ease,
          nextIntervalDays = 0,
          nextRepetitions = 0,
          nextDueAtEpochMs = nowMs + TEN_MINUTES_MS,
          previewLabel = "10m",
        )
      }
      SrsGrade.HARD -> {
        val nextDays = if (reps == 0) 1 else max(1, (intervalDays * 1.2).roundToInt())
        ScheduleResult(
          nextEaseFactor = ease,
          nextIntervalDays = nextDays,
          nextRepetitions = reps + 1,
          nextDueAtEpochMs = nowMs + nextDays * ONE_DAY_MS,
          previewLabel = "${nextDays}d",
        )
      }
      SrsGrade.GOOD -> {
        val nextDays = when (reps) {
          0 -> 1
          1 -> 4
          else -> max(2, (intervalDays * ease).roundToInt())
        }
        ScheduleResult(
          nextEaseFactor = ease,
          nextIntervalDays = nextDays,
          nextRepetitions = reps + 1,
          nextDueAtEpochMs = nowMs + nextDays * ONE_DAY_MS,
          previewLabel = "${nextDays}d",
        )
      }
      SrsGrade.EASY -> {
        val nextDays = when (reps) {
          0 -> 4
          1 -> 7
          else -> max(4, (intervalDays * ease * 1.3).roundToInt())
        }
        ScheduleResult(
          nextEaseFactor = ease,
          nextIntervalDays = nextDays,
          nextRepetitions = reps + 1,
          nextDueAtEpochMs = nowMs + nextDays * ONE_DAY_MS,
          previewLabel = "${nextDays}d",
        )
      }
    }
  }
}
