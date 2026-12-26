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

## What fits

Open Tuner stays small: one screen that tunes instruments. It has no internet permission, accounts, ads
or tracking, and that will not change. New dependencies need a good reason.
