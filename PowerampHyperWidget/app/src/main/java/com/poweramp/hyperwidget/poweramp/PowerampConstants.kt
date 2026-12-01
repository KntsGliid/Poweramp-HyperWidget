package com.poweramp.hyperwidget.poweramp

object PowerampConstants {
    const val PACKAGE_NAME = "com.maxmpz.audioplayer"
    const val UNLOCK_PACKAGE_NAME = "com.maxmpz.audioplayer.unlock"

    // Poweramp Broadcast Intents
    const val ACTION_TRACK_CHANGED = "com.maxmpz.audioplayer.TRACK_CHANGED"
    const val ACTION_STATUS_CHANGED = "com.maxmpz.audioplayer.STATUS_CHANGED"
    const val ACTION_AA_CHANGED = "com.maxmpz.audioplayer.AA_CHANGED"
    const val ACTION_PLAYING_MODE_CHANGED = "com.maxmpz.audioplayer.PLAYING_MODE_CHANGED"

    // Poweramp Launch / Command Actions
    const val ACTION_SHOW_CURRENT = "com.maxmpz.audioplayer.ACTION_SHOW_CURRENT"
    const val ACTION_API_COMMAND = "com.maxmpz.audioplayer.API_COMMAND"

    // Bundle & Extra Keys (PowerampAPI.Track & Status)
    const val EXTRA_TRACK = "track"
    const val EXTRA_PAUSED = "paused"
    const val EXTRA_STATE = "state"
    const val EXTRA_AA_BITMAP = "aaBitmap"

    const val TRACK_ID = "id"
    const val TRACK_TITLE = "title"
    const val TRACK_ARTIST = "artist"
    const val TRACK_ALBUM = "album"
    const val TRACK_NUMBER = "track_number"
    const val TRACK_POS_IN_LIST = "pos_in_list"
    const val TRACK_LIST_SIZE = "list_size"
    const val TRACK_DURATION = "dur"

    const val AA_CONTENT_URI = "content://com.maxmpz.audioplayer.aa"

    // HyperOS / MIUI Widget Actions & Keys
    const val ACTION_MIUI_APPWIDGET_UPDATE = "miui.appwidget.action.APPWIDGET_UPDATE"
    const val MIUI_ID_CHANGED = "miuiIdChanged"
    const val MIUI_ID_CHANGED_COMPLETE = "miuiIdChangedComplete"
    const val MIUI_OLD_IDS = "miuiOldIds"
    const val MIUI_NEW_IDS = "miuiNewIds"
    const val MIUI_EDIT_URI = "miuiEditUri"
}
