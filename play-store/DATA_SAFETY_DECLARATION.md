# Dhruva: Data safety answers

For **App content > Data safety**. Rules: [Data safety form](https://support.google.com/googleplay/android-developer/answer/10787469).

| Data | Leaves the phone? | Evidence |
|---|---|---|
| Any personal data | No | Location is used on the phone only. Settings and saved places stay in private storage (`Prefs.java`). There is no internet permission. |

## Answers

| Question | Answer |
|---|---|
| Does your app collect or share any of the required user data types? | No |
| Is all data encrypted in transit? | Not asked. Nothing is sent; the app has no internet permission. |

The app was checked in the source: no analytics, no ads, no advertising ID, no contacts, files, camera or microphone.
