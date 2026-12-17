package com.linkvault.domain.tracker

/** Schedules periodic background update checks. Safe to call repeatedly. */
interface UpdateCheckScheduler {
    fun schedulePeriodic()
}
