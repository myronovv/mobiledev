# Battery Storage — мобільний застосунок моніторингу системи накопичення енергії

Розрахунково-графічна робота з дисципліни «Розробка програмного забезпечення мобільних пристроїв»
(КПІ ім. Ігоря Сікорського). **Варіант 10 — Система накопичення енергії (Battery Storage).**

Виконав: Миронов Глєб Романович, група ТВ-31  
Репозиторій: https://github.com/myronovv/mobiledev/tree/main/RGRТВ-31_Миронов_Глєб

## Функціональні модулі (5 завдань варіанту)

| № | Модуль | Екран | Ключові класи |
|---|--------|-------|---------------|
| 1 | Моніторинг стану BESS у реальному часі та керування режимом | `Монітор` | `MonitorViewModel`, `SimulatedTelemetryController`, `BatterySimulator` |
| 2 | Розрахунок енергетичних параметрів (енергія, автономність, час заряду, C-rate) | `Розрах.` | `CalculatorViewModel`, `BatteryCalculator` |
| 3 | Журнал телеметрії (Room) з графіками та енергобалансом | `Журнал` | `HistoryViewModel`, `HistoryAnalyzer` |
| 4 | Оптимальний графік заряду/розряду за цінами ринку (Retrofit, динамічне програмування) | `Графік` | `ScheduleViewModel`, `TariffRepositoryImpl`, `ScheduleOptimizer` |
| 5 | Тривоги та оцінка стану здоров'я батареї (SoH) | `Тривоги` | `AlarmsViewModel`, `AlarmEvaluator`, `HealthEstimator` |

## Технології

Kotlin 2.0 · Jetpack Compose (Material 3) · Navigation Compose · MVVM (ViewModel + StateFlow) ·
Kotlin Coroutines/Flow · Room 2.6 (KSP) · Retrofit 2.11 + OkHttp + Gson · Gradle Version Catalog ·
JUnit 4, kotlinx-coroutines-test, Robolectric, Compose UI Test, MockWebServer, Roborazzi.

`minSdk = 24`, `targetSdk = compileSdk = 34`, JDK 17+.

## Архітектура

![Архітектура](docs/diagrams/architecture.png)

```
app/src/main/java/ua/kpi/batterystorage/
├── di/            AppContainer — ручне DI
├── domain/        моделі, інтерфейси репозиторіїв, бізнес-логіка (чистий Kotlin)
├── data/          Room (local), Retrofit (remote), реалізації репозиторіїв, симулятор телеметрії
├── ui/            Compose-екрани + ViewModel, навігація, тема, компоненти
└── util/          форматування
```

Зовнішнє API: [Energy-Charts](https://api.energy-charts.info/) (Fraunhofer ISE), ціни ринку
«на добу наперед» для зон PL, HU, SK, RO, DE-LU. Без мережі застосунок бере ціни з кешу Room,
а якщо кешу немає — з типового добового профілю.

## Збірка та запуск

```bash
./gradlew assembleDebug            # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest        # 80 тестів: unit, інтеграційні (Room, Retrofit), UI (Compose), E2E
./gradlew recordRoborazziDebug     # оновити скріншоти екранів у docs/screenshots
```

Або відкрийте проєкт в Android Studio і запустіть конфігурацію `app` на емуляторі / пристрої.

## Скріншоти

| Моніторинг | Журнал | Графік заряду | Тривоги |
|---|---|---|---|
| ![](docs/screenshots/01_monitor.png) | ![](docs/screenshots/05_history.png) | ![](docs/screenshots/06_schedule.png) | ![](docs/screenshots/08_alarms.png) |
