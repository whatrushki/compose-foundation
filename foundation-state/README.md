<div align="center">

<br />

# FOUNDATION STATE

Декларативные реактивные хуки состояния (React-style), отслеживание жизненного цикла и контроллеры модальных окон для Compose Multiplatform.

<br />

<img src="https://img.shields.io/badge/status-stable-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/version-1.1.6-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/platform-Android_%7C_Desktop_%7C_iOS_%7C_Web-09090b?style=for-the-badge&labelColor=000000" height="24" />

<br />
</div>

---

### О модуле

Модуль **`:foundation-state`** предоставляет набор лаконичных и безопасных реактивных примитивов для управления локальным состоянием, сайд-эффектами и модальными окнами в Compose Multiplatform. Он избавляет от громоздких конструкций `remember { mutableStateOf(...) }` и снижает количество boilerplate-кода.

#### Ключевые возможности

* **`useState`** — лаконичное создание мутабельного состояния с поддержкой ключей сброса.
* **`useSave`** — автоматическое сохранение и восстановление состояния через `rememberSaveable`.
* **`useChange`** — реакция на изменение значений с возможностью пропуска начальной композиции (`skipInitial`).
* **`useInterval`** — периодическое выполнение операций только в активном состоянии приложения (Foreground Guard).
* **`DialogController` / `SheetController`** — легковесные контроллеры стековых диалогов и модальных шторок.

### Подключение

```kotlin
implementation("app.what.foundation:foundation-state:1.1.6")
```

### Пример использования

```kotlin
@Composable
fun CounterView() {
    var count by useState(0)

    // Выполняется только при изменении count (не при первой отрисовке)
    useChange(count, skipInitial = true) { current ->
        println("Новое значение: $current")
    }

    // Таймер работает только когда приложение на переднем плане
    val seconds by useInterval(0, delaySeconds = 1) { it + 1 }

    Column {
        Text("Секунды в фокусе: $seconds")
        Button(onClick = { count++ }) {
            Text("Счетчик: $count")
        }
    }
}
```

<br />

<div align="center">
<sub>© WHAT Technologies. Модуль экосистемы Compose Foundation.</sub>
</div>
