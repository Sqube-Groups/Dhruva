# Dhruva: repository audit

26 December 2026

| Item | Value |
|---|---|
| Application ID | com.sqube.dhruva |
| Version | 1.0 (1) |
| Minimum / target / compile SDK | 26 / 36 / 36 |
| Language | Java 17 |
| Build | Android Gradle Plugin 8.13.2, Gradle 8.14.3 |
| Release signing | own key, 4096-bit RSA |
| Shrinking (R8) | on |

- **Features:** Compass with true north, level, held direction, saved places, Sun, coordinates and height, three looks
- **Background work:** None
- **Storage:** App-private settings, saved places and the rough area (about 1 km). Excluded from backup.
- **Sign-in, server of our own, ads, analytics:** none
- **Libraries:** none

## Permissions

| Permission | Why |
|---|---|
| ACCESS_FINE/COARSE_LOCATION | optional: true north, coordinates, height, saved places, Sun; only while the app is open |

## Online services

| Service | For | What it receives |
|---|---|---|
| None | - | the app has no internet permission |

## Problems found and fixed

| Problem | Severity | Fix |
|---|---|---|
| Drawing the dial used almost a whole processor core | Medium | Plate and dial are drawn once and only turned |

## Left as it is

- The screen stays upright on phones. On tablets it turns, and the compass follows.
- Texts are in English only.
