
package com.example.smartdiggingbot

class MotionAnalyzer {

    data class MotionResult(
        val changedCells: Int,
        val totalCells: Int,
        val motionPercent: Int
    )

    private var previousSamples: IntArray? = null

    fun analyze(
        currentSamples: IntArray,
        threshold: Int = 25
    ): MotionResult {

        val previous = previousSamples

        if (previous == null ||
            previous.size != currentSamples.size
        ) {
            previousSamples = currentSamples.copyOf()

            return MotionResult(
                changedCells = 0,
                totalCells = currentSamples.size,
                motionPercent = 0
            )
        }

        var changed = 0

        for (i in currentSamples.indices) {

            val difference = kotlin.math.abs(
                currentSamples[i] - previous[i]
            )

            if (difference >= threshold) {
                changed++
            }
        }

        previousSamples = currentSamples.copyOf()

        val total = currentSamples.size

        val percentage =
            if (total > 0) {
                (changed * 100) / total
            } else {
                0
            }

        return MotionResult(
            changedCells = changed,
            totalCells = total,
            motionPercent = percentage
        )
    }

    fun reset() {
        previousSamples = null
    }
}
