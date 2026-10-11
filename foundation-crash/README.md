<div align="center">

<br />

# FOUNDATION CRASH

Глобальный перехватчик сбоев приложения, защита от циклического перезапуска (Bootloop Guard) и интерактивный экран CrashScreen для Compose Multiplatform.

<br />

<img src="https://img.shields.io/badge/status-stable-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/version-1.1.6-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/platform-Android_%7C_Desktop_%7C_iOS_%7C_Web-09090b?style=for-the-badge&labelColor=000000" height="24" />

<br />
</div>

---

### О модуле

Модуль **`:foundation-crash`** обеспечивает обработку фатальных падений приложения, перехватывая необработанные исключения. Вместо резкого закрытия или системного диалога ОС приложение отображает информативный экран `CrashScreen`, позволяющий пользователю скопировать стек-трейс, просмотреть логи и безопасно перезапустить приложение.

#### Ключевые возможности

* **Глобальный обработчик сбоев `CrashHandler`** — перехватывает необработанные исключения через `Thread.setDefaultUncaughtExceptionHandler`.
* **Защита от циклического перезапуска (Bootloop Guard)** — отслеживает частые последовательные сбои при старте и предлагает безопасный сброс кэша или настроек.
* **Экран ошибки `CrashScreen`** — элегантный UI в фирменном стиле WHAT Technologies с отображением сообщения об ошибке, трассировки стека, кнопками копирования в буфер обмена и перезапуска.
* **Интеграция с `AppLogger`** — автоматическое включение последних строк журнала `AppLogger.Auditor` в отчет о сбое.

### Подключение

```kotlin
implementation("app.what.foundation:foundation-crash:1.1.6")
```

### Пример использования

```kotlin
// В коде инициализации Application (Android / Desktop):
CrashHandler.install { throwable, logs ->
    // Пользовательский колбэк сохранения данных перед перезапуском
    println("Фатальная ошибка перехвачена: ${throwable.message}")
}
```

<br />

<div align="center">
<sub>© WHAT Technologies. Модуль экосистемы Compose Foundation.</sub>
</div>
