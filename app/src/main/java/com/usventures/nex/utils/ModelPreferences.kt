package com.usventures.nex.utils

import android.content.Context
import android.content.SharedPreferences

object ModelPreferences {
    private const val PREFS_NAME = "nex_preferences"
    private const val KEY_SELECTED_MODEL = "selected_ai_model"
    
    const val MODEL_NEX = "nex"
    const val MODEL_GOOGLE = "google"
    
    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    
    fun getSelectedModel(context: Context): String {
        return getPrefs(context).getString(KEY_SELECTED_MODEL, MODEL_NEX) ?: MODEL_NEX
    }
    
    fun setSelectedModel(context: Context, model: String) {
        getPrefs(context).edit().putString(KEY_SELECTED_MODEL, model).apply()
    }
    
    fun getModelDisplayName(model: String): String {
        return when(model) {
            MODEL_NEX -> "NEX AI"
            MODEL_GOOGLE -> "Google AI"
            else -> "NEX AI"
        }
    }
}
