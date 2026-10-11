<div align="center">

<br />

# FOUNDATION DELIVERY

Движок удаленной синхронизации, управления версиями кэша и фоновой доставки данных для Compose Multiplatform.

<br />

<img src="https://img.shields.io/badge/status-stable-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/version-1.1.6-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/platform-Android_%7C_Desktop_%7C_iOS_%7C_Web-09090b?style=for-the-badge&labelColor=000000" height="24" />

<br />
</div>

---

### О модуле

Модуль **`:foundation-delivery`** координирует синхронизацию локального кэша приложений с удаленными облачными источниками.

Используется для доставки статических справочников, каталогов групп и преподавателей, а также резервных копий расписания при недоступности серверов учебных заведений.

#### Ключевые возможности

* **ETag и условные запросы** — минимизация трафика при проверке обновлений.
* **Fallback-стратегии** — автоматическое переключение на локальный или облачный резервный источник при ошибках сети.
* **Бесшовная интеграция с `foundation-preferences`** — персистентное сохранение метаданных доставки.

### Подключение

```kotlin
implementation("app.what.foundation:foundation-delivery:1.1.6")
```

<br />

<div align="center">
<sub>© WHAT Technologies. Модуль экосистемы Compose Foundation.</sub>
</div>
