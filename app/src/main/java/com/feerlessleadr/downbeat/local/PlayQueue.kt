package com.feerlessleadr.downbeat.local

import kotlin.random.Random

enum class RepeatMode { Off, All, One }

/**
 * The phone-mode queue. It is a plain list of item ids and nothing else: titles, artwork and stream addresses are looked
 * up later, only for the few items near the current one ([window]). That keeps a 20,000-song playlist cheap, and it means
 * the queue can never "run out" before its real end, because the player never owns the list.
 *
 * Shuffle works on the whole list at once (a Fisher-Yates pass over every id), so it cannot favour the top of a long list.
 * If a song is chosen to start from, that song goes first and the rest are shuffled.
 *
 * Not thread safe: use it from one thread (the main thread in the app).
 */
class PlayQueue private constructor(
    private val original: List<String>,
    private var order: MutableList<String>,
    private var index: Int,
    private val random: Random,
    shuffled: Boolean,
) {
    var shuffled: Boolean = shuffled
        private set
    var repeat: RepeatMode = RepeatMode.Off

    val size: Int get() = order.size
    val isEmpty: Boolean get() = order.isEmpty()
    val position: Int get() = index
    val current: String? get() = order.getOrNull(index)
    val ids: List<String> get() = order.toList()

    /** Ids from [before] items back to [after] items ahead of the current one, for the player to hold. */
    fun window(before: Int = 2, after: Int = 8): List<String> {
        if (order.isEmpty()) return emptyList()
        val from = (index - before).coerceAtLeast(0)
        val to = (index + after).coerceAtMost(order.lastIndex)
        return order.subList(from, to + 1).toList()
    }

    /** Moves to the next item and returns it, or null at the end (when repeat is off). [auto] is true when a song ended by itself. */
    fun next(auto: Boolean = false): String? {
        if (order.isEmpty()) return null
        if (auto && repeat == RepeatMode.One) return current
        if (index < order.lastIndex) {
            index++
            return current
        }
        return when (repeat) {
            RepeatMode.Off -> null
            else -> {
                // Start another round. A shuffled queue gets a fresh order so the second round is not a copy of the first.
                if (shuffled) {
                    val last = order.last()
                    order = shuffleAll(original, random).toMutableList()
                    // Avoid the same song twice in a row across the seam.
                    if (order.size > 1 && order.first() == last) {
                        val swap = 1 + random.nextInt(order.size - 1)
                        order[0] = order[swap].also { order[swap] = order[0] }
                    }
                }
                index = 0
                current
            }
        }
    }

    /** Moves to the previous item, or stays on the first one. */
    fun previous(): String? {
        if (order.isEmpty()) return null
        if (index > 0) index-- else if (repeat == RepeatMode.All) index = order.lastIndex
        return current
    }

    fun jumpTo(position: Int): String? {
        if (position !in order.indices) return current
        index = position
        return current
    }

    /** Puts [id] straight after the current item ("Play next"). */
    fun playNext(id: String) {
        if (order.isEmpty()) { order.add(id); index = 0; return }
        order.add(index + 1, id)
    }

    /** Puts [id] at the very end ("Add to queue"). */
    fun addToEnd(id: String) {
        order.add(id)
        if (order.size == 1) index = 0
    }

    /** Turns shuffle on or off without losing the current song. */
    fun setShuffle(on: Boolean) {
        if (on == shuffled) return
        val now = current
        if (on) {
            order = shuffleAll(original, random, first = now).toMutableList()
            index = 0
        } else {
            order = original.toMutableList()
            index = if (now == null) 0 else order.indexOf(now).coerceAtLeast(0)
        }
        shuffled = on
    }

    companion object {
        /**
         * Builds a queue from every id of a list. [startId], when given, is the song to begin on: it goes first when
         * shuffled, and sets the position when not shuffled. Ids that are missing from [ids] are ignored.
         */
        fun of(ids: List<String>, shuffle: Boolean, startId: String? = null, random: Random = Random.Default): PlayQueue {
            val start = startId?.takeIf { it in ids }
            return if (shuffle) {
                PlayQueue(ids.toList(), shuffleAll(ids, random, first = start).toMutableList(), 0, random, true)
            } else {
                val pos = if (start == null) 0 else ids.indexOf(start)
                PlayQueue(ids.toList(), ids.toMutableList(), pos, random, false)
            }
        }

        /** Fisher-Yates over the whole list. [first], when given, is placed first and the rest are shuffled. */
        fun shuffleAll(ids: List<String>, random: Random, first: String? = null): List<String> {
            val rest = ids.toMutableList()
            val head = first?.takeIf { rest.remove(it) }
            for (i in rest.lastIndex downTo 1) {
                val j = random.nextInt(i + 1)
                rest[i] = rest[j].also { rest[j] = rest[i] }
            }
            return if (head != null) listOf(head) + rest else rest
        }
    }
}
