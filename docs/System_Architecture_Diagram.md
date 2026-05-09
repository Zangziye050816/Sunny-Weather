# SunnyWeather - System Architecture Diagram

```mermaid
graph TB
    subgraph UI["UI Layer (Presentation Layer)"]
        A1[MainActivity]
        A2[WeatherActivity]
        A3[PlaceFragment]
        A4[PlaceAdapter]
        A5[SavedCityAdapter]
        A6[Layout XMLs]
    end

    subgraph ViewModel["ViewModel Layer"]
        B1[WeatherViewModel]
        B2[PlaceViewModel]
        B1 -- LiveData --> A2
        B2 -- LiveData --> A3
    end

    subgraph Repository["Repository Layer (Unified Data Entry)"]
        C1[Repository]
        C1 -- Suspend Function --> B1
        C1 -- Suspend Function --> B2
    end

    subgraph Network["Network Layer"]
        D1[ServiceCreator\nRetrofit Singleton]
        D2[WeatherService\nWeather API]
        D3[PlaceService\nCity Search API]
        D4[SunnyWeatherNetwork\nCoroutine Wrapper]
        D1 --> D2
        D1 --> D3
        D4 --> D2
        D4 --> D3
    end

    subgraph LocalStorage["Local Storage Layer"]
        E1[(Room Database\nWeatherEntity)]
        E2[WeatherDao]
        E3[WeatherDatabase]
        E4[(SharedPreferences\nPlaceDao)]
    end

    subgraph DataSource["Data Source (Caiyun Weather API)"]
        F1[Realtime Weather API\nrealtime.json]
        F2[Daily Forecast API\ndaily.json]
        F3[City Search API\nplace?query=]
    end

    C1 --> D4
    C1 --> E2
    D4 --> D1
    E2 --> E3
    E3 --> E1
    D2 --> F1
    D2 --> F2
    D3 --> F3

    subgraph Model["Data Model Layer (Model)"]
        M1[PlaceResponse]
        M2[RealtimeResponse]
        M3[DailyResponse]
        M4[Weather.kt]
        M5[Sky.kt\nSkycon Mapping]
        M6[WeatherEntity\nRoom Entity]
    end

    subgraph Utils["Utilities / Extensions"]
        T1[TypeConverters\nGson Conversion]
        T2[DateConverter]
        T3[AirQualityConverter]
        T4[LifeIndexConverter]
    end
```

## Data Flow

```mermaid
sequenceDiagram
    participant U as User / UI
    participant VM as ViewModel
    participant R as Repository
    participant N as Network Layer (Retrofit)
    participant DB as Room Cache
    participant API as Caiyun Weather API

    U->>VM: Input city / Pull to refresh
    VM->>R: refreshWeather(lng, lat)
    R->>N: Concurrent request: realtime + daily
    N->>API: HTTPS Request
    API-->>N: JSON Response
    N-->>R: RealtimeResponse + DailyResponse
    R->>DB: saveWeather() write cache
    R-->>VM: Result<Weather>
    VM-->>U: LiveData updates UI

    Note over R,DB: Fallback strategy on network failure
    R->>DB: getCachedWeather() read cache
    DB-->>R: WeatherEntity?
    R-->>VM: Result.success(cached data)
```

## Tech Stack

| Layer | Technology |
|-------|------------|
| UI | Activity / Fragment / ViewBinding / RecyclerView |
| Architecture | MVVM + LiveData + Kotlin Coroutines |
| Network | Retrofit2 + Gson Converter |
| Local Storage | Room (SQLite) + SharedPreferences |
| Refresh | SwipeRefreshLayout |
| Side Menu | DrawerLayout |
| Weather Data Source | Caiyun Weather API v2.5 |
