<div align="center">

<br />

# FOUNDATION NAVIGATION

Типобезопасная мультиплатформенная навигация, реактивный контекст, контроллеры стековых диалогов, модальных шторок и адаптивных панелей для Compose Multiplatform.

<br />

<img src="https://img.shields.io/badge/status-stable-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/version-1.1.6-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/platform-Android_%7C_Desktop_%7C_iOS_%7C_Web-09090b?style=for-the-badge&labelColor=000000" height="24" />

<br />
</div>

---

### О модуле

Модуль **`:foundation-navigation`** решает задачу гибкой навигации в KMP/CMP-приложениях без использования тяжеловесных рефлексивных фреймворков и без привязки к исключительно мобильным концепциям.

Обеспечивает единый навигационный стек, реактивный `RootNavigationContext`, декларативную регистрацию экранов через `Registry` / `NavigationFeatureProvider`, а также вложенную навигацию для адаптивных интерфейсов (нижние панели `BottomNavBar`, боковые рейлы для десктопа/веба, стековые диалоги и модальные шторки).

#### Ключевые возможности

* **Регистрация без рефлексии** — регистрация обработчиков маршрутов `register(Route::class) { Screen(it) }`.
* **Реактивный контекст** — `RootNavigationContext` с поддержкой динамического обновления параметров (авторизация, текущее учреждение, профиль).
* **Стековые диалоги и шторки** — `ProvideGlobalDialog`, `ProvideGlobalSheet`, `StackDialogController`, `StackSheetController`.
* **Адаптивные навигационные панели** — готовый компонент `BottomNavBar` с поддержкой бейджей, индикаторов и переходов между экранами.

### Подключение

```kotlin
implementation("app.what.foundation:foundation-navigation:1.1.6")
```

### Пример использования

```kotlin
@Serializable
data class ProfileRoute(val userId: String) : NavProvider()

val appRegistry: Registry = {
    register(ProfileRoute::class) { route -> ProfileScreen(route.userId) }
}

@Composable
fun App() {
    ProvideGlobalDialog {
        ProvideGlobalSheet {
            NavigationHost(
                start = ProfileRoute("admin"),
                registry = appRegistry
            )
        }
    }
}
```

<br />

<div align="center">
<sub>© WHAT Technologies. Модуль экосистемы Compose Foundation.</sub>
</div>
