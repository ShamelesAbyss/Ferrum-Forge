package com.shamelessabyss.ferrumforge.data

import kotlin.random.Random

/** Display positions map back to the original catalog indices used for scoring. */
internal fun quizChoiceOrder(size: Int, random: Random = Random.Default): IntArray =
    (0 until size).shuffled(random).toIntArray()
