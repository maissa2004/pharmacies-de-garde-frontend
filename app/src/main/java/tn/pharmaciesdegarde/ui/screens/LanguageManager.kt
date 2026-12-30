package tn.pharmaciesdegarde.ui

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import java.util.Locale

object LanguageManager {
    private fun prefs(context: Context) = context.getSharedPreferences("langue", Context.MODE_PRIVATE)

    // À appeler dans attachBaseContext : applique la langue et le sens (RTL en arabe)
    fun appliquer(context: Context): Context {
        val code = prefs(context).getString("code", null) ?: return context
        val locale = Locale(code)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return context.createConfigurationContext(config)
    }

    fun changer(activity: Activity, code: String) {
        prefs(activity).edit().putString("code", code).apply()
        activity.recreate()
    }

    fun reinitialiser(context: Context) {
        val current = prefs(context).getString("code", "fr")
        prefs(context).edit().putString("code", "fr").apply()
        if (current != "fr") {
            (context as? Activity)?.recreate()
        }
    }
}