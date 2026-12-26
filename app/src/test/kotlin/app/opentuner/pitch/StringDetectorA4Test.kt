package app.opentuner.pitch

import app.opentuner.music.A4_RANGE
import kotlin.math.pow
import org.junit.Test

/** Apart from StringDetectorTest because it is slow, and classes run at the same time. */
class StringDetectorA4Test {
    @Test
    fun everyStringIsHeardAtTheExtremesOfA4() {
        for (a4 in listOf(A4_RANGE.first, A4_RANGE.last)) {
            for ((pitch, method) in strings) {
                for (offset in listOf(-49, 0, 49)) {
                    val hz = a4 * 2.0.pow((pitch.midi - 69 + offset / 100.0) / 12)
                    for ((name, levels) in timbres) {
                        assertReads(hz, string(hz, levels), 2.0, "$pitch, $offset cents, $name, A4 = $a4", method)
                    }
                }
            }
        }
    }
}
