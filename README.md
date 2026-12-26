# Open Tuner

A small Android 12+ tuner with A4 = 440 Hz, or anything from 415 to 466 Hz, for:

- kalimba: 17 or 21 keys in C
- guitar: standard, half step down, D standard, drop D, drop C, DADGAD, open G, open D
- bass: standard, drop D, D standard, 5-string
- ukulele: high G, low G, D tuning, baritone
- violin, viola, cello and mandolin: standard
- 5-string banjo: open G, double C, open D
- anything else, such as a voice, flute or piano: chromatic, from G1 to C7

<p>
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="24%" alt="A guitar string that is too low">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="24%" alt="A guitar string in tune">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="24%" alt="A kalimba tine that is too high">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="24%" alt="A note in chromatic mode">
</p>

## Use

- The icon at the top lists the instruments, and the name beside it lists the tunings.
- Each note keeps its last result; the arrow at the top right clears them.
- The kalimba is chromatic: a tine more than 50 cents off shows the neighbouring note.
- For string instruments, "Add tuning" at the end of the list makes your own. The pencil beside it
  edits or deletes it. Tunings are shared as text, such as `Open Tuner: guitar “CGCGCE” [C2 G2 C3 G3 C4 E4]`,
  which "Paste tuning" reads from the clipboard.
- "Settings", at the end of the instruments, changes A4 for all of them. That clears their results.
- String instruments aim for the nearest string. Tap a string to lock onto it.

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

To add a tuning, add a `Setup` in `Instrument.kt`. To add a string instrument, add an entry there with an
icon in `res/drawable`; the button, menus and drawing follow from it.

## Contributing

Tunings, instruments and fixes are welcome: see [CONTRIBUTING.md](CONTRIBUTING.md). Report bugs in the
[issues](https://github.com/liperium/OpenTuner/issues).

## Signing

The release key is `release.jks`, with its password in `keystore.properties`. Both are gitignored:
back them up, because Android only accepts updates signed with the same key.

## License

[MIT](LICENSE)
