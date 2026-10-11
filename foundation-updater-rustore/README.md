<div align="center">

<br />

# FOUNDATION UPDATER RUSTORE

Адаптер для бесшовного обновления Android-приложений через официальный RuStore In-App Updates SDK.

<br />

<img src="https://img.shields.io/badge/status-stable-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/version-1.1.6-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/platform-Android-09090b?style=for-the-badge&labelColor=000000" height="24" />

<br />
</div>

---

### О модуле

Модуль **`:foundation-updater-rustore`** предоставляет специализированную реализацию `UpdateManager` для Android-приложений, распространяемых через российский магазин приложений RuStore. Он инкапсулирует вызовы RuStore In-App Updates SDK для гибкого и немедленного обновления без необходимости ручного скачивания APK пользователем.

#### Ключевые возможности

* **Нативная интеграция с RuStore SDK** — поддержка гибкого (flexible) и принудительного (immediate) сценариев обновления.
* **Единый контракт `UpdateManager`** — прозрачная замена или дополнение к `GitHubUpdateManager` в зависимости от источника установки.
* **Автоматическое определение источника** — применение логики RuStore только для сборок, установленных из соответствующего стора.

### Подключение

```kotlin
// В блоке androidMain.dependencies:
implementation("app.what.foundation:foundation-updater-rustore:1.1.6")
```

### Пример использования

```kotlin
val ruStoreUpdateManager = RuStoreUpdateManager(context)

ruStoreUpdateManager.checkForUpdates(
    onUpdateAvailable = {
        ruStoreUpdateManager.startUpdateFlow()
    },
    onUpToDate = {
        // Обновления не требуются
    }
)
```

<br />

<div align="center">
<sub>© WHAT Technologies. Модуль экосистемы Compose Foundation.</sub>
</div>
