# FileBot — Spring Boot REST API + Prometheus & Grafana

Refaktoryzacja projektu `matsadowski/filebot` z aplikacji CLI (Java 16) do **Spring Boot 3.4 / Java 21** z:
- REST API oraz dokumentacją **OpenAPI / Swagger UI**
- bezpiecznym katalogiem roboczym (*sandbox*) z ochroną przed path traversal oraz trybem `dryRun`
- poprawionymi błędami z oryginału (bezpieczne parsowanie dat `DateTimeFormatter` zamiast współdzielonego `SimpleDateFormat`, brak cichego fallbacku do `DELETE` / `EXTENSION_IS_NOT` dla nieznanych reguł, poprawne pobieranie rozszerzenia z nazwy pliku)
- monitoringiem **Actuator + Micrometer + Prometheus + Grafana** (gotowy dashboard metryk)
- centralnym zbieraniem i przeszukiwaniem logów w stylu Kibany: **Spring Boot structured JSON logs (Logstash) + Promtail + Loki + Grafana Logs Explorer**
- zestawem testów jednostkowych, integracyjnych (`MockMvc`) oraz gotową kolekcją **Postman** z asercjami `pm.test`

## Uruchomienie całego stosu (Docker Compose)

```bash
docker compose up --build -d
```

Usługi:
- **FileBot REST API**: `http://localhost:8080`
- **Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **Actuator Health**: `http://localhost:8080/actuator/health`
- **Prometheus Metrics**: `http://localhost:8080/actuator/prometheus`
- **Prometheus UI**: `http://localhost:9090`
- **Loki API**: `http://localhost:3100`
- **Grafana UI**: `http://localhost:3000` (dashboardy w folderze *FileBot*: *FileBot Service Overview* oraz *FileBot Logs Explorer (Loki)*; konto lokalne `admin` / `admin` oraz podgląd anonimowy `Viewer`)

## Najważniejsze endpointy

| Metoda | Endpoint | Opis |
|--------|----------|------|
| `GET` | `/api/v1/info` | Metadane aplikacji, obsługiwane reguły i akcje |
| `GET` | `/api/v1/filebot/rules/default` | Przykładowa konfiguracja reguł JSON |
| `GET` | `/api/v1/files?subDir=.` | Lista plików w katalogu sandbox |
| `POST` | `/api/v1/files` | Tworzy plik testowy (opcjonalnie z `lastModified` w formacie `yyyyMMdd`) |
| `POST` | `/api/v1/files/seed` | Dodaje 5 przykładowych plików do szybkiego testowania |
| `DELETE` | `/api/v1/files?path=...` lub `?all=true` | Usuwa pojedynczy plik lub czyści cały sandbox |
| `POST` | `/api/v1/filebot/execute` | Wykonuje lub symuluje (`dryRun: true`) reguły |
| `POST` | `/api/v1/filebot/execute-from-file` | Ładuje reguły z pliku JSON (np. `test.json`) i uruchamia |

## Testy

### JUnit 5 + Spring Boot MockMvc
```bash
mvn test
```

### Postman
Zaimportuj do Postmana:
1. `postman/FileBot-API.postman_collection.json`
2. `postman/FileBot-Local.postman_environment.json`

Uruchom całą kolekcję w **Collection Runner** (zawiera 22 żądania z testami `pm.test` dla health check, operacji na plikach, trybu `dryRun`, akcji `copyTo`/`moveTo`/`delete`, obsługi błędów `400`/`404` oraz metryk Prometheus).

## Metryki w Prometheus / Grafana

- `filebot_executions_total` (`mode=live|dry_run`, `status=success|error`)
- `filebot_execution_duration_seconds` (`mode=live|dry_run`)
- `filebot_files_scanned_total`
- `filebot_files_matched_total` (`script`, `action`)
- `filebot_files_unmatched_total`
- `filebot_actions_total` (`action=delete|moveTo|copyTo`, `mode`, `status`)
- `filebot_matcher_evaluations_total` (`rule`, `matched`)
- `filebot_workspace_files_count`, `filebot_workspace_total_bytes`
- `filebot_errors_total` (`exception`)
- Standardowe metryki Spring Boot HTTP (`http_server_requests_seconds_*`) i JVM (`jvm_memory_*`, `process_cpu_usage`)
