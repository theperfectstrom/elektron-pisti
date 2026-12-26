package com.elektron.pisti

enum class Screen { HOME, GAME, SETTINGS, ABOUT }

/**
 * Geri tuşunun gideceği ekran; null ise uygulama kapanır (ana menüdeyken).
 * Ayarlar, açıldığı yere (ana menü ya da oyun) döner.
 */
fun backTarget(screen: Screen, settingsOpenedFrom: Screen): Screen? = when (screen) {
    Screen.HOME -> null
    Screen.GAME, Screen.ABOUT -> Screen.HOME
    Screen.SETTINGS -> settingsOpenedFrom
}
