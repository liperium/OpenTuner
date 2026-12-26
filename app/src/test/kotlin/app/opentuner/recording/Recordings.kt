package app.opentuner.recording

import app.opentuner.instrument.Instrument

/** Real instruments heard by real microphones. See CONTRIBUTING.md to add one. */
val RECORDINGS = listOf(
    Recording(
        "electric-guitar-unplugged-recorder-app", Instrument.GUITAR, "D_STANDARD", gain = 10,
        listOf(
            "D2" at 0.85..1.9, "G2" at 2.4..3.0, "C3" at 3.85..4.75, "F3" at 5.15..5.85, "A3" at 6.45..7.15,
            "D4" at 7.7..8.35, "D2" at 9.3..10.1, "D2" at 10.9..11.9, "G2" at 12.3..13.2, "C3" at 13.6..14.4,
            "F3" at 14.85..15.4, "A3" at 16.0..16.45, "D4" at 17.0..17.6,
        ),
    ),
    Recording(
        "electric-guitar-unplugged-raw-mic", Instrument.GUITAR, "D_STANDARD", gain = 31,
        listOf(
            "D2" at 4.0..4.5, "G2" at 5.0..5.55, "C3" at 6.0..6.5, "F3" at 7.0..7.45, "A3" at 7.95..8.35,
            "D4" at 8.8..9.5, "D2" at 12.6..13.6, "G2" at 14.2..15.4, "C3" at 15.85..16.7, "F3" at 17.4..17.95,
            "A3" at 18.45..19.1, "D4" at 19.5..19.8,
        ),
    ),
    Recording(
        "electric-guitar-unplugged-speech-recognition-mic", Instrument.GUITAR, "D_STANDARD", gain = 17,
        listOf(
            "D2" at 4.1..4.75, "G2" at 5.45..6.8, "C3" at 7.35..8.9, "F3" at 9.4..10.4, "A3" at 11.1..12.65,
            "D4" at 13.75..14.6,
        ),
    ),
    // The next two last until only the overtones are above the noise.
    Recording(
        "electric-guitar-unplugged-fading-f", Instrument.GUITAR, "D_STANDARD", gain = 50,
        listOf("F3" at 1.4..3.5, "F3" at 3.95..5.2, "F3" at 5.7..8.9, "F3" at 9.3..10.0, "F3" at 11.6..14.5),
    ),
    Recording(
        "electric-guitar-unplugged-fading-g", Instrument.GUITAR, "D_STANDARD", gain = 35,
        listOf("G2" at 0.2..0.85, "G2" at 2.7..7.5, "G2" at 8.1..9.8),
    ),
)
