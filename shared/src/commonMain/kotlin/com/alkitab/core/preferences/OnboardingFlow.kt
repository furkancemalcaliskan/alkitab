package com.alkitab.core.preferences

enum class OnboardingStep(val id: String) {
    Language("language"),
    Theme("theme"),
    Translations("translations"),
    Tafsir("tafsir"),
}

object OnboardingFlow {
    const val REQUIRED_KEY = "app.action.onboarding_required"

    fun steps(includeResources: Boolean): List<OnboardingStep> =
        if (includeResources) OnboardingStep.entries
        else listOf(OnboardingStep.Language, OnboardingStep.Theme)
}
