<div align="center">

<br />

# FOUNDATION UI

Библиотека компонентов дизайн-системы, векторные иконки WHATIcons, динамические темы оформления, анимации и экраны настроек для Compose Multiplatform.

<br />

<img src="https://img.shields.io/badge/status-stable-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/version-1.1.6-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/platform-Android_%7C_Desktop_%7C_iOS_%7C_Web-09090b?style=for-the-badge&labelColor=000000" height="24" />

<br />
</div>

---

### О модуле

Модуль **`:foundation-ui`** содержит графические примитивы, темы оформления и компоненты дизайн-системы приложений WHAT Technologies. Включает унифицированную тему `WHATTheme`, динамические цветовые схемы `DynamicTheme`, каталог векторных иконок `WHATIcons` и готовые модули визуальных эффектов (жидкие градиенты, блюр, шиммер).

#### Ключевые возможности

* **Дизайн-система и темы** — `WHATTheme`, поддержка светлой и темной темы, динамические цветовые акценты `DynamicTheme` с поддержкой Material You на Android 12+.
* **Каталог векторных иконок WHATIcons** — оптимизированные векторные иконки (`Building`, `News`, `Features`, `Logs`, `Network`, `Terminal`, `CloudSync`, `ApkInstall` и десятки других).
* **Готовые UI-компоненты** — `SearchBox`, `StyledTextField`, `SegmentChoiceTab`, `Toggle`, `ShareButton`, `AppPullToRefresh`, `Gap`, `BeautifulClick`, `PolicyView`.
* **Эффекты и анимации** — `LiquidBackground`, `ShapesBackground`, `Shimmer`, `BlurSupport`, `InfiniteWiggle`, `InfiniteJumping`.
* **Готовые экраны и элементы настроек** — `BaseSettingView`, `SwitchSetting`, `InputSetting`, `MultiChoiceSetting`, `SheetSetting`.

### Подключение

```kotlin
implementation("app.what.foundation:foundation-ui:1.1.6")
```

### Пример использования

```kotlin
@Composable
fun App() {
    WHATTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            LiquidBackground() // Плавный анимированный фон

            Column(modifier = Modifier.padding(16.dp)) {
                SearchBox(
                    value = "",
                    onValueChange = {},
                    placeholder = "Поиск..."
                )

                Gap(12.dp)

                Icon(
                    imageVector = WHATIcons.Building,
                    contentDescription = "Здание"
                )
            }
        }
    }
}
```

<br />

<div align="center">
<sub>© WHAT Technologies. Модуль экосистемы Compose Foundation.</sub>
</div>
