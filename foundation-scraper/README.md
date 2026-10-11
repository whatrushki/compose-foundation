<div align="center">

<br />

# FOUNDATION SCRAPER

Мультиплатформенный HTML/XML скрапер и парсер документов для Kotlin Multiplatform на базе легковесного Ksoup-lite.

<br />

<img src="https://img.shields.io/badge/status-stable-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/version-1.1.6-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/platform-Android_%7C_Desktop_%7C_iOS_%7C_Web-09090b?style=for-the-badge&labelColor=000000" height="24" />

<br />
</div>

---

### О модуле

Модуль **`:foundation-scraper`** предоставляет унифицированный интерфейс для извлечения данных из веб-страниц, таблиц и документов в кроссплатформенной среде.

Работает идентично на Android, Desktop, iOS и в WebAssembly без зависимостей от JVM-специфичного Jsoup.

#### Ключевые возможности

* **CSS-селекторы и DOM-дерево** — удобный поиск элементов (`selectFirst`, `select`, `getElementsByClass`, `attr`, `text`).
* **Очистка и нормализация текста** — автоматическое удаление неразрывных пробелов (`&nbsp;`), нормализация переносов строк и экранированных сущностей.
* **Интеграция с Okio и Ktor** — парсинг потоков байтов, буферов и строковых ответов.

### Подключение

```kotlin
implementation("app.what.foundation:foundation-scraper:1.1.6")
```

### Пример использования

```kotlin
val html = "<div class='student-card'><span class='name'>Иван Иванов</span></div>"
val document = Ksoup.parse(html)
val name = document.selectFirst(".student-card .name")?.text().orEmpty()
```

<br />

<div align="center">
<sub>© WHAT Technologies. Модуль экосистемы Compose Foundation.</sub>
</div>
