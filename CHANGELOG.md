# Changelog

All notable changes to `com.qtsurfer:mcp-java` are documented here.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.34.1] — 2026-12-31

### Fixed

- JitPack builds the Maven library using the checked-in wrapper and its pinned Maven
  distribution. Use `com.qtsurfer:mcp-java:0.34.1` for the execution history, sweep-group
  validation, and paper trading tools introduced in 0.34.0.

## [0.34.0] — 2026-12-31

### Added

- `list_backtests` reads retained execution history with filters and cursor paging.
- `validate_sweep_group` checks datasets and offsets before a group is queued. Group tools
  support multiple offsets and composite ranks, and sweep status supports composite ranks.
- Set simulation funding per quote currency and size entries with `entryPct`. The
  `get_live_run_paper` tool reads live paper accounts, lost positions and unfunded instruments.

### Changed

- Adopt OpenAPI 0.128.108 through SDK Java 0.48.0.

## [0.33.0] — 2026-12-22

### Added ✨

- `get_plans` lists public plan limits. `get_account` also reports live and detached run
  limits, the sandbox minimum, DEX pools and wildcard availability.
- `validate_sweep` checks the same inputs as `submit_sweep` and reports the grid size, shard
  count and invalid offsets before queuing work. Sweep and sweep-group status show run outcomes.
- Live run details report the feed and warnings. Backtest and sweep attach context accepts
  text, numbers and booleans. Strategies read their text equivalents.

### Changed 🔄

- Adopt OpenAPI 0.128.104 through SDK Java 0.47.0.

## [0.32.0] — 2026-12-19

### Added ✨

- `submit_backtest` and `submit_sweep` accept `cadence`, the bar width a run or a sweep reads, such
  as `1m`, `15m` or `1h`. Omit it for the default: the plan's default for an exchange
  instrument, or the dataset's own cadence for a `datasetId`, which also accepts any coarser
  cadence that is an exact multiple of its own. A cadence the plan does not include is
  refused (`402`), not replaced by another one. The label is passed on as given: the platform
  judges it.
- Both responses report the cadence in effect, the default included when none was named, as
  `Cadence: ...`. When the platform reports none, the line is left out.
- `submit_sweep_group` refuses `cadence`, as it does the other options a group does not take,
  instead of dropping it.

### Fixed 🐛

- `move_dataset` no longer reports `HTTP 0` for a dataset that did move. In the native binary the
  platform's answer could not be read, because the dataset type the client deserializes for it
  was not registered for reflection. The other dataset tools that read the same answers
  (`get_dataset`, `upload_dataset`, `get_dataset_upload`, `finalize_dataset_upload`,
  `delete_dataset`) have their types registered too, as does the error body of a `403` that names
  the missing scope.

### Changed 🔄

- Depends on `sdk-java` 0.46.0, which adds the cadence of a backtest and a sweep and its effective
  value, and waits and reads again when the platform answers `429` while it polls, instead of
  failing.

## [0.31.0] — 2026-12-19

### Added ✨

- `submit_sweep_group` runs one parameter grid over several of your own datasets, named as a
  collection (optionally less some of its datasets) or as a list of at least two, and ranks each
  parameter vector across all of them. It answers what a sweep of one dataset cannot: whether a
  setting holds up beyond the dataset it was tuned on. It blocks until the platform accepts the
  group and returns the group ID, the datasets the group froze and the effective seed.
- `get_sweep_group_status` reads a group's progress, its failed datasets and a capped leaderboard,
  in `winRate` (the default), `profitRatio` or `total` order. `RUNNING` keeps going;
  `COMPLETED`, `PARTIAL` and `CANCELLED` are final. Every `byDataset` cell says whether the vector
  `entered` that dataset, and `winRate` and `profitRatio` are reported as absent, not zero, when
  they have no value.
- `cancel_sweep_group` stops a running group and the sweep of every dataset in it; the datasets
  that had already finished stay in the leaderboard.
- `submit_backtest` and `submit_sweep` accept `attachContext`, a flat object of text to text that
  gives a strategy the data a notice would deliver live, read in `onAttach`. Backtests and sweeps
  of strategies that react to notice data can now be run without a live notice. It is not accepted
  on a sweep group.

### Changed 🔄

- Depends on `sdk-java` 0.45.0, which adds sweep groups and notice data for a run.
- The server instructions point to `submit_sweep_group` for ranking a grid across several datasets.

## [0.30.0] — 2026-12-18

### Added ✨

- `get_exchange_listings` pages exchange listing, opening, halt, resume and removal events
  within the account's plan delay.
- `submit_backtest` and `submit_sweep` accept an attach offset and delay. A sweep can run its
  parameter grid across several offsets. `get_sweep_status` and `get_sweep_sensitivity`
  can select an individual offset.

## [0.29.1] — 2026-12-15

### Fixed 🐛

