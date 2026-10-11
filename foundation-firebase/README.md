<div align="center">

<br />

# FOUNDATION FIREBASE

Мультиплатформенный фасад и Android-реализация трекинга аналитики и репортинга сбоев через Firebase Crashlytics и Firebase Analytics.

<br />

<img src="https://img.shields.io/badge/status-stable-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/version-1.1.6-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/platform-Android-09090b?style=for-the-badge&labelColor=000000" height="24" />

<br />
</div>

---

### О модуле

Модуль **`:foundation-firebase`** реализует контракты `AnalyticsTracker` и `CrashReporter` из модуля `:foundation-core`, подключая нативные SDK Firebase Analytics и Firebase Crashlytics для Android. Позволяет общему коду собирать события и отправлять исключения без прямой зависимости от сервисов Google.

#### Ключевые возможности

* **`FirebaseAnalyticsTracker`** — логирование событий, параметров экранов и пользовательских свойств.
* **`FirebaseCrashReporter`** — отправка необработанных и пойманных исключений в консоль Firebase Crashlytics с кастомными ключами и логами.
* **Слабая связность** — ядро приложения оперирует абстракциями `Analytics` и `CrashReporter`, что позволяет легко отключать Firebase на платформах без Google Play Services.

### Подключение

```kotlin
// В блоке androidMain.dependencies:
implementation("app.what.foundation:foundation-firebase:1.1.6")
```

### Пример использования

```kotlin
// В коде инициализации Android Application:
val analyticsTracker = FirebaseAnalyticsTracker(context)
val crashReporter = FirebaseCrashReporter()

Analytics.initialize(analyticsTracker)
CrashReporter.initialize(crashReporter)

// В общем KMP-коде:
Analytics.track("open_screen", mapOf("name" to "Schedule"))
CrashReporter.recordException(Exception("Не удалось обновить расписание"))
```

<br />

<div align="center">
<sub>© WHAT Technologies. Модуль экосистемы Compose Foundation.</sub>
</div>
