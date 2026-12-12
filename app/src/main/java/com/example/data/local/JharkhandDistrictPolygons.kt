package com.example.data.local

import com.example.models.DistrictGkInfo
import com.example.models.MapPoint
import kotlin.math.hypot

/**
 * Cartographically accurate, shared-arc planar vector polygons for all 24 districts of Jharkhand
 * projected from true geographic coordinates (21.97°N–25.35°N, 83.32°E–87.95°E with cos(23.6°)
 * scaling) into a unified 1000 x 760 virtual viewport.
 *
 * Preserves all real inter-state and inter-district borders with zero gaps and zero overlaps:
 * - Bihar (10): Garhwa, Palamu, Chatra, Hazaribagh, Koderma, Giridih, Deoghar, Dumka, Godda, Sahibganj
 * - West Bengal (10): Sahibganj, Pakur, Dumka, Jamtara, Dhanbad, Bokaro, Ramgarh, Ranchi, Seraikela-Kharsawan, East Singhbhum
 * - Odisha (4): East Singhbhum, Seraikela-Kharsawan, West Singhbhum, Simdega
 * - Chhattisgarh (4): Simdega, Gumla, Latehar, Garhwa
 * - Uttar Pradesh (1): Garhwa
 * - Landlocked (2): Lohardaga, Khunti
 */
object JharkhandDistrictPolygons {
    const val VIEWPORT_WIDTH = 1000f
    const val VIEWPORT_HEIGHT = 760f

    private fun pts(vararg coords: Float): List<MapPoint> {
        val list = ArrayList<MapPoint>(coords.size / 2)
        var i = 0
        while (i + 1 < coords.size) {
            list.add(MapPoint(coords[i], coords[i + 1]))
            i += 2
        }
        return list
    }

    /**
     * Exact 96-vertex outer boundary silhouette of Jharkhand (used for drop shadow & state border stroke).
     */
    val stateOutline: List<MapPoint> = pts(
        81.8f, 281.6f, 83.6f, 253.9f, 94.5f, 228.2f, 109.0f, 212.3f, 138.1f, 206.4f, 163.5f, 204.4f,
        183.4f, 206.4f, 214.3f, 198.5f, 246.9f, 204.4f, 279.6f, 218.3f, 312.2f, 212.3f, 352.2f, 228.2f,
        381.2f, 222.2f, 403.0f, 226.2f, 432.0f, 218.3f, 459.2f, 212.3f, 486.4f, 188.6f, 515.5f, 172.7f,
        539.0f, 172.7f, 573.5f, 170.7f, 611.6f, 178.7f, 646.1f, 186.6f, 678.8f, 182.6f, 704.2f, 188.6f,
        725.9f, 194.5f, 747.7f, 184.6f, 769.5f, 176.7f, 773.1f, 139.1f, 787.6f, 103.4f, 802.1f, 79.7f,
        816.6f, 71.7f, 842.0f, 53.9f, 871.1f, 48.0f, 896.5f, 75.7f, 909.2f, 99.5f, 914.6f, 123.2f,
        916.4f, 145.0f, 907.4f, 166.8f, 912.8f, 198.5f, 900.1f, 230.1f, 882.0f, 255.9f, 871.1f, 285.6f,
        842.0f, 309.3f, 816.6f, 329.1f, 791.2f, 341.0f, 758.6f, 345.0f, 733.2f, 348.9f, 709.6f, 350.9f,
        702.3f, 370.7f, 675.1f, 384.6f, 644.3f, 388.5f, 620.7f, 414.3f, 584.4f, 426.2f, 555.4f, 416.3f,
        533.6f, 410.3f, 520.9f, 426.2f, 539.0f, 444.0f, 546.3f, 475.7f, 542.7f, 499.4f, 577.1f, 499.4f,
        597.1f, 511.3f, 609.8f, 523.2f, 646.1f, 539.0f, 678.8f, 572.7f, 707.8f, 612.3f, 724.1f, 659.8f,
        702.3f, 697.4f, 675.1f, 681.6f, 642.5f, 659.8f, 617.1f, 638.0f, 598.9f, 618.2f, 580.8f, 612.3f,
        560.8f, 606.3f, 566.3f, 649.9f, 544.5f, 687.5f, 500.9f, 707.3f, 450.1f, 701.4f, 410.2f, 681.6f,
        384.8f, 645.9f, 377.6f, 614.3f, 337.6f, 632.1f, 290.5f, 642.0f, 246.9f, 628.1f, 217.9f, 594.5f,
        212.5f, 564.8f, 221.5f, 535.1f, 205.2f, 495.5f, 201.6f, 455.9f, 208.8f, 426.2f, 217.9f, 404.4f,
        196.1f, 380.6f, 181.6f, 358.8f, 170.7f, 341.0f, 138.1f, 341.0f, 105.4f, 325.2f, 89.1f, 303.4f
    )