- JitPack builds the library again under `com.qtsurfer:mcp-java`: the `jitpack.yml` added in
  0.29.0 selected a build image whose Maven is too old for the build plugins, so it is removed and
  JitPack detects JDK 21 from the POM as before.

### Changed 🔄

- README: the MCP SDK's Jackson 3 mapper needs `com.fasterxml.jackson.core:jackson-annotations`
  2.20 or newer; an embedding project whose BOM pins an older version must override it.

## [0.29.0] — 2026-12-15

### Added ✨

- `mcp-java` can be consumed as a Maven library (`com.qtsurfer:mcp-java:<tag>` through
  JitPack): the main artifact is now a thin jar with a regular
  dependency POM.
- `McpServerRunner.INSTRUCTIONS` exposes the server-instructions text, so a project embedding
  `McpTools.build(...)` can advertise the same guidance.

### Changed 🔄

- Depends on `sdk-java` 0.43.0.
- The runnable fat JAR is now attached with the `all` classifier
  (`target/mcp-java-<version>-all.jar`) instead of replacing the main artifact. Released
  assets (`qtsurfer-mcp-java.jar`, `qtsurfer-mcp-java-<tag>.jar`), the Docker image and the
  native binaries are unchanged.
- `logback-classic` is an optional dependency and `logback.xml` moved to
  `src/main/app-config/`: the fat JAR, the native image and the tests still log to stderr as
  before, but the library jar no longer carries a logging backend or configuration that would
  override an embedding application's own.

## [0.28.1] — 2026-12-10

### Added ✨

