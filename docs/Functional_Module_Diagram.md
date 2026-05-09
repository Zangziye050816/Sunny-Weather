# SunnyWeather - Functional Module Diagram

```mermaid
graph TB
    A[SunnyWeather App] --> B[City Search]
    A --> C[Weather Display]
    A --> D[City Management]
    A --> E[Life Index]
    A --> F[Offline Cache]
    A --> G[Pull-to-Refresh]

    B --> B1[Search by City Name]
    B --> B2[Search Results List]
    B --> B3[Save to Local]

    C --> C1[Real-time Weather]
    C --> C2[Daily Forecast]
    C1 --> C1a[Temperature]
    C1 --> C1b[Weather Icon]
    C1 --> C1c[AQI]
    C2 --> C2a[Daily Temperature Range]
    C2 --> C2b[Weather Icon]

    D --> D1[Saved City List]
    D --> D2[City Filter Search]
    D --> D3[Delete City]
    D --> D4[Switch City]

    E --> E1[Cold Risk]
    E --> E2[Dressing Suggestion]
    E --> E3[UV Index]
    E --> E4[Car Washing]

    F --> F1[Room Local Cache]
    F --> F2[Display Cache Offline]
    F --> F3[Auto Data Update]

    G --> G1[SwipeRefreshLayout]
    G --> G2[Manual Weather Refresh]
```

## Module Description

| Module | Description |
|--------|-------------|
| City Search | Search cities via Caiyun API, display results, support save |
| Weather Display | Real-time temperature, weather condition, AQI; daily forecast |
| City Management | Saved city list, filter, delete, click to switch |
| Life Index | Cold risk, dressing, UV, car washing suggestions |
| Offline Cache | Room database caches weather data, auto-read when offline |
| Pull-to-Refresh | Pull down to trigger network refresh and update weather data |
