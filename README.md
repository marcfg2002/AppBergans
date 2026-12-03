# 🏰 Bergants — App for a colla castellera

Android app to run the day-to-day life of **Bergants**, a *colla castellera* (Catalan human-tower team): rehearsals, performances, members, transport and news, all in one place.

<p>
  <a href="https://play.google.com/store/apps/details?id=cat.copernic.bergants"><img src="https://img.shields.io/badge/Google_Play-Published-414141?style=for-the-badge&logo=googleplay&logoColor=white" alt="Google Play" /></a>
  <img src="https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Firebase-DD2C00?style=for-the-badge&logo=firebase&logoColor=white" alt="Firebase" />
  <img src="https://img.shields.io/badge/Android-SDK_36-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android SDK 36" />
</p>

> School team project (2022–2023), published on Google Play and later modernized to current Android tooling.

---

## ✨ Features

| Area | What you can do |
|---|---|
| 🔐 **Accounts & roles** | Firebase login, password recovery, and two experiences: **administrator** (manages everything) and **member** (checks and confirms) |
| 🗓️ **Rehearsals** (*assajos*) | Create, edit and view rehearsals with date, time, place and topic |
| ✅ **Attendance** | Members answer **"Vinc / No vinc"** to every rehearsal and performance, with live counts. Admins see who is coming, **sorted by shoulder height** to plan the *pinyes* |
| 🎪 **Performances** (*actuacions*) | Create and edit performances with an optional coach |
| 🚌 **Coach** | See the coach's meeting point, time and free seats, and **book or cancel a seat** (never over capacity) |
| 🚗 **Car-sharing** | Offer your car (meeting point, outbound time, seats and an optional return trip), edit or delete it, and **join or leave** someone else's car |
| 👥 **Members** | Member directory with photos; admins can add, **edit and delete** members, including the heights used to build the towers (shoulders and hands) |
| 📰 **News** | News feed for the colla, managed by administrators |
| 🔔 **Alerts** | Notifications for new rehearsals, performances and news while the app is open, each switchable in Settings |
| ⭐ **Reviews** | Google Play in-app review prompt |
| 🌍 **Languages** | Catalan, Spanish and English; phone and tablet layouts |

## 🛠️ Tech stack

- **Language:** Kotlin
- **UI:** XML layouts with ViewBinding, Material Components, Shimmer loading placeholders
- **Navigation:** Jetpack Navigation Component with Safe Args
- **Backend:** Firebase Authentication, Cloud Firestore, Realtime Database and Cloud Storage (member photos)
- **Async:** Kotlin Coroutines (`await()` on Firebase tasks)
- **Images:** Coil
- **Docs:** Dokka (KDoc comments throughout the code, in Catalan)

## 📁 Project structure

```
app/src/main/java/cat/copernic/bergants/
├── *.kt            Activities and fragments (login, rehearsals, performances, members, news, cars…)
├── Assistencia.kt  "Vinc / No vinc" answers and the admin attendee list
├── Transport.kt    Coach booking and car-sharing list
├── FormulariCotxe.kt  Shared form for adding and editing a car
├── Avisos.kt       Alert preferences and new-content listener
├── adapter/        RecyclerView adapters (admin and member versions)
├── model/          Data models (rehearsal, performance, member, news, bus…)
├── repository/     Firestore access
├── Notificacions.kt  Notification channel and permission-aware notifications
└── ReviewPrompt.kt   Google Play in-app review
```

## 🚀 Run it locally

Requirements: **Android Studio** (Ladybug or newer) and **JDK 17+**.

1. Clone the repository and open it in Android Studio.
2. Let Gradle sync, then run the `app` configuration on an emulator or device (Android 6.0+).

The app connects to the colla's Firebase project through `app/google-services.json`. To use your own backend, create a Firebase project with the package name `cat.copernic.bergants` and replace that file.

## 🗄️ Firestore structure

```
Membres/{email}                         member profile (name, nickname, heights, role, admin…)
Assajos/{title}                         rehearsal
Assajos/{title}/Assistencia/{email}     attendance answer
Actuacions/{title}                      performance
Actuacions/{title}/Assistencia/{email}  attendance answer
Actuacions/{title}/Autocar/{stop}       coach: meeting point, time, seats, passengers[]
Actuacions/{title}/Cotxes/{email}       car: driver, meeting point, times, seats, passengers[]
Noticies/{title}                        news
```

## 🔄 2026 modernization

The original 2023 project no longer built with current tools. It was updated to:

- Android Gradle Plugin 8.13, Gradle 8.14, Kotlin 2.3, Java 17, `compileSdk`/`targetSdk` 36
- Latest AndroidX, Navigation, Material, Coil 2 and Firebase BoM 34
- Google Play **In-App Review** instead of the discontinued `android-rate` library (JCenter shut down)
- Runtime **notification permission** on Android 13+
- Standard Android e-mail validation and manifest clean-up
- **Finished the features that were left unfinished:** attendance, coach booking, car-sharing, member editing and alert settings

## 🔗 Links

- 📱 [Google Play](https://play.google.com/store/apps/details?id=cat.copernic.bergants)
- 🎤 [Final presentation](https://docs.google.com/presentation/d/1cwe0DnMGudOVoACV7nG1An8Cb7lyfdDrcbVcJBAp92k/edit?usp=sharing)
- 🎬 [Promotional video](https://drive.google.com/file/d/1UkoXiKffqM130Sex5cJjaDnf7sHTR8c1/view?usp=sharing)
- 🦊 [Original team repository (GitLab)](https://git.copernic.cat/galindo.palacio.joan/bergants)