    /**
     * Subtle Ganga River bend tracing the northern edge of Sahibganj district (Jharkhand's sole Ganga district).
     */
    val gangaRiverPath: List<MapPoint> = pts(
        794.0f, 74.0f, 816.6f, 67.0f, 842.0f, 49.0f, 871.1f, 43.0f, 899.5f, 72.0f, 913.0f, 98.0f, 919.0f, 124.0f
    )

    val polygonsById: Map<String, List<MapPoint>> = mapOf(
        // --- PALAMU DIVISION (Northwest & West) ---
        "garhwa" to pts(
            81.8f, 281.6f, 83.6f, 253.9f, 94.5f, 228.2f, 109.0f, 212.3f, 138.1f, 206.4f, 163.5f, 204.4f,
            183.4f, 206.4f, 188.9f, 242.0f, 196.1f, 277.7f, 196.1f, 309.3f, 183.4f, 325.2f, 170.7f, 341.0f,
            138.1f, 341.0f, 105.4f, 325.2f, 89.1f, 303.4f
        ),
        "palamu" to pts(
            183.4f, 206.4f, 214.3f, 198.5f, 246.9f, 204.4f, 279.6f, 218.3f, 290.5f, 253.9f, 301.4f, 289.5f,
            305.0f, 325.2f, 272.3f, 317.3f, 236.0f, 313.3f, 196.1f, 309.3f, 196.1f, 277.7f, 188.9f, 242.0f
        ),
        "latehar" to pts(
            196.1f, 309.3f, 236.0f, 313.3f, 272.3f, 317.3f, 305.0f, 325.2f, 334.0f, 345.0f, 355.8f, 362.8f,
            373.9f, 378.6f, 368.5f, 392.5f, 363.0f, 404.4f, 323.1f, 396.5f, 279.6f, 404.4f, 248.7f, 404.4f,
            217.9f, 404.4f, 196.1f, 380.6f, 181.6f, 358.8f, 170.7f, 341.0f, 183.4f, 325.2f
        ),

        // --- NORTH CHOTANAGPUR DIVISION (North & Central-East) ---
        "chatra" to pts(
            279.6f, 218.3f, 312.2f, 212.3f, 352.2f, 228.2f, 381.2f, 222.2f, 403.0f, 226.2f, 406.6f, 269.7f,
            403.0f, 321.2f, 399.3f, 374.7f, 373.9f, 378.6f, 355.8f, 362.8f, 334.0f, 345.0f, 305.0f, 325.2f,
            301.4f, 289.5f, 290.5f, 253.9f
        ),
        "hazaribagh" to pts(
            403.0f, 226.2f, 432.0f, 218.3f, 459.2f, 212.3f, 479.2f, 236.1f, 515.5f, 257.9f, 522.7f, 293.5f,
            522.7f, 329.1f, 511.8f, 345.0f, 500.9f, 358.8f, 468.3f, 368.7f, 433.8f, 388.5f, 415.7f, 380.6f,
            399.3f, 374.7f, 403.0f, 321.2f, 406.6f, 269.7f
        ),
        "koderma" to pts(
            459.2f, 212.3f, 486.4f, 188.6f, 515.5f, 172.7f, 539.0f, 172.7f, 533.6f, 214.3f, 524.5f, 238.1f,
            515.5f, 257.9f, 479.2f, 236.1f
        ),
        "giridih" to pts(
            539.0f, 172.7f, 573.5f, 170.7f, 611.6f, 178.7f, 646.1f, 186.6f, 653.3f, 226.2f, 660.6f, 269.7f,
            653.3f, 287.6f, 646.1f, 305.4f, 624.3f, 315.3f, 598.9f, 329.1f, 560.8f, 333.1f, 522.7f, 329.1f,
            522.7f, 293.5f, 515.5f, 257.9f, 524.5f, 238.1f, 533.6f, 214.3f
        ),
        "ramgarh" to pts(
            433.8f, 388.5f, 468.3f, 368.7f, 500.9f, 358.8f, 519.1f, 384.6f, 533.6f, 410.3f, 520.9f, 426.2f,
            479.2f, 414.3f, 453.8f, 400.4f
        ),
        "bokaro" to pts(
            522.7f, 329.1f, 560.8f, 333.1f, 598.9f, 329.1f, 613.4f, 356.9f, 627.9f, 372.7f, 644.3f, 388.5f,
            620.7f, 414.3f, 584.4f, 426.2f, 555.4f, 416.3f, 533.6f, 410.3f, 519.1f, 384.6f, 500.9f, 358.8f,
            511.8f, 345.0f
        ),
        "dhanbad" to pts(
            598.9f, 329.1f, 624.3f, 315.3f, 646.1f, 305.4f, 678.8f, 329.1f, 709.6f, 350.9f, 702.3f, 370.7f,
            675.1f, 384.6f, 644.3f, 388.5f, 627.9f, 372.7f, 613.4f, 356.9f
        ),

        // --- SANTHAL PARGANA DIVISION (Northeast Wing) ---
        "deoghar" to pts(
            646.1f, 186.6f, 678.8f, 182.6f, 704.2f, 188.6f, 725.9f, 194.5f, 736.8f, 238.1f, 744.1f, 281.6f,
            700.5f, 277.7f, 660.6f, 269.7f, 653.3f, 226.2f
        ),
        "jamtara" to pts(
            660.6f, 269.7f, 700.5f, 277.7f, 744.1f, 281.6f, 765.8f, 309.3f, 791.2f, 341.0f, 758.6f, 345.0f,
            733.2f, 348.9f, 709.6f, 350.9f, 678.8f, 329.1f, 646.1f, 305.4f, 653.3f, 287.6f
        ),
        "dumka" to pts(
            725.9f, 194.5f, 747.7f, 184.6f, 769.5f, 176.7f, 798.5f, 190.5f, 834.8f, 206.4f, 860.2f, 230.1f,
            882.0f, 255.9f, 871.1f, 285.6f, 842.0f, 309.3f, 816.6f, 329.1f, 791.2f, 341.0f, 765.8f, 309.3f,
            744.1f, 281.6f, 736.8f, 238.1f
        ),
        "godda" to pts(
            769.5f, 176.7f, 773.1f, 139.1f, 787.6f, 103.4f, 802.1f, 79.7f, 816.6f, 71.7f, 827.5f, 111.3f,
            842.0f, 156.9f, 838.4f, 180.6f, 834.8f, 206.4f, 798.5f, 190.5f
        ),
        "sahibganj" to pts(
            816.6f, 71.7f, 842.0f, 53.9f, 871.1f, 48.0f, 896.5f, 75.7f, 909.2f, 99.5f, 914.6f, 123.2f,
            916.4f, 145.0f, 907.4f, 166.8f, 874.7f, 160.8f, 842.0f, 156.9f, 827.5f, 111.3f
        ),
        "pakur" to pts(
            842.0f, 156.9f, 874.7f, 160.8f, 907.4f, 166.8f, 912.8f, 198.5f, 900.1f, 230.1f, 882.0f, 255.9f,
            860.2f, 230.1f, 834.8f, 206.4f, 838.4f, 180.6f
        ),

        // --- SOUTH CHOTANAGPUR DIVISION (Central & Southwest) ---
        "lohardaga" to pts(
            279.6f, 404.4f, 323.1f, 396.5f, 363.0f, 404.4f, 364.9f, 432.1f, 359.4f, 457.8f, 315.9f, 446.0f,
            290.5f, 428.1f
        ),
        "ranchi" to pts(
            399.3f, 374.7f, 415.7f, 380.6f, 433.8f, 388.5f, 453.8f, 400.4f, 479.2f, 414.3f, 520.9f, 426.2f,
            539.0f, 444.0f, 546.3f, 475.7f, 542.7f, 499.4f, 522.7f, 509.3f, 502.8f, 517.2f, 471.9f, 497.4f,
            432.0f, 483.6f, 386.6f, 479.6f, 373.9f, 467.7f, 359.4f, 457.8f, 364.9f, 432.1f, 363.0f, 404.4f,
            368.5f, 392.5f, 373.9f, 378.6f
        ),
        "khunti" to pts(
            386.6f, 479.6f, 432.0f, 483.6f, 471.9f, 497.4f, 502.8f, 517.2f, 493.7f, 533.1f, 486.4f, 548.9f,
            439.3f, 558.8f, 393.9f, 562.8f, 373.9f, 543.0f, 379.4f, 511.3f
        ),
        "gumla" to pts(
            217.9f, 404.4f, 248.7f, 404.4f, 279.6f, 404.4f, 290.5f, 428.1f, 315.9f, 446.0f, 359.4f, 457.8f,
            373.9f, 467.7f, 386.6f, 479.6f, 379.4f, 511.3f, 373.9f, 543.0f, 319.5f, 539.0f, 268.7f, 537.0f,
            221.5f, 535.1f, 205.2f, 495.5f, 201.6f, 455.9f, 208.8f, 426.2f
        ),
        "simdega" to pts(
            221.5f, 535.1f, 268.7f, 537.0f, 319.5f, 539.0f, 373.9f, 543.0f, 393.9f, 562.8f, 386.6f, 588.5f,
            377.6f, 614.3f, 337.6f, 632.1f, 290.5f, 642.0f, 246.9f, 628.1f, 217.9f, 594.5f, 212.5f, 564.8f
        ),

        // --- KOLHAN DIVISION (South & Southeast) ---
        "west_singhbhum" to pts(
            393.9f, 562.8f, 439.3f, 558.8f, 486.4f, 548.9f, 515.5f, 572.7f, 540.9f, 590.5f, 560.8f, 606.3f,
            566.3f, 649.9f, 544.5f, 687.5f, 500.9f, 707.3f, 450.1f, 701.4f, 410.2f, 681.6f, 384.8f, 645.9f,
            377.6f, 614.3f, 386.6f, 588.5f
        ),
        "seraikela_kharsawan" to pts(
            502.8f, 517.2f, 522.7f, 509.3f, 542.7f, 499.4f, 577.1f, 499.4f, 597.1f, 511.3f, 609.8f, 523.2f,
            609.8f, 562.8f, 604.4f, 594.5f, 598.9f, 618.2f, 580.8f, 612.3f, 560.8f, 606.3f, 540.9f, 590.5f,
            515.5f, 572.7f, 486.4f, 548.9f, 493.7f, 533.1f
        ),
        "east_singhbhum" to pts(
            609.8f, 523.2f, 646.1f, 539.0f, 678.8f, 572.7f, 707.8f, 612.3f, 724.1f, 659.8f, 702.3f, 697.4f,
            675.1f, 681.6f, 642.5f, 659.8f, 617.1f, 638.0f, 598.9f, 618.2f, 604.4f, 594.5f, 609.8f, 562.8f
        )
    )

