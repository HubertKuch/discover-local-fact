package dev.funnynews.widget

import kotlin.math.roundToInt

/** A location rounded to 0.1 degree, about 10 km. The exact one is never stored or sent. */
class Place private constructor(private val latitudeTenths: Int, private val longitudeTenths: Int) {

    constructor(latitude: Double, longitude: Double) :
        this((latitude * 10).roundToInt(), (longitude * 10).roundToInt())

    val latitude get() = latitudeTenths / 10.0
    val longitude get() = longitudeTenths / 10.0

    override fun toString() = "$latitude,$longitude"

    companion object {
        fun parse(text: String): Place {
            val (latitude, longitude) = text.split(',').map(String::toDouble)
            return Place(latitude, longitude)
        }
    }
}
