package com.eryzee.ruviia.core

import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport
import kotlin.js.JsName

/** Permukaan API untuk web (`web/`). Nama di JavaScript: `appVersion`. */
@OptIn(ExperimentalJsExport::class)
@JsExport
@JsName("appVersion")
fun appVersionForJs(): String = appVersion()
