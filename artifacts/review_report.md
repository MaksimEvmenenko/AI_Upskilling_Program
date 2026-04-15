# Review Report

## Issues Found

- **PBI-003 — interactive blank input is not validated before passing to the service.** When the user presses Enter without typing anything, `scanner.nextLine().trim()` returns `""`. This value is passed to `logRecordService.getRecord("")`, which throws `IllegalArgumentException` with the message "Record ID must not be blank." The exception is caught and printed, so the exit code is technically correct, but PBI-003 requires "a descriptive validation message" at the input layer, not an exception bubbling up from the service. The command-line-argument path correctly checks `isBlank()` before calling the service; the interactive path does not.

- **PBI-004 — `LogRecordRepository.findByRecordId` wraps all exceptions as `DynamoConnectionException`.** The broad `catch (Exception e)` at line 43 intercepts any runtime error — including a `NullPointerException` inside the try block, a `ClassCastException`, or an AWS `SdkClientException` caused by a malformed key — and reports it to the user as a DynamoDB connection failure. Only `DynamoDbException` (and SDK connectivity sub-classes) should map to `DynamoConnectionException`; programming errors and other unexpected exceptions require a distinct type or must propagate unchanged.

- **PBI-004 — `DynamoConnectionException` carries the full cause chain and `LogviewerApplication` does not suppress it.** The constructor `DynamoConnectionException(String message, Throwable cause)` stores the cause. `LogviewerApplication.run` prints only `e.getMessage()`, but any framework or logging integration that receives this exception object (e.g., Spring Boot's default logging on uncaught exceptions) will print a full stack trace to stderr. PBI-004 requires "no raw stack traces shown to the user by default"; the current design relies on every future caller stripping the cause, which is fragile.

- **PBI-002 — `LogRecord` has no `source` or `severity` fields, so those attributes are silently demoted to `additionalAttributes`.** Every seeded record contains `source` and `severity` (see `/Users/maksim_evmenenko/Projects/AI_Upskilling_Program/scripts/logs/populate-log-records-data.ps1`). Because `FIXED_FIELDS` in `LogRecordService` is `{"recordId", "timestamp", "eventDetails"}`, both attributes fall into the residual `additionalAttributes` bucket. They are displayed but under the generic "Additional Attributes" heading rather than as labelled, prominent fields. PBI-002 states "the display includes at minimum: record ID, timestamp, and event details"; `source` and `severity` are equally fundamental for incident investigation.

- **PBI-001 — `LogRecordService.toObject` emits the SDK's `toString()` for DynamoDB NULL-typed attributes.** An `AttributeValue` with type `NULL` (`{"NULL": true}`) returns `null` from `s()`, `n()`, and `bool()`, and `false` from `hasSs()`, `hasNs()`, and `hasL()`. The method therefore falls through to `av.toString()`, producing the opaque string `AttributeValue(NUL=true)` in the output. PBI-001 requires "all stored attributes without truncation"; surfacing an SDK object representation instead of a meaningful null indicator truncates the semantic content.

- **`startDynamoDBLocalWithData` Gradle task blocks indefinitely.** `process.waitFor()` at line 83 of `build.gradle` causes the Gradle JVM to remain blocked until DynamoDB Local exits. The task description says it "Downloads, starts DynamoDB Local, creates tables, and seeds sample data," implying it should return after setup. As written, `./gradlew startDynamoDBLocalWithData` never completes in normal use unless the DynamoDB Local process is killed externally.

- **`startDynamoDBLocalWithData` uses a fixed `Thread.sleep(3000)` as a startup barrier.** Three seconds is a hard-coded guess. On a slow machine or under load the port may not be open yet; on a fast machine it wastes time unnecessarily. If the port is not ready when the PowerShell setup scripts run, `aws dynamodb create-table` will fail with a connection error and leave the table uncreated.

- **`stopDynamoDBLocal` Gradle task uses `pkill`, which is unavailable on Windows.** The setup and populate tasks already require PowerShell (`pwsh`), so the project targets multi-platform use. `pkill -f DynamoDBLocal` is a Unix-only command and will fail with a process-not-found error on Windows.

- **`downloadAndExtractDynamoDB` in `build.gradle` performs no checksum verification and does not clean up on failure.** If the download is interrupted (network error, partial transfer), the corrupted `.tar.gz` is not deleted. Subsequent Gradle runs find the `dynamodb-local` directory already present (line 102: `!dynamoDbLocalDir.exists()` is false) and skip the download step, then fail during extraction with a cryptic Ant untar error rather than a clear "download failed" message.

- **`application.yml` stores credential keys in plaintext.** `aws.access-key: dummy` and `aws.secret-key: dummy` are placeholder values, but committing credential property keys to a tracked configuration file sets a pattern that may cause real credentials to be committed in the future and will trigger secret-scanning tools in CI pipelines.

## Suggested Improvements

- Add a blank-check on the interactively scanned line in `LogviewerApplication.run` immediately after `scanner.nextLine().trim()`, and print "ERROR: Record ID must not be blank. Please enter a valid identifier." before calling `System.exit(3)`, matching the behaviour already implemented for the command-line-argument path.

- Narrow the catch in `LogRecordRepository.findByRecordId` to `catch (DynamoDbException e)` only. Remove the broad `catch (Exception e)` block, or replace it with a separate block that re-throws non-`DynamoDbException` errors as an `UnexpectedRepositoryException` so the caller can distinguish a connectivity issue from a programming error.

- Promote `source` and `severity` to first-class named fields on `LogRecord` with getters, setters, and a matching all-args constructor parameter. Map them explicitly in `LogRecordService.mapToLogRecord` and add both names to `FIXED_FIELDS`. Add labelled print lines in `LogviewerApplication.printRecord` alongside the existing "Record ID" and "Timestamp" lines.

- Handle the DynamoDB NULL type explicitly in `LogRecordService.toObject`: check `av.nul() != null && av.nul()` before the fall-through `av.toString()` call and return the string `"<null>"` (or Java `null`) so the output is meaningful rather than an SDK object representation.

- Replace `Thread.sleep(3000)` in `startDynamoDBLocalWithData` with a TCP-readiness polling loop that attempts `new Socket("localhost", 8000)` up to a configurable number of times (e.g., 20 attempts at 500 ms intervals) and throws a clear `GradleException` if the port never opens, rather than silently proceeding and failing inside the PowerShell scripts.

- Change `startDynamoDBLocalWithData` to not call `process.waitFor()` at the end, and document that DynamoDB Local continues running in the background. If blocking is intentional for interactive sessions, split it into two tasks: one that starts and returns immediately, and one that starts and then blocks.

- Replace the `pkill -f DynamoDBLocal` command in `stopDynamoDBLocal` with a platform-aware branch: on Windows invoke `pwsh -Command "Get-Process -Name java | Where-Object { $_.MainWindowTitle -eq '' } | Stop-Process"`; on macOS/Linux use `pkill`. Use `System.getProperty("os.name")` in the Gradle script to select the branch.

- Add a SHA-256 checksum verification step after the tar download in `downloadAndExtractDynamoDB`, and wrap the download + extract block in a try/catch that deletes the partial tar file and the `dynamodb-local` directory on any exception, so a failed download is cleaned up and the next run retries cleanly.

- Move `aws.access-key` and `aws.secret-key` out of the committed `application.yml` into an `application-local.yml` profile (added to `.gitignore`), or read them from environment variables using Spring's `${AWS_ACCESS_KEY:dummy}` syntax, leaving only a comment in the committed file that explains how to supply real values.

- Replace `System.exit(n)` calls inside `CommandLineRunner.run` with Spring Boot's `ExitCodeGenerator` contract: store the desired exit code, implement `ExitCodeGenerator`, and call `SpringApplication.exit(ctx)` from `main` after `run` returns. This allows Spring to execute shutdown hooks (closing the `DynamoDbClient`, flushing logs) before the process exits.

## Missing Parts

- `src/test/` directory and all test source files are absent. The project declares `spring-boot-starter-test` in `build.gradle` but there are no test classes anywhere under the source tree. All four PBIs have zero automated coverage: no tests for the happy path (valid ID returns full record), the not-found path, blank-ID validation, or DynamoDB connection-error handling.

- A `src/test/resources/application-test.yml` (or `application.properties`) is absent. Any future integration test would require a separate test configuration pointing at an in-process DynamoDB Local instance; without this file the test configuration relies entirely on the production `application.yml`.

- No `README.md` or end-user usage document exists at the repository root. PBI-003 explicitly requires "the input method is documented so another user can operate the tool without guidance." The `CLAUDE.md` file documents the pipeline for pipeline operators, not the tool for incident investigators.

- No `.gitignore` file is present. The `build/` directory (which includes the downloaded DynamoDB Local binaries after first run), `.idea/`, and any locally generated files accumulate as untracked changes. A minimum `.gitignore` should exclude `build/`, `.idea/`, `*.class`, and `*.jar`.

- No shell/bash equivalents of the PowerShell provisioning scripts exist. The `stopDynamoDBLocal` task already requires Unix `pkill`, establishing that the project runs on macOS/Linux, but `setupDynamoDBTables` and `populateDynamoDBData` require `pwsh`, which is not installed by default on most Linux environments. Parallel `*.sh` scripts would make the project fully operable without PowerShell.

- No `docker-compose.yml` or `Dockerfile` is provided as an alternative way to run DynamoDB Local. The current approach downloads and manages the DynamoDB Local JAR directly inside the Gradle build directory, which is unconventional and couples the build tool to process lifecycle management. A Docker Compose file would be a standard, platform-independent alternative.

- `LogRecord.java` has no `source` or `severity` fields despite those attributes being present in every seeded record and being directly relevant to incident investigation (the core use case of all four PBIs).
