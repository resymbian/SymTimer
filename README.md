![Icon](res/icon.png)

# SymTimer

A lightweight countdown timer and stopwatch for Nokia S60 / J2ME keypad phones (240×320).

## Features

- **Countdown** (0–99h) with progress bar, tone alarm, and vibration.
- **Stopwatch** with hundredths of a second and lap times.
- Full-screen dark UI with direct `Options` (left) and `Exit` (right) soft keys.

## Controls

| Key | Action |
| --- | --- |
| D-pad ← / → / ↑ / ↓ or digits | Set countdown time |
| OK / `5` | Start / pause |
| `*` | Switch between countdown and stopwatch |
| `#` | Reset |
| `1` | Record lap (stopwatch) |
| Left / Right soft key | Options / Exit |

## Install

1. Download `SymTimer-<version>.jar` from [Releases](../../releases).
2. Copy it to your phone and open it from the File Manager.

## Build

Requires JDK 8:

```sh
./tools/bootstrap.sh
./tools/build.sh
```
