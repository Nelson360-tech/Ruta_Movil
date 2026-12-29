package com.example.rutamovil.ui.controllers

import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.MapTileIndex

class CartoTileSource(
    private val apiKey: String
) : XYTileSource(
    "CartoVoyagerKey",
    0, 19, 256, ".png",
    arrayOf(
        "https://basemaps.cartocdn.com/rastertiles/voyager/"
    )
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val zoom = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        val base = "https://basemaps.cartocdn.com/rastertiles/voyager/$zoom/$x/$y.png"
        return "$base?key=$apiKey"
    }
}