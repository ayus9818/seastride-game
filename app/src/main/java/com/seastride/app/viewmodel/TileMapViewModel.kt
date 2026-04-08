/**
 * TileMapViewModel
 *
 * Streams map tiles from the course server and exposes a MapState
 * for MapCompose.
 *  - Tile streaming
 *  - Map state for the map screen
 *  - Rotation enabled
 */

package com.seastride.app.viewmodel

import androidx.lifecycle.ViewModel
import ovh.plrapps.mapcompose.core.TileStreamProvider
import ovh.plrapps.mapcompose.ui.state.MapState
import ovh.plrapps.mapcompose.api.addLayer
import ovh.plrapps.mapcompose.api.enableRotation
import java.io.BufferedInputStream
import java.net.HttpURLConnection
import java.net.URL

class TileMapViewModel : ViewModel() {

    // Tile pyramid config from the course server
    private val maxLevel = 5          // zoom levels (0..5)
    private val fullSize = 8192       // full map size in pixels (width & height)

    /**
     * Streams tile PNGs over HTTP with timeouts and proper disconnect.
     * Example URL: http://10.239.120.80/tiles/3/4/5.png
     */
    val tileStreamProvider = TileStreamProvider { row, col, zoom ->
        var conn: HttpURLConnection? = null
        try {
            val url = URL("http://10.239.120.80/tiles/$zoom/$col/$row.png")
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 5_000
                readTimeout = 5_000
            }
            conn.connect()
            val bytes = BufferedInputStream(conn.inputStream).use { it.readBytes() }
            bytes.inputStream().buffered()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * MapCompose state: tile layer + rotation.
     * We don't call scroll()/scale() here because the extension functions
     * aren't available in  MapCompose version (they caused errors).
     * The default initial position & zoom are fine for now.
     */
    val state: MapState = MapState(
        levelCount = maxLevel + 1,
        fullWidth = fullSize,
        fullHeight = fullSize,
        workerCount = 8      // parallel tile fetchers
    ).apply {
        addLayer(tileStreamProvider)
        enableRotation()
    }
}
