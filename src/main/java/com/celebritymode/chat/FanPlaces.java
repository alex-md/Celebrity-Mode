package com.celebritymode.chat;

import net.runelite.api.coords.WorldPoint;

/** Broad surface-region labels, deliberately silent in instances and on other floors. */
final class FanPlaces {
    private FanPlaces() {}

    static String at(WorldPoint point) {
        if (point == null || point.getPlane() != 0) return "";
        switch (point.getRegionID()) {
            case 12850: return "Lumbridge";
            case 12598: return "the Grand Exchange";
            case 12597: case 12853: case 12854: return "Varrock";
            case 11828: case 12084: return "Falador";
            case 12342: return "Edgeville";
            case 12338: return "Draynor";
            case 11061: return "Catherby";
            case 10806: return "Seers' Village";
            case 10291: case 10547: return "East Ardougne";
            case 9779: case 10035: return "West Ardougne";
            default: return "";
        }
    }
}
