# Dhruva

A clear, smooth compass for Android 8.0 and newer. No ads, no account, no tracking, and no internet access. Dhruva is the pole star, the star that shows north.

<p>
<img src="play-store/assets/screenshots/1-brass.png" width="24%" alt="Brass look">
<img src="play-store/assets/screenshots/2-night.png" width="24%" alt="Night look with a held direction and a saved place">
<img src="play-store/assets/screenshots/3-day.png" width="24%" alt="Day look">
<img src="play-store/assets/screenshots/5-red-night.png" width="24%" alt="Red night screen">
</p>

## What it does

- **Heading:** true or magnetic north, held flat or upright, with ticks you can feel and a level.
- **Hold a direction:** tap the dial; it shows how far you are off.
- **Places:** save your car, camp or hotel and the compass points back to it.
- **Coordinates and height above the sea:** copy, share or open in a map app.
- **Checks itself:** warns about magnets and metal, and can show the Sun so that you can compare.
- **Looks:** Night, Day and Brass, plus a red screen for the dark.

## Install

Download the APK from [Sqube apps](https://github.com/Sqube-Groups/apps), open it on your phone, and allow installing from that source when asked.

## How accurate is it?

- The direction comes from the phone's own mix of magnetic, motion and turn sensors. The app can't be better than the sensor in the phone.
- True north uses the World Magnetic Model 2025. The tests compare it with all 100 values NOAA publishes.
- Height is above the sea. Many apps show the raw satellite height, which is about 90 m too low in Bangalore.

## Privacy

The app has no internet permission, so nothing can be sent. Location is optional and only used while the app is open. Settings and places stay on the phone and are left out of backups.

## Build

You need JDK 17, Python 3 and Android SDK 36.

```sh
./gradlew assembleDebug
```

`python3 release.py` runs the tests and checks, then writes the signed bundle and APK to `play-store/artifacts`. It never uploads anything. The signing key stays outside the project, in `~/.android/dhruva-signing`.

## Code

| File | Purpose |
| --- | --- |
| `Angle.java` | Heading at any tilt, smoothing, ticks |
| `Magnetic.java` | World Magnetic Model |
| `Sun.java`, `Text.java` | Sun position, readable numbers |
| `Sensors.java`, `Locator.java` | Sensors and location |
| `DialView.java`, `NumberView.java`, `Look.java` | Dial, heading, colours and font |
| `MainActivity.java`, `Sheet.java`, `Prefs.java` | Screen, pages, saved data |

The font is Outfit, under the SIL Open Font License (`assets/outfit-OFL.txt`). The magnetic model is by NOAA and the British Geological Survey.

## Credits

Developed by [Sqube Groups](https://github.com/Sqube-Groups).

Contributor: Shreenidhi H D ([@ShreenidhiHD](https://github.com/ShreenidhiHD))
