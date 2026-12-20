package com.openlauncher.climate.core

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Bundle

/**
 * Read-only: hands this app's newest climate state to the other app built from this
 * project (launcher <-> Climate app), so whichever was listening most recently
 * provides up-to-date values the moment the other one opens. Only exposes what the
 * car reports about its climate; nothing can be changed through it.
 *
 * Authority: "<applicationId>.climatestate", method "get".
 */
class ClimateStateProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        if (method != "get") return null
        val ctx = context ?: return null
        ClimateController.ensureRestored(ctx)
        return ClimateController.current().toBundle()
    }

    override fun query(
        uri: Uri, projection: Array<out String>?, selection: String?,
        selectionArgs: Array<out String>?, sortOrder: String?
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(
        uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?
    ): Int = 0
}
