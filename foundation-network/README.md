<div align="center">

<br />

# FOUNDATION NETWORK

Потокобезопасный инспектор сетевых запросов, реактивный мониторинг доступности интернета и плагин для Ktor в Compose Multiplatform.

<br />

<img src="https://img.shields.io/badge/status-stable-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/version-1.1.6-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/platform-Android_%7C_Desktop_%7C_iOS_%7C_Web-09090b?style=for-the-badge&labelColor=000000" height="24" />

<br />
</div>

---

### О модуле

Модуль **`:foundation-network`** предоставляет инструменты для мониторинга состояния сетевого подключения и перехвата сетевого трафика. Включает плагин для Ktor HTTP Client (`NetworkMonitorPlugin`), потокобезопасный буфер истории сетевых запросов с защитой от переполнения памяти и автоматическую санитизацию конфиденциальных заголовков.

#### Ключевые возможности

* **Мониторинг сети** — реактивный `NetworkMonitor.isNetworkAvailable` (`StateFlow<Boolean>`) для мгновенного отслеживания онлайн/офлайн статуса.
* **Инспектор трафика Ktor** — перехват запросов и ответов с кодами ошибок, размерами полезной нагрузки и временем отклика.
* **Безопасность данных** — автоматическая маскировка приватных заголовков (`Authorization`, `Cookie`, `Token`).
* **Защита от OOM** — настраиваемый кольцевой буфер `maxMemoryLogs` для предотвращения утечек памяти при интенсивных сетевых нагрузках.
* **Кроссплатформенная загрузка файлов** — утилиты для скачивания бинарных файлов и APK с отслеживанием прогресса.

### Подключение

```kotlin
implementation("app.what.foundation:foundation-network:1.1.6")
```

### Пример использования

```kotlin
val httpClient = HttpClient {
    install(NetworkMonitor.Plugin) {
        maxMemoryLogs = 200
        sanitizeHeaders = listOf("Authorization", "Cookie", "X-Auth-Token")
    }
}

@Composable
fun NetworkStatusBanner() {
    val isOnline by NetworkMonitor.isNetworkAvailable.collectAsState()

    if (!isOnline) {
        Box(modifier = Modifier.fillMaxWidth().background(Color.Red)) {
            Text("Отсутствует подключение к сети", color = Color.White)
        }
    }
}
```

<br />

<div align="center">
<sub>© WHAT Technologies. Модуль экосистемы Compose Foundation.</sub>
</div>
