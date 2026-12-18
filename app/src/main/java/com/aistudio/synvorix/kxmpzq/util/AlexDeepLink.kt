package com.aistudio.synvorix.kxmpzq.util

import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AlexDeepLinkTarget(
    val navTab: Int = -1,
    val homeMode: Int = -1,
    val ccTab: Int = -1,
    val ccApiOptionId: String = "",
    val earnSection: Int = -1,
    val nonce: Long = System.nanoTime()
)

object AlexDeepLinkBus {
    const val EXTRA_NAV_TAB = "alex_extra_nav_tab"
    const val EXTRA_HOME_MODE = "alex_extra_home_mode"
    const val EXTRA_CC_TAB = "alex_extra_cc_tab"
    const val EXTRA_CC_API_OPTION_ID = "alex_extra_cc_api_option_id"
    const val EXTRA_EARN_SECTION = "alex_extra_earn_section"

    private val _pendingTarget = MutableStateFlow<AlexDeepLinkTarget?>(null)
    val pendingTarget: StateFlow<AlexDeepLinkTarget?> = _pendingTarget.asStateFlow()

    fun publishFromIntent(intent: Intent?) {
        if (intent == null) return
        val navTab = intent.getIntExtra(EXTRA_NAV_TAB, -1)
        val homeMode = intent.getIntExtra(EXTRA_HOME_MODE, -1)
        val ccTab = intent.getIntExtra(EXTRA_CC_TAB, -1)
        val ccApiOptionId = intent.getStringExtra(EXTRA_CC_API_OPTION_ID).orEmpty()
        val earnSection = intent.getIntExtra(EXTRA_EARN_SECTION, -1)

        if (navTab >= 0 || homeMode >= 0 || ccTab >= 0 || earnSection >= 0 || ccApiOptionId.isNotBlank()) {
            _pendingTarget.value = AlexDeepLinkTarget(
                navTab = navTab,
                homeMode = homeMode,
                ccTab = ccTab,
                ccApiOptionId = ccApiOptionId,
                earnSection = earnSection,
                nonce = System.nanoTime()
            )
        }
    }

    fun consume() {
        _pendingTarget.value = null
    }
}
