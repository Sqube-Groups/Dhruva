# Dhruva: Google Play policies

Checked on 26 December 2026 against Google's pages. PASS is our own reading. Only Google's review can approve the app.

| Policy | Status | Notes |
|---|---|---|
| Target API | PASS | [Target API level](https://support.google.com/googleplay/android-developer/answer/11926878) |
| Payments | NOT APPLICABLE | this app sells nothing. [Payments policy](https://support.google.com/googleplay/android-developer/answer/9858738) |
| Privacy policy | PENDING | In the app and ready for https://sqube.in/privacy/dhruva/ |
| User data | PASS | matches DATA_SAFETY_DECLARATION.md |
| Ads | NOT APPLICABLE | none |
| Accounts and account deletion | NOT APPLICABLE | no accounts |
| Families | NOT APPLICABLE | if you choose ages 13 and over |
| Intellectual property | PASS | own icon; Outfit font (Open Font License); magnetic model by NOAA and BGS, public domain |
| Health, finance, news, government, AI content | NOT APPLICABLE | none |

## Risks

| Risk | What can happen | What to do |
|---|---|---|
| Low | People may expect more accuracy than their phone has. | The app shows the state of the sensor and warns about magnets. The listing says it depends on the phone. Never promise "as accurate as an iPhone". |
| Low | There are many compass apps. | Stress what is different: no ads, no internet, saved places, checks its own accuracy. |
| Low | Google now asks for verified developers and registered app IDs also for apps shared outside Google Play. It began in four countries on 30 September 2026 and becomes worldwide during 2027. | After your identity check, register the app ID and the signing key you use for APKs on GitHub, when Play Console offers it. |

## Rules that changed or will change

- 31 August 2026: new apps must target API 36. [Target API level](https://support.google.com/googleplay/android-developer/answer/11926878)
- 1 February 2027: updates without 16 KB page support are blocked. [16 KB page sizes](https://developer.android.com/guide/practices/page-sizes)
- 15 February 2027: memory limits, and code shrinking for large apps. [Quality requirements from 15 February 2027](https://support.google.com/googleplay/android-developer/answer/19029379)
