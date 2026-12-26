# Contributing

Bug reports, tunings and instruments are welcome as [issues](https://github.com/liperium/OpenTuner/issues)
or pull requests. For anything bigger, open an issue first.

## Build and test

    nix develop            # JDK, Gradle and the Android SDK
    gradle test lint assembleRelease

CI runs the same command. Without `keystore.properties` the release APK is unsigned; to try the app on a
phone, use `gradle installDebug`.

## Add a tuning

1. In `instrument/Instrument.kt`, add a `Setup` to the instrument: an id, a label and the MIDI numbers of
   the strings, from left to right as drawn. The id is saved on phones, so never change it later.
2. Add the label to `res/values/strings.xml` and to its translations.
3. Add the expected notes to `InstrumentTest.kt`, and the tuning to the README.

## Add a string instrument

1. Draw a 24dp, single-colour icon in `res/drawable`, like the other `ic_*.xml`.
2. Add an entry to the `Instrument` enum with its label, icon and setups. The defaults suit a plucked
   instrument with frets. Otherwise, set `look` and `prompt`, and `method` for notes as low as a bass.
3. Follow steps 2 and 3 above.

The button, menus and drawing follow from the entry. An instrument without strings also needs its own
`TuningMethod`, and maybe a detector in `pitch`.

## Add a recording

`RecordingTest` plays real recordings to the tuner. They prove that a note is recognised, not that it is
accurate, so the instrument need not be perfectly in tune.

1. Record one note at a time, with a short pause after each. The debug app is best, as it records what the
   tuner hears; see below. Files from other apps work too, but many of those apps remove noise.
2. Convert it. This removes the metadata and prints the gain, which keeps the original level:

       nix-shell -p ffmpeg --run "tools/add-recording.sh input.m4a ukulele-high-g"

3. Add an entry to `RECORDINGS` in `Recordings.kt`: the name, the instrument, the id of its tuning, the
   gain, and which note sounds when, in seconds. Start each note at the pluck and end it before it fades.
4. Run `gradle testDebugUnitTest --tests '*RecordingTest*'`.

The recording becomes public, so leave out voices. Keep it under 30 seconds: that is about 120 KB.

## Record with the debug app

`gradle installDebug` installs "Open Tuner debug" next to the normal app, with a red REC button. It stops
after 2 minutes, or when you leave the app or turn the phone. To copy new recordings to `recordings/`:

    nix develop -c tools/pull-recordings.sh

Each one is a `.wav`, and a `.tsv` with the settings and, for each moment, the pitch that was detected, the
one after smoothing, the note and cents on screen, and what you changed. Release builds cannot record.

## What fits

Open Tuner stays small: one screen that tunes instruments. It has no internet permission, accounts, ads
or tracking, and that will not change. New dependencies need a good reason.
