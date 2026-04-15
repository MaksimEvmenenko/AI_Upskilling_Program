# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What This Repo Is

A proof-of-concept of an AI-driven SDLC pipeline. A one-line product idea in `input/idea.txt` is processed through a chain of four specialized Claude Code sub-agents, each acting as an SDLC role, producing progressively refined artifacts ending in working code and a review report.

Current idea: fetch a log record from a local DynamoDB table and display its details for incident investigation. Simple local POC — no cloud services.

## Running the Pipeline

Each agent is invoked via the Claude Code sub-agent system using the definitions in `.claude/agents/`. Run them in order, passing the prior artifact as input:

| Step | Agent | Input | Output |
|------|-------|-------|--------|
| 1    | `bd` | `input/idea.txt` | `artifacts/pbis.json` |
| 2    | `architect` | `artifacts/pbis.json` | `artifacts/architecture.json` |
| 3    | `developer` | `artifacts/architecture.json` | `artifacts/project/` (full Gradle project) |
| 4    | `qa` | `src/main/` + `artifacts/pbis.json` | `src/test/` (unit tests) |
| 5    | `reviewer` | `artifacts/project/` + `artifacts/pbis.json` | `artifacts/review_report.md` |

To re-run from a specific stage, edit the relevant input artifact and invoke the corresponding agent. All agents output only their defined format (JSON or code or bullet points) — no prose.

## Agent Contracts

- **bd**: reads `input/idea.txt`, outputs `{ "pbis": [{ "id", "title", "description", "acceptance_criteria" }] }`
- **architect**: reads `pbis.json`, outputs `{ "architecture": { "components": [], "data_model": [], "tech_stack": [] } }`
- **developer**: reads `architecture.json`, writes a full Gradle project to `artifacts/project/` (one class per file, `build.gradle`, `application.yml`)
- **reviewer**: reads all files under `artifacts/project/` + `pbis.json`, outputs markdown with sections: Issues Found / Suggested Improvements / Missing Parts

## Generated Product Architecture

The current pipeline output is a **Java 17 / Spring Boot 3.x log analysis service** backed by DynamoDB. The generated code in `artifacts/generated_code.java` contains all classes concatenated with file-path comments as separators.

**Layer structure:**
- `controller/` — three REST controllers: `LogIngestionController` (`POST /logs`), `LogQueryController` (`GET /logs`), `AnomalyController` (`GET /anomalies`, `GET /anomalies/summary`)
- `service/` — `LogIngestionService`, `LogQueryService`, `AnomalyDetectionService` (scheduled, runs every minute), `AnomalyService`
- `repository/` — `LogRepository`, `AnomalyRepository` (both wrap DynamoDB Enhanced Client tables)
- `model/` — `LogEntry` (partition: `serviceName`, sort: `timestampLogId = timestamp#uuid`), `AnomalyEvent` (partition: `serviceName`, sort: `detectedAt`)
- `config/` — `DynamoDbConfig` (wires client + table beans, supports local endpoint override via `aws.dynamodb.endpoint`), `AnomalyDetectionConfig` (`@ConfigurationProperties(prefix="anomaly")`)

**Key known issues in the generated code** (tracked in `artifacts/review_report.md`):
- `LogIngestionController` and `LogQueryController` both declare `@RequestMapping("/logs")` — Spring MVC startup conflict; must be merged
- `LogRepository.scanByFilters` and `AnomalyService.getSummary` do unbounded full-table scans
- `AnomalyDetectionService.trackedServices` is in-memory only — lost on restart
- No `pom.xml`, no tests, no DynamoDB table provisioning, `application.yml` is commented out inside the `.java` file

## Running the Generated Project Locally

```
# Terminal 1 — start DynamoDB Local, create table, seed data
./gradlew startDynamoDBLocalWithData

# Terminal 2 — run the app
./gradlew bootRun --args="rec-001"
```

Individual Gradle tasks (all in the `dynamodb` group):
- `startDynamoDBLocal` — download + start only
- `setupDynamoDBTables` — create tables via `scripts/logs/setup-log-records-table.ps1`
- `populateDynamoDBData` — seed records via `scripts/logs/populate-log-records-data.ps1`
- `stopDynamoDBLocal` — kill the DynamoDB Local process

To add a new table: add a subfolder under `scripts/`, add setup + populate scripts, and wire them into `setup-local-dynamodb-tables.ps1` and `populate-local-dynamodb-data.ps1`.

## Extending the Pipeline

To add a new SDLC stage, create a new file in `.claude/agents/` following the same frontmatter format (`name`, `description`) and update this table above. Agent definitions are intentionally minimal — role, task, output format only.

To change the target technology (e.g., Node.js instead of Java), update the `developer.md` agent prompt and re-run from step 3.
