package com.folio.app.ui.motion

import android.view.HapticFeedbackConstants
import android.view.View

object FolioHaptics {

    @Volatile
    var enabled: Boolean = true

    fun tap(view: View) {
        if (enabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun confirm(view: View) {
        if (enabled) view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
    }

    fun expand(view: View) {
        if (enabled) view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
    }

    fun warning(view: View) {
        if (enabled) view.performHapticFeedback(HapticFeedbackConstants.REJECT)
    }
}
