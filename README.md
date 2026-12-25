# Open Tuner

A small Android 12+ tuner for kalimba (17 or 21 keys in C) and guitar (standard, D standard, drop D,
drop C), with A4 = 440 Hz.

- The button at the top switches instrument; hold it for a list.
- Hold the drawing to change the kalimba or the guitar tuning.
- The kalimba is chromatic: a tine more than 50 cents off shows the neighbouring note.
- The guitar aims for the nearest string. Tap a string to lock onto it.

Audio is analysed in memory only, and the app has no internet permission.

## Build

    nix develop            # or `direnv allow` once
    gradle test lint assembleRelease

The APK is `app/build/outputs/apk/release/app-release.apk`. Install it over USB with:

    adb install -r app/build/outputs/apk/release/app-release.apk

## Code

- `audio`: microphone. `pitch`: finding the note in the sound, one detector per kind of instrument.
- `music`: notes and cents. `instrument`: instruments, their setups and tuning methods.
- `ui`: dial, note name, instrument drawings, menus.

To add a tuning, add a `Setup` in `Instrument.kt`.

## Signing

The release key is `release.jks`, with its password in `keystore.properties`. Both are gitignored:
back them up, because Android only accepts updates signed with the same key.

## License

[MIT](LICENSE)
