![Icon](res/icon.png)

# SymTimer

A small countdown and stopwatch for keypad phones, built for the Nokia E51
(240×320, MIDP 2.0 / CLDC 1.1) and the rest of the
[resymbian](https://github.com/resymbian) collection.

## Features

- **Countdown** set in hours, minutes and seconds (0–99h), with a progress
  bar. At zero the phone plays a two-tone alarm, vibrates and shows a flashing
  **TIME'S UP** screen until a key is pressed.
- **Stopwatch** with hundredths of a second and lap times (the last five are
  shown).
- **Full screen, custom look**: the timer draws its own dark UI over the whole
  display (no Symbian header, tabs or soft-key strip).
- Tecla `*` cambia de modo con el teclado y el menú Options dice a qué modo se
  cambia (_Switch to stopwatch_ / _Switch to countdown_).
- The countdown is timestamp-based, so pausing/resuming and a short trip to
  the background do not drift.
- No network, no permissions, no signing needed on a jailbroken phone.

## Controls

| Screen | Key | Action |
| --- | --- | --- |
| Countdown setup | D-pad ← / → | Select hours / minutes / seconds |
| | D-pad ↑ / ↓ (hold to repeat) | Change the selected field |
| | Digits | Set the selected field |
| | OK / 5 | Start |
| Any timer | OK / 5 | Start / pause |
| Any timer | `*` | Switch between countdown and stopwatch |
| Any timer | `#` | Reset the current timer |
| | Left soft key | Options: Start/Pause, Reset, Switch to stopwatch/countdown |
| Any screen | Right soft key | Close the app, even while a timer is running |
| Stopwatch | `1` / Options → Lap | Record a lap while running |
| Alarm | Any key | Stop the alarm and return to the set time |

## Install

1. Download `SymTimer-<version>.jar` and `.jad` from the latest release.
2. Copy both to the phone and open the `.jad` from the File Manager. If the
   handset rejects the JAD, open the `.jar` directly.
3. Launch **SymTimer** from the application menu.

## Build

JDK 8 is required (`-source 1.3`); the pinned CLDC/MIDP stubs and ProGuard are
downloaded into `sdk/`.

```sh
./tools/bootstrap.sh
./tools/build.sh
```

Output:

```
dist/SymTimer-<version>.jar
dist/SymTimer-<version>.jad
```

The MIDlet is compiled against MicroEmulator's CLDC/MIDP API stubs and
preverified with ProGuard `-microedition`. The version lives in
[`VERSION`](VERSION); a pushed tag `v<version>` must match it.

CI (`.github/workflows/build.yml`) builds on every push to `main` and
publishes the JAR, JAD and `SHA256SUMS` to the release tagged `v<version>`.

## Notes

- The alarm uses `Manager.playTone` and `Display.vibrate`. If a phone has no
  tone support the screen and vibration still work.
- The screen stays on while the app is open; the alarm is not a system alarm
  and cannot wake a phone whose MIDlet has been closed.
