<div align="center">

<br />

# COMPOSE FOUNDATION UMBRELLA

Мета-пакет (Umbrella), объединяющий все модули экосистемы Compose Foundation в единую транзитивную зависимость.

<br />

<img src="https://img.shields.io/badge/status-stable-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/version-1.1.6-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/platform-Android_%7C_Desktop_%7C_iOS_%7C_Web-09090b?style=for-the-badge&labelColor=000000" height="24" />

<br />
</div>

---

### О модуле

Модуль **`:compose-foundation`** представляет собой единую входную точку в экосистему библиотек WHAT Technologies. Он транзитивно экспортирует через `api(...)` все ключевые модули, избавляя от необходимости подключать каждый компонент по отдельности.

#### Включенные модули

* **`foundation-core`** — архитектурное ядро, MVI `UIController`, логирование и платформенные утилиты.
* **`foundation-state`** — реактивные хуки состояния (`useState`, `useChange`, `useInterval`) и контроллеры окон.
* **`foundation-preferences`** — реактивное хранилище настроек с аппаратным шифрованием Keystore.
* **`foundation-ui`** — дизайн-система, темы, каталог иконок `WHATIcons` и адаптивные UI-компоненты.
* **`foundation-navigation`** — типобезопасная модульная навигация, нижние панели и глобальные диалоги.
* **`foundation-network`** — реактивный мониторинг доступности сети и сетевой инспектор Ktor.
* **`foundation-updater`** — автообновление через GitHub Releases для всех платформ.
* **`foundation-crash`** — перехватчик сбоев приложения и информативный экран отчета об ошибке.
* **`foundation-scraper`** — мультиплатформенный парсер HTML-страниц на базе Ksoup.
* **`foundation-healthcheck`** — мониторинг статуса и задержки внешних API-сервисов.
* **`foundation-delivery`** — координатор доставки данных и кэширования.
* **`foundation-firebase`** (Android) — фасад для Crashlytics и Analytics.
* **`foundation-updater-rustore`** (Android) — автообновления через официальный RuStore SDK.

### Подключение

```kotlin
implementation("app.what.foundation:compose-foundation:1.1.6")
```

<br />

<div align="center">
<sub>© WHAT Technologies. Мета-пакет экосистемы Compose Foundation.</sub>
</div>
