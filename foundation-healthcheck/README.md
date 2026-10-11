<div align="center">

<br />

# FOUNDATION HEALTHCHECK

Мониторинг доступности, диагностика сетевых эндпоинтов, замер задержки (RTT/Latency) и UI-индикаторы статуса серверов для Compose Multiplatform.

<br />

<img src="https://img.shields.io/badge/status-stable-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/version-1.1.6-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/platform-Android_%7C_Desktop_%7C_iOS_%7C_Web-09090b?style=for-the-badge&labelColor=000000" height="24" />

<br />
</div>

---

### О модуле

Модуль **`:foundation-healthcheck`** предназначен для постоянного или периодического контроля состояния внешних API, серверов учебных заведений и облачных сервисов.

Позволяет заранее определять недоступность сервиса, переключаться на оффлайн-кэш или показывать пользователю информативные баннеры с предупреждением о сбое на стороне провайдера.

#### Ключевые возможности

* **Периодический пинг эндпоинтов** — настраиваемые интервалы проверки и таймауты.
* **Замер RTT/Latency** — измерение качества сетевого соединения до конкретного сервиса.
* **UI-компоненты статуса** — готовые индикаторы доступности для интеграции в тулбары и настройки.

### Подключение

```kotlin
implementation("app.what.foundation:foundation-healthcheck:1.1.6")
```

<br />

<div align="center">
<sub>© WHAT Technologies. Модуль экосистемы Compose Foundation.</sub>
</div>