    /**
     * Visual pole-of-inaccessibility anchor points computed strictly inside each district polygon
     * so labels never spill over borders or collide with neighboring district names.
     */
    val labelPointsById: Map<String, MapPoint> = mapOf(
        "garhwa" to MapPoint(138.9f, 277.0f),
        "palamu" to MapPoint(240.4f, 253.9f),
        "latehar" to MapPoint(240.5f, 359.8f),
        "chatra" to MapPoint(355.0f, 279.9f),
        "hazaribagh" to MapPoint(464.9f, 300.4f),
        "koderma" to MapPoint(501.6f, 215.3f),
        "giridih" to MapPoint(588.0f, 257.0f),
        "ramgarh" to MapPoint(489.9f, 390.4f),
        "bokaro" to MapPoint(572.6f, 374.6f),
        "dhanbad" to MapPoint(654.2f, 352.1f),
        "deoghar" to MapPoint(695.1f, 235.2f),
        "jamtara" to MapPoint(723.2f, 315.4f),
        "dumka" to MapPoint(804.0f, 258.9f),
        "godda" to MapPoint(805.8f, 155.9f),
        "sahibganj" to MapPoint(869.6f, 111.1f),
        "pakur" to MapPoint(876.2f, 197.1f),
        "lohardaga" to MapPoint(338.2f, 425.2f),
        "ranchi" to MapPoint(432.0f, 444.0f),
        "khunti" to MapPoint(426.0f, 521.2f),
        "gumla" to MapPoint(259.4f, 478.0f),
        "simdega" to MapPoint(291.9f, 588.5f),
        "west_singhbhum" to MapPoint(466.1f, 628.1f),
        "seraikela_kharsawan" to MapPoint(563.5f, 547.7f),
        "east_singhbhum" to MapPoint(648.0f, 608.0f)
    )

