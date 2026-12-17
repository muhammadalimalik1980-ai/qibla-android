package com.example.qibla

import kotlin.math.*

/** Initial bearing to the Kaaba on the WGS84 ellipsoid (Vincenty), with distance in km. */
fun qibla(lat: Double, lon: Double): Pair<Double, Double> {
    val a = 6378137.0; val f = 1 / 298.257223563; val b = a * (1 - f)
    val u1 = atan((1 - f) * tan(Math.toRadians(lat)))
    val u2 = atan((1 - f) * tan(Math.toRadians(21.422487)))
    val bigL = Math.toRadians(39.826206 - lon)
    var l = bigL
    var s = 0.0; var sinS = 0.0; var cosS = 0.0; var cos2A = 0.0; var cos2M = 0.0
    for (i in 0 until 100) {
        sinS = hypot(cos(u2) * sin(l), cos(u1) * sin(u2) - sin(u1) * cos(u2) * cos(l))
        if (sinS == 0.0) return 0.0 to 0.0
        cosS = sin(u1) * sin(u2) + cos(u1) * cos(u2) * cos(l)
        s = atan2(sinS, cosS)
        val sinA = cos(u1) * cos(u2) * sin(l) / sinS
        cos2A = 1 - sinA * sinA
        cos2M = if (cos2A == 0.0) 0.0 else cosS - 2 * sin(u1) * sin(u2) / cos2A
        val c = f / 16 * cos2A * (4 + f * (4 - 3 * cos2A))
        val prev = l
        l = bigL + (1 - c) * f * sinA * (s + c * sinS * (cos2M + c * cosS * (2 * cos2M * cos2M - 1)))
        if (abs(l - prev) < 1e-12) break
    }
    val k = cos2A * (a * a - b * b) / (b * b)
    val bigA = 1 + k / 16384 * (4096 + k * (-768 + k * (320 - 175 * k)))
    val bigB = k / 1024 * (256 + k * (-128 + k * (74 - 47 * k)))
    val ds = bigB * sinS * (cos2M + bigB / 4 * (cosS * (2 * cos2M * cos2M - 1) -
            bigB / 6 * cos2M * (4 * sinS * sinS - 3) * (4 * cos2M * cos2M - 3)))
    val az = atan2(cos(u2) * sin(l), cos(u1) * sin(u2) - sin(u1) * cos(u2) * cos(l))
    return (Math.toDegrees(az) + 360) % 360 to b * bigA * (s - ds) / 1000
}
