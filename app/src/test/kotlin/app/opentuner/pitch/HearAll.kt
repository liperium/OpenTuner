package app.opentuner.pitch

import app.opentuner.pitch.Listener.Companion.STEP

/** Plays a whole [sound], as the microphone does. The first result is for the first full frame. */
fun Listener.hearAll(sound: FloatArray): List<Heard> =
    listOf(hear(sound.copyOf(frame.size))) +
        (frame.size..sound.size - STEP step STEP).map { hear(sound.copyOfRange(it, it + STEP)) }
