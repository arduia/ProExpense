package com.arduia.expense.ui.home

object QuickAccessOrder {
    fun hidden(order: List<QuickAccessTileType>): List<QuickAccessTileType> {
        val shown = order.toSet()
        return QuickAccessTileType.entries.filterNot { it in shown }
    }

    fun canHide(order: List<QuickAccessTileType>): Boolean = order.size > 1

    fun toggle(
        order: List<QuickAccessTileType>,
        tile: QuickAccessTileType,
    ): List<QuickAccessTileType> =
        when {
            tile !in order -> order + tile
            canHide(order) -> order - tile
            else -> order
        }

    fun move(
        order: List<QuickAccessTileType>,
        from: Int,
        to: Int,
    ): List<QuickAccessTileType> {
        val target = to.coerceIn(0, order.lastIndex)
        if (from !in order.indices || from == target) return order
        return order.toMutableList().apply { add(target, removeAt(from)) }
    }

    fun moveBy(
        order: List<QuickAccessTileType>,
        tile: QuickAccessTileType,
        delta: Int,
    ): List<QuickAccessTileType> {
        val index = order.indexOf(tile)
        return if (index < 0) order else move(order, index, index + delta)
    }

    fun moveToTop(
        order: List<QuickAccessTileType>,
        tile: QuickAccessTileType,
    ): List<QuickAccessTileType> {
        val index = order.indexOf(tile)
        return if (index < 0) order else move(order, index, 0)
    }
}
