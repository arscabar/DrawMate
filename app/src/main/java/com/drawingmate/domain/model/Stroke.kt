package com.drawingmate.domain.model

data class Point(
    val x: Float,
    val y: Float
)

data class Stroke(
    val points: List<Point>,
    val color: Int,
    val width: Float
)
