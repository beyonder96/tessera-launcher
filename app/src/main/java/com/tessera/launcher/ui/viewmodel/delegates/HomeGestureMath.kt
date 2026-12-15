package com.tessera.launcher.ui.viewmodel.delegates

import com.tessera.launcher.ui.state.LauncherUiState

internal object HomeGestureMath {
    const val DRAWER_OPEN_PROGRESS_THRESHOLD = 0.18f
    const val DRAWER_FLING_VELOCITY_THRESHOLD_PX = -420f
    const val SWIPE_TRIGGER_THRESHOLD_PX = 55f

    /**
     * Determina se a Tela Inicial está limpa para iniciar um gesto.
     * Nunca depende de valores contínuos de Animatable (drawerProgress / panelProgress),
     * evitando que recomposições no meio do arraste cancelem o PointerInput do usuário.
     */
    fun canStartHomeGesture(
        state: LauncherUiState,
        hasFolderOpen: Boolean,
        hasAppMenuOpen: Boolean,
        hasPopUpWidgetOpen: Boolean
    ): Boolean {
        return !state.isDrawerOpen &&
            !state.isSettingsOpen &&
            !state.isFeedOpen &&
            !state.isSearchExpanded &&
            state.searchQuery.isEmpty() &&
            !hasFolderOpen &&
            !hasAppMenuOpen &&
            !hasPopUpWidgetOpen &&
            !state.shouldShowOnboarding &&
            state.proUpgradeFeatureName == null &&
            !state.isSafeModeRecoveryOpen &&
            !state.isLockGestureSetupDialogOpen &&
            state.notificationGesturePromptAction == null &&
            !state.isNotificationsHubOpen &&
            !state.isPhotoStandByOpen &&
            !state.isCheckoutModalOpen &&
            !state.voiceAssistantState.isOpen
    }

    fun computeDrawerProgress(totalDragY: Float, dragSpanPx: Float): Float {
        if (dragSpanPx <= 0f) return 0f
        return ((-totalDragY) / dragSpanPx).coerceIn(0f, 1f)
    }

    fun shouldOpenDrawerOnRelease(
        currentProgress: Float,
        velocityYPx: Float
    ): Boolean {
        return currentProgress >= DRAWER_OPEN_PROGRESS_THRESHOLD ||
            velocityYPx <= DRAWER_FLING_VELOCITY_THRESHOLD_PX
    }

    fun computeClockFadeAlpha(drawerProgress: Float): Float {
        return (1f - drawerProgress.coerceIn(0f, 1f) * 2.5f).coerceIn(0f, 1f)
    }

    fun computeBackdropBaseAlpha(
        isDrawerActive: Boolean,
        isSearchExpanded: Boolean,
        drawerProgress: Float
    ): Float {
        return when {
            isDrawerActive -> drawerProgress.coerceIn(0f, 1f)
            isSearchExpanded -> 0.38f
            else -> 0f
        }
    }
}
