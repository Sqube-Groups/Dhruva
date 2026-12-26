# Dhruva 1.0: test report

26 December 2026. Only what was really run is marked PASS or FAIL.

| Test | Result | Notes |
|---|---|---|
| Unit tests | PASS | 12 tests: all 100 official test values of the magnetic model, the Sun, every tilt, smoothing, texts, saved places |
| Lint (code check) | PASS | release.py |
| Release bundle and APK build, signature, 16 KB alignment | PASS | release.py |
| Dial, heading, true and magnetic north | PASS | Android 16 emulator, 16 KB pages, simulated sensor; headings match the values worked out by hand |
| Same heading flat and upright | PASS | 328° in both |
| Hold a direction, saved place, distance and side | PASS | Android 16 emulator, 16 KB pages |
| Warning near a magnet | PASS | 135 µT simulated |
| Three looks, red night screen | PASS | Android 16 emulator, 16 KB pages |
| 150% text | PASS | Android 16 emulator, 16 KB pages |
| Sideways tablet | PASS | 2560 × 1600 |
| Runs on a real phone | PASS | Samsung Galaxy M34, Android 16: dial, location, height, looks. An earlier test build used 13% of one processor core, mostly at rest. |
| Direction compared with a known direction outdoors | NOT RUN | needs a person, see below |
| Side by side with an iPhone | NOT RUN | needs a person |
| Android 8 to 15 | NOT RUN | only Android 16 was used |
| Phone without a magnetic sensor | NOT RUN | the app shows a message; Google Play hides it from such phones |

## Memory

56 MB (total PSS), measured once with `dumpsys meminfo` on the emulator with a test build. Google measures its own figures on real phones.

## Still to do by people

- Outdoors, away from cars and metal, compare with a street or building whose direction you know from a map
- Do the same next to an iPhone or a real compass
- Turn on "Show the Sun" and check it against the real Sun. Never look straight at the Sun.
- Save a place, walk 200 m away and let the compass lead you back
- Hold the phone flat, then upright, and check that the heading stays
- Put a magnet near the phone and look for the warning
- Refuse location and use the compass
- Try all looks, in bright sun and in the dark
