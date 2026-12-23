package io.github.sunken1110.tandemplanner.ui.theme

import android.app.UiModeManager
import android.content.Context
import androidx.core.content.edit

private const val PREFS = "theme"
private const val KEY_CHOICE = "choice"

/**
 * The app's light/dark setting. It is kept on this phone only, so each member
 * picks their own. Widgets don't use it: they follow the phone.
 *
 * Android itself applies the choice to the whole app and remembers it
 * ([UiModeManager.setApplicationNightMode]), so `isSystemInDarkTheme()` follows
 * it everywhere. It can't be read back though, so a copy is saved to show which
 * one is selected.
 */
enum class ThemeChoice(private val nightMode: Int) {
    /** Follow the phone. For a single app, AUTO means "no choice of its own", not a schedule. */
    SYSTEM(UiModeManager.MODE_NIGHT_AUTO),
    LIGHT(UiModeManager.MODE_NIGHT_NO),
    DARK(UiModeManager.MODE_NIGHT_YES);

    /** Switches the app to this choice at once, and keeps it for the next launches. */
    fun apply(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putString(KEY_CHOICE, name) }
        context.getSystemService(UiModeManager::class.java).setApplicationNightMode(nightMode)
    }

    companion object {
        fun current(context: Context): ThemeChoice {
            val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CHOICE, null)
            return entries.firstOrNull { it.name == saved } ?: SYSTEM
        }
    }
}

/**
 * Whether the phone (not this app) is in dark mode, for previews of what the home
 * screen draws. [appDark] is what the app shows now.
 *
 * With 라이트 or 다크 chosen, the app only sees its own mode, so the phone's setting
 * is asked for. When that runs on a schedule, Android doesn't tell an app which
 * side it is on right now; [appDark] is the fallback then. Dark mode forced by the
 * battery saver isn't seen either.
 */
fun isPhoneDark(context: Context, appDark: Boolean): Boolean {
    if (ThemeChoice.current(context) == ThemeChoice.SYSTEM) return appDark
    return when (context.getSystemService(UiModeManager::class.java).nightMode) {
        UiModeManager.MODE_NIGHT_YES -> true
        UiModeManager.MODE_NIGHT_NO -> false
        else -> appDark
    }
}
