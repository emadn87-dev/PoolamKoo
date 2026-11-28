package com.poolamko.app.ui.navigation

object Routes {
    const val DASHBOARD = "dashboard"
    const val HISTORY = "history"
    const val REPORTS = "reports"
    const val CATEGORIES = "categories"
    const val CARDS = "cards"
    const val SETTINGS = "settings"
    const val ADD_EDIT = "add_edit?transactionId={transactionId}"

    fun addEdit(transactionId: Long? = null): String =
        if (transactionId == null) "add_edit" else "add_edit?transactionId=$transactionId"
}