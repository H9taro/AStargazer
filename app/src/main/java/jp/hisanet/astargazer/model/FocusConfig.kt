package jp.hisanet.astargazer.model

data class FocusCandidate(
    val distance: Float,
    val score: Double
)

sealed class FocusSweepState {
    object Idle : FocusSweepState()
    data class SearchingCoarse(val currentStep: Int, val totalSteps: Int, val distance: Float, val score: Double) : FocusSweepState()
    data class SearchingFine(val currentStep: Int, val totalSteps: Int, val distance: Float, val score: Double) : FocusSweepState()
    data class Completed(val bestDistance: Float, val bestScore: Double) : FocusSweepState()
    data class Error(val message: String) : FocusSweepState()
}
