package com.m1racle.reader.core.model

/** Uniform physical page gestures across fixed and reflowable documents. */
object ReaderPagePolicy {
    const val SnapFraction = 0.33f
    private const val EdgeFraction = 0.28f

    fun direction(x: Float, width: Float): Int = when {
        width <= 0f || !width.isFinite() || !x.isFinite() -> 0
        x < width * EdgeFraction -> -1
        x > width * (1f - EdgeFraction) -> 1
        else -> 0
    }
}