    /**
     * Interior clearance radius (in viewport units) at each label point for adaptive typography sizing.
     */
    val labelClearanceById: Map<String, Float> = mapOf(
        "garhwa" to 55.7f,
        "palamu" to 47.9f,
        "latehar" to 44.6f,
        "chatra" to 50.8f,
        "hazaribagh" to 57.8f,
        "koderma" to 29.4f,
        "giridih" to 66.1f,
        "ramgarh" to 25.9f,
        "bokaro" to 42.5f,
        "dhanbad" to 33.1f,
        "deoghar" to 39.7f,
        "jamtara" to 34.3f,
        "dumka" to 59.4f,
        "godda" to 34.1f,
        "sahibganj" to 40.2f,
        "pakur" to 34.4f,
        "lohardaga" to 25.2f,
        "ranchi" to 47.1f,
        "khunti" to 38.7f,
        "gumla" to 55.6f,
        "simdega" to 50.6f,
        "west_singhbhum" to 72.8f,
        "seraikela_kharsawan" to 46.3f,
        "east_singhbhum" to 42.7f
    )
}

/**
 * Pure geometric utilities for hit-testing taps on the interactive Jharkhand district map.
 */
object MapGeometry {
    /**
     * Standard even-odd ray-casting algorithm to test if a point lies inside a closed polygon.
     */
    fun isPointInPolygon(point: MapPoint, polygon: List<MapPoint>): Boolean {
        if (polygon.size < 3) return false
        var inside = false
        var j = polygon.lastIndex
        for (i in polygon.indices) {
            val xi = polygon[i].x
            val yi = polygon[i].y
            val xj = polygon[j].x
            val yj = polygon[j].y

            val intersects = ((yi > point.y) != (yj > point.y)) &&
                (point.x < (xj - xi) * (point.y - yi) / ((yj - yi).takeIf { it != 0f } ?: 0.0001f) + xi)
            if (intersects) {
                inside = !inside
            }
            j = i
        }
        return inside
    }

    /**
     * Finds the district tapped at [point] in virtual map coordinates (0..1000 x 0..760).
     * First checks exact polygon containment, then falls back to nearest label centroid
     * within [fallbackRadius] so smaller districts (e.g., Ramgarh, Lohardaga) remain easy to tap.
     */
    fun findDistrictAtPoint(
        point: MapPoint,
        districts: List<DistrictGkInfo>,
        fallbackRadius: Float = 34f
    ): DistrictGkInfo? {
        districts.firstOrNull { isPointInPolygon(point, it.polygon) }?.let { return it }
        return districts
            .map { district ->
                val dist = hypot(
                    (point.x - district.labelPoint.x).toDouble(),
                    (point.y - district.labelPoint.y).toDouble()
                ).toFloat()
                district to dist
            }
            .filter { it.second <= fallbackRadius }
            .minByOrNull { it.second }
            ?.first
    }
}
