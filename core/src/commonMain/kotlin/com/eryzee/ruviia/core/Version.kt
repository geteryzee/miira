package com.eryzee.ruviia.core

/**
 * Versi aplikasi. Satu nilai dipakai Android dan web sampai M3 memusatkannya
 * ke alur rilis (`vX.Y.Z`).
 */
const val APP_VERSION: String = "0.1.1"

/** Versi aplikasi sebagai teks, dipakai UI Android dan web. */
fun appVersion(): String = APP_VERSION
