package io.github.zemalay.mrrobot.rules

import java.text.Normalizer

private val marks = Regex("\\p{Mn}+")

/** Lower case, without accents. What is searched and what is typed both go through it. */
fun plain(text: String) = Normalizer.normalize(text, Normalizer.Form.NFD).replace(marks, "").trim().lowercase()
