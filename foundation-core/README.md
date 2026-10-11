<div align="center">

<br />

# FOUNDATION CORE

Архитектурное ядро, базовый MVI-контроллер UIController, аудит логов AppLogger, платформенные абстракции и базовые утилиты для Compose Multiplatform.

<br />

<img src="https://img.shields.io/badge/status-stable-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/version-1.1.6-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/platform-Android_%7C_Desktop_%7C_iOS_%7C_Web-09090b?style=for-the-badge&labelColor=000000" height="24" />

<br />
</div>

---

### О модуле

Модуль **`:foundation-core`** содержит базовый архитектурный фундамент, общий для всех модулей и приложений WHAT Technologies. Он предоставляет стандартизированный контракт MVI-архитектуры (`UIController`), систему реактивного логирования (`AppLogger`), платформонезависимые утилиты времени, корутин, сохранения файлов и аналитики.

#### Ключевые возможности

* **MVI UIController** — строгая однонаправленная архитектура: StateFlow для состояния, буферизированный Channel для однократных событий (Action/Effect), типобезопасный `obtainEvent`.
* **Эргономичный сбор состояния** — методы `collectStates()` и `CollectAction { }` с автоматической привязкой к `Lifecycle.State.STARTED`.
* **Система аудита AppLogger** — реактивный логгер `AppLogger.Auditor` с ограничением памяти (кольцевой буфер), экспортом логов и интеграцией в UI.
* **RemoteState** — стандартный контракт состояний асинхронной загрузки данных (`Idle`, `Loading`, `Success`, `Error`, `Empty`).
* **Кроссплатформенные утилиты** — `Platform`, `currentTimeMillis`, `measureTime`, `retry`, `DispatchersIO`.

### Подключение

```kotlin
implementation("app.what.foundation:foundation-core:1.1.6")
```

### Пример использования

#### Реализация MVI-контроллера

```kotlin
data class ProfileState(val name: String = "", val isLoading: Boolean = false)
sealed interface ProfileAction { data class ShowToast(val message: String) : ProfileAction }
sealed interface ProfileEvent { data object Load : ProfileEvent }

class ProfileController : UIController<ProfileState, ProfileAction, ProfileEvent>(ProfileState()) {
    override fun obtainEvent(viewEvent: ProfileEvent) {
        when (viewEvent) {
            is ProfileEvent.Load -> {
                updateState { copy(isLoading = true) }
                // логика загрузки...
                emitAction(ProfileAction.ShowToast("Профиль загружен"))
            }
        }
    }
}
```

#### Использование в Composable-экране

```kotlin
@Composable
fun ProfileScreen(controller: ProfileController) {
    val state by controller.collectStates()

    controller.CollectAction { action ->
        when (action) {
            is ProfileAction.ShowToast -> showSnackbar(action.message)
        }
    }

    if (state.isLoading) {
        CircularProgressIndicator()
    } else {
        Text("Пользователь: ${state.name}")
    }
}
```

<br />

<div align="center">
<sub>© WHAT Technologies. Модуль экосистемы Compose Foundation.</sub>
</div>
