<div align="center">

<br />

# FOUNDATION PREFERENCES

Реактивное типобезопасное хранилище настроек с аппаратным шифрованием Android Keystore и кроссплатформенными бэкендами для Compose Multiplatform.

<br />

<img src="https://img.shields.io/badge/status-stable-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/version-1.1.6-09090b?style=for-the-badge&labelColor=000000" height="24" />
<img src="https://img.shields.io/badge/platform-Android_%7C_Desktop_%7C_iOS_%7C_Web-09090b?style=for-the-badge&labelColor=000000" height="24" />

<br />
</div>

---

### О модуле

Модуль **`:foundation-preferences`** реализует реактивное, типобезопасное хранилище настроек приложения с поддержкой Kotlinx Serialization, прямого сбора состояния в Composable-функциях (`.collect()`) и прозрачного сквозного шифрования (AES-256 GCM) для конфиденциальных данных.

#### Ключевые возможности

* **Декларативное объявление настроек** — делегаты свойств `boolean`, `string`, `int`, `model<T>`.
* **Реактивность из коробки** — удобный сбор значений в UI через `collect()` или `observe()` как `Flow<T?>`.
* **Аппаратное шифрование (Android Keystore)** — `AndroidPreferenceEncryptor` использует аппаратные ключи безопасности без утечек в незашифрованный SharedPreferences.
* **Кроссплатформенность** — Android (`SharedPreferences`), iOS (`NSUserDefaults`), Desktop (`Preferences`), Web (`localStorage`).
* **Встроенное кэширование** — быстрый доступ к свойствам в памяти без задержек дискового ввода-вывода.

### Подключение

```kotlin
implementation("app.what.foundation:foundation-preferences:1.1.6")
```

### Пример использования

```kotlin
@Serializable
data class AccountSettings(
    val serverUrl: String = "https://api.example.com",
    val autoSync: Boolean = true
)

object AppPreferences : PreferenceStorage(
    storage = createPlatformKeyValueStorage(),
    encryptor = createPlatformEncryptor() // опционально для шифрования
) {
    var authToken by string("auth_token", defaultValue = "", isEncrypted = true)
    var account by model("account_info", defaultValue = AccountSettings())
    var isDarkTheme by boolean("dark_theme", defaultValue = false)
}

@Composable
fun SettingsScreen() {
    val isDark by AppPreferences::isDarkTheme.collect()
    val account by AppPreferences::account.collect()

    Switch(
        checked = isDark ?: false,
        onCheckedChange = { AppPreferences.isDarkTheme = it }
    )
}
```

<br />

<div align="center">
<sub>© WHAT Technologies. Модуль экосистемы Compose Foundation.</sub>
</div>
