# ZoneHUD Patch (split-package fix) — 20250824_112303

Что сделано:
- Удалён из ZoneHUD дублирующий пакет `emirslav.zonecore/**` (если он присутствовал).
- В `build.gradle` добавлены исключения, чтобы пакет `emirslav.zonecore/**` никогда не попадал в jar.
- Удалён `module-info.java` (если был), чтобы избежать строгих модульных конфликтов.

Сборка:
1) Собери ZoneCore отдельно (его jar нужен в рантайме).
2) В папке ZoneHUD: `gradlew build` (Windows) или `./gradlew build`.
3) Помести оба jar (ZoneCore и ZoneHUD) в папку `mods` клиента/сервера.