- HTTP egress-proxy support (issue #15): `--proxy <url>` / `QTSURFER_PROXY`,
  falling back to `https_proxy` / `http_proxy` env vars (and `NO_PROXY`) and
  to `-Dhttps.proxyHost` JVM properties in fat-JAR mode. Previously the
  server exited at startup with `authenticate() failed: HTTP 0` behind a
  proxy even with a valid API key, because `HttpClient` ignores proxy env
  vars and a native image ignores JVM proxy options.

## [0.28.0] — 2026-12-01

### Added ✨

- Add `get_live_run_deliveries`, `get_live_run_instruments`, and `get_live_run_trades` to page
  through subscription deliveries, instruments and closed paper trades.
- `get_live_run` accepts an earlier ETag as `ifNoneMatch` and reports when the run is unchanged.

### Changed 🔄

- `get_live_signals` accepts `instrumentId`, `kind`, descending order and page sizes up to 500.
  Keep paging when a short or empty page has a cursor, and recover expired cursors using the
  reported earliest retained time when available.
- `get_live_run` shows attachment transitions and notice data. `list_live` shows instrument names.
  `get_account` reports the collection quota, and strategy tools show declared types and built-in markers.

## [0.27.0] — 2026-11-25

### Added ✨

- Manage dataset collections with `create_collection`, `list_collections`, `get_collection`,
  `update_collection`, and `delete_collection`. Use `move_dataset` to file a dataset or move it
  back to the root. `list_datasets` accepts a collection filter, and dataset and account results
  expose import provenance and CEX quotas.
- Report strategy name and language, accept Solana mints for live sources, and filter retained
  signals for system detach records.

### Changed 🔄

- Expose DEX attachment resolution and explain parameter updates on waiting runs.
- Adopt SDK Java 0.41.0 and OpenAPI 0.128.70.

## [0.26.0] — 2026-11-19

### Added ✨

- Add `attach_live_source` and `detach_live_source` so an agent can change a live run's market-data
  sources without stopping it, including starting a run in `WAITING` with no source.

### Changed 🔄

- Report API-key expiry through `get_account` and explain how to rotate the key before it expires.
- Adopt `sdk-java` 0.40.0 (API client 0.30.0, OpenAPI 0.128.57).
- Explain recovery for HTTP `409` stale compiled strategies in backtest, sweep, and live tool descriptions.

## [0.25.1] — 2026-11-08

### Changed 🔄

- Build against `sdk-java` 0.39.0 for API/storage connection failover and HTTP `409` recovery on
  incompatible compiled strategies (API client 0.29.0, OpenAPI 0.128.54).

## [0.25.0] — 2026-10-29

### Added ✨

- `import_dataset` accepts Solana pool history as candles only. Omit protocol and version; the tool
  uses the plan's default cadence when cadence is omitted and accepts the pool's case-sensitive
  base58 address. Candle imports older than 180 days are refused immediately, and DEX candles may
  omit intervals with no trades.

### Changed 🔄

- Build against `sdk-java` 0.38.0 (API client 0.28.0, OpenAPI 0.128.50).

## [0.24.0] — 2026-10-26

### Added ✨

- `import_dataset` reports the effective cadence returned by the API when known. DEX candle imports
  can omit protocol and version and accept any cadence included in the plan; requesting native
  per-trade history still requires those fields on a plan that includes the source's native rate.

### Changed 🔄

- Build against `sdk-java` 0.37.0 (OpenAPI 0.128.49), including the plan-default cadence and typed
  `402` plan refusal for preparation and dataset imports.

## [0.23.0] — 2026-10-26

### Added ✨

- `compile_strategy` reports the compiled strategy's required plan capabilities, such as
  `indicators.pro`.
- `start_live` accepts `sandboxMinutes` (5–1440) and reports the effective trial duration.
- Register `PlanRequiredError` for native deserialization of typed HTTP `402` plan refusals.

### Changed 🔄

- Build against `sdk-java` 0.36.0 (OpenAPI 0.128.48).

## [0.22.0] — 2026-10-25

### Added ✨

- `type` (`ticker`, the default, or `kline`) on `submit_backtest` and `submit_sweep`: a strategy that reads
  candles can now be run from the MCP. A kline run over a `datasetId` needs a ready dataset version of
  `type=klines`; a kline strategy submitted as a ticker run still ends `FAILED` with the platform's reason.
  `get_job_status` and `get_equity_curve` take the same `type` for a job this session did not submit, as they
  take `exchangeId`, because the platform addresses a result by exchange, type and job. A sweep remembers its
  type for its curves.
- Build against `sdk-java` 0.35.0.

## [0.21.2] — 2026-10-25

### Fixed 🐛

- `submit_backtest` with a numeric or boolean `params` value no longer ends `FAILED`. The platform ran the job,
  but its result could not be read back ("Failed deserialization for ScalarStrategyParamValue: N classes match
  result, expected 1"); a string value was not affected. Build against `sdk-java` 0.34.1, which reads the echoed
  parameters correctly.

## [0.21.1] — 2026-10-25

### Fixed 🐛

- Native binary: register the types it could not deserialize. The API's `segments` and
  `liveSegments` are sets, which Jackson fills with a `HashSet` the native image had no
  registration for, so `list_exchanges` failed with a bare `HTTP 0`. The `version` a finished
  dataset import carries was missing too, so `get_dataset_import` answered "Dataset import not
  found". The enums of `Dataset` and `DatasetVersion` and the equity-curve request types were
  missing as well.
- `get_dataset_import` reports why a read failed instead of answering "Dataset import not found"
  for every error.
- `get_job_status` no longer reports a failed or cancelled run as `COMPLETED`. The status now
  reads the failure the run ended with and shows the platform's reason as `Detail`, for runs
  submitted by this server and for runs read off the platform by `exchangeId`.
- `submit_backtest` says it prepares ticker data and cannot request a kline run; a strategy that
  reads kline data ends `FAILED` with the platform's reason.

## [0.21.0] — 2026-10-23

### Added ✨

- Show inferred dataset `type` in dataset summaries so callers can confirm a ready upload is
  `klines` before submitting a user-data kline backtest.
- Surface the API's `retryable` job-state flag in job status responses when present.

### Changed 🔄

- Build against `sdk-java` 0.34.0 (OpenAPI 0.128.46). User datasets can run kline backtests only
  when the selected ready version has `type=klines`; upload types are resolved at ingest completion.
- Report API-key scopes as enforced per protected operation, with a `403 insufficient_scope`
  response naming the missing grant.

## [0.20.0] — 2026-10-17

### Added ✨

- Discover DEX pool addresses with `list_pools`, including token addresses, fees, liquidity
  and optional market values. `list_exchanges` reports venue types and catalogue/live segments;
  `list_instruments` remains the CEX instrument tool.
- Start one pool's live kline feed with `start_live` using `venueType=dex`, `type=kline` and
  one pool address. CEX remains the default; discover valid live segments before starting.
- Import CEX spot ticker or kline history with `import_dataset` (`type=cex`), optionally choosing
  any of fifteen cadences. Poll `get_dataset_import` until ready before using the dataset;
  import ranges and retained data are subject to account quotas. Existing DEX inputs remain supported.
- Inspect timestamp units and provisional-hour boundaries in `download_tickers` and
  `download_klines` results. Downloads cover seven days; use dataset imports for older history,
  refetch provisional data and respect retry delays for unavailable recent hours.
- Inspect resource-to-actions key scopes with `get_account`; grants are reported, not yet enforced.
- Explain `403 apikey_without_scopes` at startup: configure at least one resource/action scope on
  the API key in the web app before restarting the server.

### Changed 🔄

- Lastra uses microsecond timestamps and `application/vnd.qtsurfer.lastra`; Parquet timestamps
  remain milliseconds. Pool market values can be absent when unknown.

## [0.19.0] — 2026-10-10

### Changed 🔄

- Build against `sdk-java` 0.32.0 and OpenAPI 0.128.25. `start_live` accepts optional `sandbox`
  (`false` by default): a compilation with an earlier promoted run and no runs stopped for exceeding
  resource limits starts in `LIVE` unless `sandbox: true` requests another trial. First runs and
  recompiled strategies still start in `SANDBOX`. Requesting the sandbox is useful for debugging
  with the direct WebSocket client's retained signal history.

## [0.18.1] — 2026-10-07

### Fixed 🐛

- `cancel_sweep` now waits for the SDK's `progress.pendingShards` drain before the sweep result is considered complete, preserving rows from runs that were already in flight.

## [0.18.0] — 2026-10-06

### Changed 🔄

- Build against `com.github.QTSurfer:sdk-java` `0.30.0` and OpenAPI `0.128.22`. `start_live`
  accepts omitted `instruments`, letting the platform use the compiled strategy's declared
  selection or all instruments when it declares none; explicit lists remain supported, including
  case-insensitive pair patterns such as `*/USDT` and `BTC/*` (subject to plan limits). `start_live`
  also accepts `warmFrom` (0–3600 seconds; zero disables replay), and `get_live`/`get_live_run`
  report the effective value for newly started runs.

## [0.17.0] — 2026-10-05

### Added ✨

- Add tools to read a live run and rotate or revoke its stream URL; allow requesting a stream URL when starting a run.

## [0.16.0] — 2026-09-30

### Added ✨

- `send_live_command` delivers a transient command to an owned live run without restarting it. It explains handler requirements, non-persistence, accepted-versus-completed semantics, and safe retry limits.
- `list_strategies` and `list_datasets` can include deleted entries for catalogue reconciliation; `get_account` reports the Cartesian sweep limit.

### Changed 🔄

- Build against `com.github.QTSurfer:sdk-java` `0.27.0`, which supplies the refreshed API client and live-command helper.

## [0.15.0] — 2026-09-23

### Added ✨

- `get_account` reports tier limits; `get_account_usage` reports current dataset, strategy, signal,
  and shared-storage usage so an agent can check quota before retaining data.
- `start_live`, `get_live`, and `stop_live` cover the run lifecycle. New runs start in `SANDBOX`;
  `relay` stays false by default because retained signals use shared storage.
- `list_live` browses every owned run; `list_public_live` separately browses public runs currently
  running. Both return a `nextCursor` for opaque continuation (default page size 20, maximum 100).
- `update_live` changes visibility/name/description; `update_live_params` queues declared
  strategy-parameter changes; `get_live_signals` reads retained signals oldest-first with time,
  instrument, and cursor filters.
- Real-time WebSocket subscription and connection-token minting remain outside this request/response
  MCP; use `get_live_signals` for retained history.

### Changed 🔄

- Build against `com.github.QTSurfer:sdk-java` `0.25.1`, using its authenticated Account and Live API
  surface with proactive token refresh and retry-on-401.

## [0.13.0] — 2026-09-11

### Added ✨

- Backtests and sweeps can retain emitted signals with `storeSignals`.

### Fixed 🐛

- Native dataset listings register their generated response models.

## [0.12.1] — 2026-09-11

### Fixed 🐛

- MCP integration checks include dataset import tools.

## [0.12.0] — 2026-09-11

### Added ✨

- `import_dataset` and `get_dataset_import` fetch DEX history and report its ingest state.

## [0.11.0] — 2026-09-08

### Added ✨

- `submit_backtest` accepts up to 64 scalar strategy parameters and returns their echoed values
  with the completed job.

### Changed 🔄

- Dataset summaries report their stored `dataFormat`, so an agent can choose a compatible reader
  without receiving a presigned data URL.
- Native-image reflection configuration includes the SDK's scalar parameter model.

## [0.10.8] — 2026-08-31

### Fixed 🐛

- `get_job_status`'s "win rate" and the sweep leaderboard's "win%" rendered the API's `winRate`
  fraction (0.0-1.0) with a bare `%` appended instead of multiplying by 100, e.g. showing `0.0%`
  for a strategy that actually won 3.3% of its trades. `cagr` was unaffected — it already
  multiplied by 100. Reported via user feedback.

## [0.10.7] — 2026-08-31

### Fixed 🐛

- Register the SDK's `DeclaredProperty` model for GraalVM native reflection. This fixes native
  `submit_backtest`/strategy compilation failures that could not construct the model, while JVM
  execution was unaffected.

### Changed 🔄

- Expand MCP tool descriptions with the dataset CSV prerequisites and complete upload-to-run flow,
  clarify that market-data downloads are written on the MCP server, and cross-link strategy
  inspection and lifecycle tools for agent discovery.

### Added ✨

- **`download_tickers` and `download_klines`** stream one UTC-hour Lastra or Parquet segment to a
  caller-selected relative file below `--download-root` / `QTSURFER_DOWNLOAD_ROOT`. They never return
  binary bytes through JSON-RPC. Existing files are rejected by default; `overwrite=true` replaces
  a regular file by atomically moving a completed temporary file into place.

- **`get_sweep_run_equity_curve`** reads one retained sweep trial through `sdk-java`'s bounded
  façade. It accepts only `sweepId`, `runIx` and optional `maxResample` (default 1,000, hard
  maximum 10,000), always asks the API for compact differential data and returns normalized
  absolute points. The MCP layer never exposes generated curve models or format switches, and
  only reads sweeps submitted in its own session because it retains their request/exchange
  provenance.

### Changed 🔄

- Bump `sdk-java` to `0.20.0` for bounded sweep-run curve delivery and its canonical high-level
  read/download method names. The server uses only the new names; the SDK retains deprecated aliases
  for direct consumers during the 0.x line.

## [0.10.6] — 2026-08-30

### Added ✨

- Publish the MCP server against the resolvable `sdk-java` 0.20.0 artifact, including bounded
  equity-curve access and guarded market-data downloads.

## [0.10.5] — 2026-08-25

### Changed 🔄

- **Bump `sdk-java` to 0.15.0** (`api-client-java` 0.11.0, spec 0.110.1). Mechanical only — no
  tool surface or behavior change in this server. `sdk-java` 0.15.0 adds backtesting/sweeping
  against a caller-uploaded dataset (`datasetId` on `BacktestRequest`/`SweepRequest`), but
  `submit_backtest` and `submit_sweep` still only accept an `instrument`: dataset upload has no
  natural fit for an agent calling tools over stdio JSON-RPC (it needs a presigned-URL upload
  step outside the request/response cycle), and dataset management itself is not yet exposed by
  `sdk-java` either. Deliberately deferred, not silently missing.

## [0.10.4] — 2026-08-20

### Added ✨

- **Three strategy-management tools: `list_strategies`, `delete_strategy`, `get_strategy_code`.**
  `sdk-java` gained these in 0.14.0 (spec 0.109.1) but the server never exposed them, so an
  agent could compile and run a strategy via `submit_backtest` and then had no way to see what
  it had registered, read the source back, or release it. `list_strategies` is account-scoped
  rather than session-scoped like `list_jobs`: it answers for strategies compiled through any
  client, not just this server's own calls, because the platform has no cheaper way to address
  "strategies I registered" than "strategies this account registered".
- **Bump `sdk-java` to 0.14.1** (`api-client-java` 0.10.1, spec 0.109.2). Brings the
  `StrategySummary` rename that fixed `listStrategies()`'s awkward generated element type — see
  `sdk-java`'s own changelog.

## [0.10.3] — 2026-08-13

### Fixed 🐛

- **Default `--url` no longer points at a dead domain.** `api.qtsurfer.com` — the compiled-in
  default and every doc example that relies on it — is a dead Vercel deployment
  (`x-vercel-error: DEPLOYMENT_NOT_FOUND`). Every new user hit it before finding the working
  `api.qtsurfer.net` (undocumented until now). Default and README updated to `api.qtsurfer.net`.

## [0.10.2] — 2026-08-13

### Added ✨

- **`cancel_backtest` tool.** A backtest stuck in `EXECUTING` had no way to stop it — only sweeps
  had a cancel tool, even though the backend has always exposed a single-backtest cancel endpoint
  (`DELETE .../execute/{jobId}`) and `sdk-java`'s `Backtest.cancel()` already wraps it. Mirrors
  `cancel_sweep`: session-scoped (only a job this server submitted has the handle to cancel
  through), returns whether it stopped a run still in flight or found nothing to stop.

## [0.10.1] — 2026-08-13

### Fixed 🐛

- **Bump `sdk-java` to 0.13.1.** A session left running past the JWT's 1hr `expires_in` window
  started failing `submit_backtest` with a raw `HTTP 401` surfaced as a compile error, with no
  automatic recovery. Fixed upstream (`sdk-java` 0.13.1): every call now proactively re-mints the
  token a short margin ahead of expiry, and `compile`'s `401` — previously unrecognized because
  it talks to its endpoint directly rather than through the generated client — now retries the
  same as every other call.

## [0.10.0] — 2026-08-12

### Added ✨

- **Four sweep tools.** An agent asked to explore a strategy's parameter space had no tool for it
  and fell back to running single backtests in a loop — slow, and it got none of the ranking or
  anti-overfitting machinery the platform already computes.
  - **`submit_sweep`** — mirrors `submit_backtest`, plus the parameter grid (numeric ranges or
    explicit value lists, one axis per strategy property), an optional sampler (`grid`, `random`,
    `lhs`) with a sample count and a replay seed, an objective, and optional walk-forward
    validation. It blocks until the platform accepts the sweep, because the sweep id does not
    exist before then; the description says so, and says that an identical resubmission comes
    back with `queued=false` rather than starting a second sweep.
  - **`get_sweep_status`** — progress plus the leaderboard, capped at 10 rows (`topN`, max 50).
    The response always states three numbers — rows shown, rows the platform's response carried,
    and rows it reports as available — plus its `truncated` flag, so a capped leaderboard never
    looks like a short one.
  - **`cancel_sweep`** — stops a running sweep between parameter vectors; the rows already
    finished stay readable.
  - **`get_sweep_sensitivity`** — marginals by default, one axis at a time with the rest
    collapsed, which is linear in the axis count and answers the question an agent actually has:
    which parameter mattered. Interaction surfaces are quadratic, so they come back only for a
    named `paramA`/`paramB` pair, and `heatmapsTruncated` is surfaced whenever the platform
    capped them — including when it explains a pair that was asked for and did not come back.
- **`get_job_status` falls back to the platform.** Job state was served only from this process's
  own map, so a job submitted by the web app, another session, or this server before a restart
  was invisible even when the agent held its id. Unknown ids are now read through the SDK's
  `backtestResult`, whose four outcomes map one for one onto the existing job vocabulary —
  completed, failed, aborted → CANCELED, in progress → EXECUTING (the id addresses an execute
  job, so compilation and preparation are already behind it). The endpoint is addressed by
  exchange as well as job, so the tool gains an optional **`exchangeId`**, needed only on that
  path; the description and the not-found message both say exactly when. `get_equity_curve`
  takes the same optional argument, so a job readable through one tool is readable through both.
- **A gate on `reflect-config.json`.** It was the one artifact here no check covered: `verify`
  runs on the JVM where reflection config is inert, the native image is built only on a tag, and
  the offline stub tests never put a real payload through Jackson — so a green pipeline proved
  nothing about it. A new test derives what must be registered by walking the service seam's
  return types, transitively through generic arguments, declared fields and member types, and
  fails on anything missing. The two categories no return type can reach — request bodies, and
  wire types the SDK deserializes internally and flattens before handing anything back — are
  pinned explicitly with their reason, and three further assertions keep those pins honest: each
  must still resolve, none may have quietly become derivable, and no registered type may go
  unaccounted for.

### Fixed 🐛

- Registered the types the reflection gate found missing. Twenty-one of them are reachable from
  what a tool returns, including `CoverageWindow` and `InstrumentCoverage` — read by
  `list_instruments` since 0.5.0 — and the MCP layer's own `EquityPoint`. Untangling the sweep
  and validation graphs added twenty-five more on the pinned side. In a native binary every one
  of these would have failed to deserialize at runtime while every build stayed green.

### Changed 🔄

- Bumped `com.qtsurfer:sdk` to `0.13.0`, which is what exposes `sweep(...)` with its `Sweep`
  handle (`await`, `results`, `cancel`, `sensitivity`) and the standalone `backtestResult(...)`
  read behind the two changes above.
- `list_jobs` now says in its description that it is session-scoped and that the API has no list
  operation to fall back to, so an empty result is not a statement about the account.

## [0.9.0] — 2026-08-12

### Changed 🔄

- Bumped `com.qtsurfer:sdk` to `0.10.0` (OpenAPI spec `0.106.0` via `com.qtsurfer:api-client-java`
  `0.8.0` — sweep walk-forward validation and a new sweep sensitivity endpoint) — no MCP tool
  touches sweep, so this is a dependency bump only.

## [0.8.0] — 2026-08-06

### Changed 🔄

- Bumped `com.qtsurfer:sdk` to `0.9.0`, which compiles a strategy in a single request now that the
  API answers synchronously. Nothing in this repo changed to accommodate it: the SDK's `Backtest`
  abstraction absorbs the difference, so the compile step is simply faster and reports a bad
  source immediately.
- Registered `Notice` for reflection in the native image. Backtest results can now carry engine
  diagnostics, and without the registration the native binaries would fail to deserialize a result
  that includes them — while the JVM build would be perfectly fine, so this is only visible where
  it matters.
- Dropped the reflection entries for `GetStrategy200Response`, a type the client no longer
  generates.

### Added ✨

- `verify` now checks javadoc with doclint at `all,-missing`, so a broken `@link`, malformed HTML
  or an `@param` naming a parameter that does not exist fails the build. Nothing here was
  undocumented — the check exists to keep it that way. No javadoc jar is attached: this is an
  application, not a library.

## [0.7.1] — 2026-07-27

### Changed 🔄

- Bumped `com.qtsurfer:sdk` to `0.8.1`, which fixes the execute poll ending early when the API
  answers `202` — the status it returns when a job is known but its result is not readable yet.
  Nothing in this repo changed: the SDK's `Backtest` abstraction absorbs that distinction, so a
  backtest driven through the MCP tools could previously report an empty result for a run that had
  actually completed, and now polls until the result is readable.

### Changed 🔄

- Bumped `com.qtsurfer:sdk-java` to `0.8.0` (API spec 0.99.1, 16 operationId renames — no request/response shape, field, or endpoint changes). `sdk-java`'s own entry point is renamed as part of that: `QTSurfer.auth(...)` → `QTSurfer.authenticate(...)`. Updated the server's single auth-mint call site (`Main.authenticate(...)`, internal) accordingly. No change to any MCP tool's input or output contract.
- Registered the renamed generated model classes in the GraalVM `reflect-config.json` (`CancelExecution200Response`→`CancelBacktest200Response`, `GetStrategyStatus200Response`→`GetStrategy200Response`, `PostStrategy200Response`→`CompileStrategy200Response`, `ExecuteBacktestingRequest`→`ExecuteBacktestRequest`, `PrepareBacktestingRequest`→`PrepareRequest`, plus their nested enums) so the native binary keeps deserializing/instantiating these types after the rename.

## [0.6.0] — 2026-07-11

### Changed 🔄

- Bumped `com.qtsurfer:sdk-java` to `0.7.0` (API spec 0.98.0). The single-instrument preparation endpoint now returns `PrepareJobState` (with `coverageRatio` and a per-hour coverage breakdown), and `Partial` is gone from the job status enum. No change to any MCP tool's input or output contract.
- Registered `PrepareJobState` (and its nested coverage types) in the GraalVM `reflect-config.json` so the native binary can deserialize the new preparation-status response.

## [0.5.0] — 2026-07-10

### Changed 🔄

- Bumped `com.qtsurfer:sdk-java` to `0.6.1` (API spec 0.97.0). `InstrumentDetail` replaced its flat `dataFrom`/`dataTo` fields with per-data-type `coverage`, so the **`list_instruments`** tool now derives each instrument's `data: <from> → <to>` window from `coverage` (preferring the `tickers` window, falling back to `klines`, and omitting the suffix when unavailable). No change to the tool's input or output contract.

## [0.4.0] — 2026-06-16

### Added ✨

- **Equity curve access** — backtest results now expose the equity curve, which was previously fetched from the backend but silently discarded by the MCP layer.
  - New **`get_equity_curve`** tool returns the curve of a COMPLETED job as compact JSON (parallel arrays `t[]` = epoch-millis timestamps, `equity[]` = account equity). Curves longer than `maxPoints` (default 500, max 5000) are downsampled, always preserving the first/last points and the global min and max (worst drawdown and peak).
  - **`get_job_status`** gains an optional `includeEquityCurve` flag (default `false`) that appends the curve, downsampled to ~200 points, to the status summary.

## [0.3.3] — 2026-06-13

### Fixed 🐛

- **Native binary was non-functional beyond `--help`** — root cause of the `auth() failed: HTTP 0` errors finally identified: it was never TLS. GraalVM native images need reflection metadata for every Jackson-(de)serialized type; without it, deserializing the auth response throws `InvalidDefinitionException` (an `IOException` subclass), which the OpenAPI client wraps as `ApiException` with code 0. The MCP layer was equally broken: `McpSchema` record components were not registered, so even a stdio `initialize` crashed with `UnsupportedFeatureError`.
  - Added `reflect-config.json` generated with the GraalVM tracing agent across full MCP sessions (stub + live API), plus wholesale registration of all `McpSchema$*`, `api.client.model.*`, and `mcp.model.*` types.
  - Replaced `reachability-metadata.json` (the unified format, ignored by GraalVM for JDK 21) with classic-format `reflect-config.json`/`resource-config.json`, which all GraalVM versions process.
  - `logback.xml` is now included in the image: native binary logs went to **stdout** with the default pattern, corrupting the MCP stdio protocol; they now go to stderr as configured.
- Verified end-to-end on macOS arm64: authentication, `tools/list`, and live tool calls against the production API.

## [0.3.2] — 2026-06-13

### Fixed 🐛

- **Native binary TLS on macOS/Linux: `auth() failed: HTTP 0`** — `api.qtsurfer.net` omits the WE1 intermediate CA from its TLS handshake. GraalVM native images cannot AIA-chase at runtime, causing the TLS handshake to fail silently. The WE1 certificate (Google Trust Services, valid until 2029) is now bundled as a classpath resource and injected as a trust anchor at startup via a composite `X509TrustManager` set as the JVM default `SSLContext`, before the first outbound connection. The fat JAR is unaffected (JVM AIA-chases automatically).

## [0.3.1] — 2026-06-12

### Added ✨

- **`version` MCP tool** — returns the server version and API endpoint in use. Useful for diagnosing which build is running inside a client session.
- **Installer scripts** — one-liner install for all platforms:
  - `install.sh` (Linux · macOS): detects OS/arch, downloads the native binary or fat JAR, removes macOS quarantine automatically. Falls back to fat JAR on Intel Mac and Linux ARM64; offers to install Java 21 via SDKMAN if missing.
  - `install.ps1` (Windows): downloads `qtsurfer-mcp-windows-amd64.exe`, adds to user PATH; offers to install Java 21 via `winget` on unsupported architectures.
- **Versionless fat JAR asset** — each release now includes `qtsurfer-mcp-java.jar` alongside the versioned `qtsurfer-mcp-java-x.y.z.jar`, so the installation URL never needs updating.
- **`--help` banner** — QTSurfer ASCII banner + version, git commit hash, and build timestamp printed on `--help`.

### Fixed 🐛

- **Native binary TLS trust on macOS** — GraalVM native images embed CA certificates at compile time and cannot chase AIA URLs at runtime. The CI build now syncs OS root CAs into the GraalVM JDK and explicitly downloads any intermediate CAs omitted by the server's TLS handshake (via AIA CA Issuers), so the baked-in trust store is complete. Fixes `auth() failed: HTTP 0` errors on macOS Apple Silicon against hosts using Google Trust Services intermediates.

### Changed 🔄

- **Version sourced from `build.properties`** — the server version is no longer a hardcoded string in `McpServerRunner`. It is read from a filtered `build.properties` resource populated by Maven (`${project.version}`) and `git-commit-id-maven-plugin` (`git.commit.id.abbrev`, `git.build.time`). Falls back to `"dev"` when running from IDE sources without a Maven build.

## [0.3.0] — 2026-05-26

### Changed (BREAKING)

- **Auth model swapped from JWT-in-env to apikey-via-SDK.** The MCP server now
  reads a long-lived API key from `QTSURFER_APIKEY` (or the new `--apikey`
  flag) and uses [`com.qtsurfer:sdk-java`](https://github.com/QTSurfer/sdk-java)
  0.5.0 `QTSurfer.auth(apikey)` to mint and transparently refresh a short-lived
  JWT for the lifetime of the process. MCP servers can now run for days under a
  desktop client without manual token rotation.
- **Removed**: the `QTS_TOKEN` env var and the `--token` CLI flag. There is no
  backwards-compatibility shim — adopters must update their MCP client config
  to pass `QTSURFER_APIKEY` instead.
- **Fail-fast startup**: if `QTSURFER_APIKEY` is missing or the initial JWT
  exchange returns 401, the server logs a clear error to stderr and exits
  non-zero before exposing any tools. Better than silently exposing tools that
  all 401 on first call.
- **Maven coordinates**: `<artifactId>` renamed from `mcp` to `mcp-java` to
  match the GitHub repository name. This affects the on-disk JAR name
  (`mcp-java-0.3.0.jar` instead of `mcp-0.2.1.jar`); distribution to end users
  is unchanged — the GitHub Release asset is still
  `qtsurfer-mcp-java-0.3.0.jar`.

### Upgrade guide

Replace `QTS_TOKEN` with `QTSURFER_APIKEY` in every MCP client config snippet:

```diff
 {
   "mcpServers": {
     "qtsurfer": {
       "command": "/path/to/qtsurfer-mcp",
-      "args": ["--url", "https://api.qtsurfer.com/v1"],
-      "env": { "QTS_TOKEN": "<your-jwt>" }
+      "env": { "QTSURFER_APIKEY": "<your-api-key>" }
     }
   }
 }
```

Issue a new long-lived API key via the QTSurfer web app — the server handles
JWT minting and refresh for you.

## [0.2.0] — 2026-05-17

### Changed

- Maven coordinates migrated to `com.qtsurfer:mcp-java` via JitPack custom domain (`git.qtsurfer.com`). Consumers should replace `com.github.QTSurfer:mcp-java` with `com.qtsurfer:mcp-java:0.2.0`.
- Java packages renamed from `net.qtsurfer.mcp` to `com.qtsurfer.mcp` throughout.
- Dependency on `com.qtsurfer:sdk-java:0.4.1`.
- Tags no longer use the `v` prefix; CI release workflow updated accordingly.

## [0.1.0] — 2026-05-17

### Added

- **MCP server over stdio** — JSON-RPC 2.0 transport compatible with Claude Code, Codex, and any MCP-capable client.
- **Five tools exposed:**
  - `list_exchanges` — list available exchanges on the QTSurfer platform.
  - `list_instruments` — list instruments for a given exchange with data-availability windows, last price, and 24 h volume.
  - `submit_backtest` — compile a Java strategy and queue a backtesting run; returns the job ID immediately.
  - `get_job_status` — poll a job and retrieve full execution metrics (P&L, trades, win rate, Sharpe, Sortino, CAGR, max drawdown) once completed.
  - `list_jobs` — list jobs submitted in the current session, with optional status filter.
- **Fat JAR distribution** — `java -jar qtsurfer-mcp-java-vX.Y.Z.jar` with all dependencies bundled; no installation required beyond JDK 21+.
- **GraalVM native binary** — ~17 ms startup, ~44 MB, no JVM required. Pre-built for Linux, macOS, and Windows via the CI release workflow. Build locally with `mvn -Pnative -DskipTests package native:compile-no-fork` or via `Dockerfile.native`.
- **Docker support** — `Dockerfile` (fat JAR, eclipse-temurin:21-jre) and `Dockerfile.native` (GraalVM CE 25 → distroless/cc, ~65 MB).
- **`--stub` mode** — in-memory stub for local testing without a backend token.
- Backed by [`com.qtsurfer:sdk-java`](https://github.com/QTSurfer/sdk-java) for all API interaction.
