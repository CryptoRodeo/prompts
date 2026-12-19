package com.cryptorodeo.prompts

import java.util.Collections
import kotlin.random.Random

/**
 * Hands out prompts in random order, without repeats until every prompt has been drawn.
 * Starts a new round when it runs out or when the set of prompts changes, and never repeats the
 * last prompt as the first of a new round.
 */
internal class ShuffleBag(private val random: Random) {
    private val queue = ArrayDeque<Prompt>()
    private var roundTexts: Set<String> = emptySet()
    private var last: Prompt? = null

    fun draw(prompts: List<Prompt>): Prompt? {
        if (prompts.isEmpty()) {
            queue.clear()
            roundTexts = emptySet()
            return null
        }
        val texts = prompts.map { it.text }.toSet()
        if (queue.isEmpty() || texts != roundTexts) startRound(prompts, texts)
        return queue.removeFirst().also { last = it }
    }

    private fun startRound(prompts: List<Prompt>, texts: Set<String>) {
        val shuffled = prompts.shuffled(random).toMutableList()
        if (shuffled.size > 1 && shuffled.first().text == last?.text) {
            Collections.swap(shuffled, 0, 1 + random.nextInt(shuffled.size - 1))
        }
        queue.clear()
        queue.addAll(shuffled)
        roundTexts = texts
    }
}
