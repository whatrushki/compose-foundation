<div align="center">

<br />

# FOUNDATION UPDATER

Клиент автоматических обновлений через GitHub Releases, менеджер загрузки дистрибутивов и UI диалогов обновления для Compose Multiplatform.

<br />

<img src="https://img.shields.io/badge/status-stable-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/version-1.1.6-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/platform-Android_%7C_Desktop_%7C_iOS_%7C_Web-09090b?style=for-the-badge&labelColor=000000" height="24" />

<br />
</div>

---

### О модуле

Модуль **`:foundation-updater`** решает задачу своевременной доставки обновлений пользователям в обход централизованных магазинов приложений, используя официальный API GitHub Releases. Поддерживает фоновую проверку новых версий, парсинг списка изменений (Release Notes), скачивание с прогрессом и запуск установки на всех поддерживаемых платформах.

#### Ключевые возможности

* **GitHub Releases Integration** — получение последних релизов и ассетов через `GithubUpdateService`.
* **Платформенные менеджеры установки** —
  * Android: `AndroidGitHubDownloader` (фоновое скачивание APK, вызов системного инсталлера `PackageInstaller` / `Intent.ACTION_VIEW`).
  * Desktop (JVM): скачивание установщика (MSI, DMG, DEB) или прямой переход на релиз.
  * iOS: переход по ссылке релиза или App Store.
  * Web (Wasm): уведомление о новой версии с кнопкой принудительного обновления кэша браузера.
* **Готовый UI диалога** — компонент `UpdateView` с отображением версий, списка изменений и кнопкой обновления.
* **Управление источниками установки** — определение канала установки приложения (`AndroidInstallSource`).

### Подключение

```kotlin
implementation("app.what.foundation:foundation-updater:1.1.6")
```

### Пример использования

```kotlin
val updateManager = GitHubUpdateManager(
    owner = "whatrushki",
    repo = "schedule",
    currentVersion = "1.4.0"
)

// Проверка наличия обновлений
updateManager.checkForUpdates(
    onUpdateAvailable = { release ->
        println("Доступна новая версия: ${release.tagName}")
    },
    onUpToDate = {
        println("Приложение актуально")
    }
)
```

<br />

<div align="center">
<sub>© WHAT Technologies. Модуль экосистемы Compose Foundation.</sub>
</div>
