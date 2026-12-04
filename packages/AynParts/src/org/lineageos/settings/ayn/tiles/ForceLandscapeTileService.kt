package org.lineageos.settings.ayn.tiles

import android.os.RemoteException
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.util.Log
import android.view.WindowManagerGlobal

class ForceLandscapeTileService : TileService() {

    private var forceLandscape: Boolean
        get() = Settings.Secure.getInt(contentResolver, KEY_FORCE_LANDSCAPE, 0) == 1
        set(value) {
            Settings.Secure.putInt(contentResolver, KEY_FORCE_LANDSCAPE, if (value) 1 else 0)
        }

    override fun onStartListening() = refreshTile()

    override fun onClick() {
        forceLandscape = !forceLandscape
        refreshTile()

        try {
            WindowManagerGlobal.getWindowManagerService()?.updateRotation(true, false)
        } catch (e: RemoteException) {
            Log.e(TAG, "Failed to update rotation", e)
        }
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        tile.state = if (forceLandscape) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    private companion object {
        const val TAG = "ForceLandscapeTile"
        const val KEY_FORCE_LANDSCAPE = "force_landscape_mode"
    }
}
