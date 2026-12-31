<h1 align="center">QTSurfer MCP · Java</h1>

<p align="center">
  <a href="https://github.com/QTSurfer/mcp-java/actions/workflows/ci.yml"><img src="https://github.com/QTSurfer/mcp-java/actions/workflows/ci.yml/badge.svg" alt="CI"></a>
  <a href="https://github.com/QTSurfer/mcp-java/releases/latest"><img src="https://img.shields.io/github/v/release/QTSurfer/mcp-java" alt="Latest release"></a>
  <img src="https://img.shields.io/badge/JDK-21%2B-blue?logo=openjdk&logoColor=white" alt="JDK 21+">
  <a href="https://github.com/QTSurfer/mcp-java/blob/main/LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-blue.svg" alt="License"></a>
</p>

<p align="center">
  <a href="https://modelcontextprotocol.io">Model Context Protocol</a> server for <a href="https://qtsurfer.com">QTSurfer</a> — exposes account, live trading, backtesting and market data as AI-accessible tools over stdio JSON-RPC 2.0.
</p>

---

Run a backtesting workflow from any MCP-capable AI assistant: list exchanges, explore instruments, submit a strategy, and get full execution metrics — all without leaving the chat.

- **Stdio transport** — compatible with Claude Code, OpenAI Codex, and any MCP client.
- **Native binary** — ~17 ms startup, ~44 MB, no JVM required. Available for Linux, macOS, and Windows.
- **Fat JAR fallback** — single file, runs anywhere with JDK 21+.
- **Docker** — `docker run -i` for containerised deployments (`eclipse-temurin:21-jre-alpine`, ~230 MB).
- **Long-lived API key, refresh handled for you** — drop `QTSURFER_APIKEY` once in your MCP client config; `sdk-java` exchanges it for a JWT on startup and refreshes transparently for the lifetime of the process.
- **Backed by [`com.qtsurfer:sdk-java`](https://github.com/QTSurfer/sdk-java)** — authenticated account, live execution, compile → prepare → execute orchestration, retry and cancellation.

## Installation

### Linux · macOS

```bash
curl -fsSL https://raw.githubusercontent.com/QTSurfer/mcp-java/main/install.sh | bash
```

The installer detects your platform and picks the right delivery:

| Platform | What gets installed |
|---|---|
| Linux x86_64 | native binary |
| macOS arm64 (Apple Silicon) | native binary (quarantine flag removed automatically) |
| macOS x86_64 (Intel) · Linux arm64 | fat JAR + wrapper script (Java 21+ required; installer offers to install via SDKMAN if missing) |

Pin a version or override the destination:

```bash
VERSION=0.10.0 INSTALL_DIR=~/.local/bin \
  curl -fsSL https://raw.githubusercontent.com/QTSurfer/mcp-java/main/install.sh | bash
```

### Windows

```powershell
irm https://raw.githubusercontent.com/QTSurfer/mcp-java/main/install.ps1 | iex
```

Installs the native `qtsurfer-mcp-windows-amd64.exe` to `%LOCALAPPDATA%\qtsurfer-mcp` and adds it to your user PATH.  
On unsupported architectures it falls back to the fat JAR and offers to install Java 21 via `winget` if missing.

### Fat JAR (any platform, JDK 21+)

```bash
curl -LO https://github.com/QTSurfer/mcp-java/releases/latest/download/qtsurfer-mcp-java.jar
java -jar qtsurfer-mcp-java.jar --help
```

### Docker

```bash
docker pull ghcr.io/qtsurfer/mcp-java:latest

# Run (MCP over stdio — pipe stdin/stdout)
docker run -i --rm -e QTSURFER_APIKEY=<your-api-key> ghcr.io/qtsurfer/mcp-java:latest
```

## Configuration

### Authentication

Generate a long-lived API key in the QTSurfer web app, then pass it to the
MCP server via the `QTSURFER_APIKEY` environment variable (or `--apikey`).
The server exchanges the API key for a short-lived JWT on startup and
refreshes it transparently for the lifetime of the process — no manual
rotation required.

If `QTSURFER_APIKEY` is missing or the initial exchange returns 401, the
server exits non-zero with a clear error before exposing any tools. A deployment
that requires scopes returns 403 `apikey_without_scopes` for a key with none;
create a key with at least one resource/action scope in the web app and update
the MCP client's environment before restarting. Protected tools also return 403
`insufficient_scope` when the key lacks a specific operation grant; add the named
`resource:action` scope and obtain a new token before retrying.

### HTTP proxy

In an environment where all egress goes through an HTTP proxy, pass it with
`--proxy <url>` or the `QTSURFER_PROXY` env var (e.g. `http://proxy:3128`).
Without an explicit value the server also honours `https_proxy` /
`http_proxy` (and `NO_PROXY` for hosts that bypass the proxy), and, in
fat-JAR mode, the `-Dhttps.proxyHost` / `-Dhttps.proxyPort` JVM options.
`HttpClient` does not read those env vars on its own, and a native image
ignores the JVM options, so the server installs the proxy as the JVM-default
proxy selector on startup. Proxy credentials in the URL
(`http://user:pass@proxy:3128`) are used for proxy authentication only and
are never logged.

### Claude Code (`~/.claude.json`)

**Native binary:**
```json
{
  "mcpServers": {
    "qtsurfer": {
      "type": "stdio",
      "command": "/path/to/qtsurfer-mcp",
      "env": { "QTSURFER_APIKEY": "<your-api-key>" }
    }
  }
}
```

**Fat JAR:**
```json
{
  "mcpServers": {
    "qtsurfer": {
      "type": "stdio",
      "command": "java",
      "args": ["-jar", "/path/to/qtsurfer-mcp-java.jar"],
      "env": { "QTSURFER_APIKEY": "<your-api-key>" }
    }
  }
}
```

**Docker:**
```json
{
  "mcpServers": {
    "qtsurfer": {
      "type": "stdio",
      "command": "docker",
      "args": ["run", "-i", "--rm", "-e", "QTSURFER_APIKEY", "ghcr.io/qtsurfer/mcp-java:latest"]
    }
  }
}
```

### OpenAI Codex (`~/.codex/config.toml`)

```toml
[mcp_servers.qtsurfer]
command = "/path/to/qtsurfer-mcp"

[mcp_servers.qtsurfer.env]
QTSURFER_APIKEY = "<your-api-key>"
```

## Usage

```
Usage: qtsurfer-mcp [options]        # native binary
       java -jar qtsurfer-mcp-java.jar [options]  # fat JAR

Options:
  --url    <base-url>  API base URL (default: https://api.qtsurfer.net/v1)
                       Override with QTS_URL env var
  --apikey <key>       Long-lived API key
                       (default: QTSURFER_APIKEY env var)
  --upload-root <dir>  Permit dataset upload files only beneath this directory
                       (default: QTSURFER_UPLOAD_ROOT; disabled when absent)
  --download-root <dir> Permit market-data output only beneath this directory
                       (default: QTSURFER_DOWNLOAD_ROOT; disabled when absent)
  --proxy <url>        HTTP egress proxy, e.g. http://proxy:3128
                       (default: QTSURFER_PROXY, else https_proxy/http_proxy
                       env vars, else https.proxyHost JVM properties;
                       NO_PROXY/no_proxy hosts bypass it)
  --stub               Use in-memory stub (no backend required)
  --help               Print this message and exit

MCP transport: stdio (stdin/stdout JSON-RPC 2.0)
```

## Tools

| Tool | Description |
|------|-------------|
| `upload_dataset` | Atomically create or version a dataset, stream a guarded local CSV or Parquet file and start ingest; never exposes a presigned URL |
| `import_dataset` / `get_dataset_import` | Import CEX market history or DEX pool history (including candle-only Solana pools) and poll its asynchronous fetch and ingest state |
| `list_datasets` / `get_dataset` | List datasets with optional collection and deletion filters, or read metadata and the ready version |
| `create_collection` / `list_collections` / `get_collection` | Create and inspect dataset folders |
| `update_collection` / `delete_collection` / `move_dataset` | Manage folders and move their datasets |
| `get_dataset_upload` | Poll the asynchronous ingest after an upload |
| `finalize_dataset_upload` | Retry finalization after a successful PUT whose original MCP response was lost |
| `delete_dataset` | Delete a caller-owned dataset and its versions |
| `get_exchange_listings` | Page listing, open, halt, resume and removal events for an exchange, subject to the plan delay |
| `list_exchanges` | Discover CEX/DEX venues, catalogue segments and live-enabled segments |
| `list_instruments` | List CEX instruments with per-data-type coverage windows and market info |
| `list_pools` | Discover DEX pool addresses, token addresses, fees, liquidity and market information |
| `download_tickers` / `download_klines` | Stream one recent UTC-hour segment into a guarded local file; return path, byte count and timestamp/provisional metadata |
| `submit_backtest` | Compile a Java strategy and submit a backtesting run against an instrument or ready dataset, optionally at a chosen `cadence` or with `attachContext` notice data; returns a job ID and the cadence in effect |
| `compile_strategy` | Register source and report declared properties plus required plan capabilities, such as `indicators.pro` |
| `storeSignals` | Optional on `submit_backtest`; disabled by default because retained signals consume storage quota. Sweeps ignore this flag |
| `get_job_status` | Status and full execution metrics for a job — this session's, or any job on the platform given its `exchangeId`; failed states may include `retryable` |
| `get_equity_curve` | Equity curve of a completed run as compact JSON, downsampled to a point budget |
| `list_jobs` | List jobs from the current session, optionally filtered by status |
| `list_backtests` | Read retained backtests, sweeps and groups with filters, result links and cursor paging |
| `submit_sweep` | Run one strategy across a parameter grid on an instrument or ready dataset, optionally walk-forward validated, at a chosen `cadence` or with `attachContext` notice data; returns a sweep ID and the cadence in effect |
| `validate_sweep` | Check grid size, shard count and out-of-range offsets before queuing a sweep |
| `get_sweep_status` | Progress and a capped leaderboard for a sweep, optionally at a selected attach offset or in composite rank order |
| `get_sweep_run_equity_curve` | Bounded normalized equity curve for one retained sweep trial |
| `cancel_sweep` | Stop a running sweep between parameter vectors; the SDK waits for `progress.pendingShards` to reach `0` so rows already in flight are preserved |
| `get_sweep_sensitivity` | Which parameter mattered: marginals per axis, or one named interaction surface |
| `submit_sweep_group` | Run one strategy across a parameter grid on several of your own datasets, named as a collection (less some of its datasets) or as a list of at least two, and rank each vector across all of them; returns a group ID |
| `validate_sweep_group` | Check the selected datasets, grid size, runs and out-of-range offsets before queuing a group |
| `get_sweep_group_status` | Progress, failed datasets and a capped leaderboard, with optional composite rank and a selected attach offset |
| `cancel_sweep_group` | Stop a running group and the sweep of every dataset in it; the datasets that had already finished stay in the leaderboard |
| `list_strategies` | List every strategy registered under this account; optionally include deleted entries |
| `delete_strategy` | Release a registered strategy |
| `get_strategy_code` | Fetch the exact source last registered for a strategy id |
| `get_account` / `get_account_usage` | Read account tier limits, API-key expiry, and current dataset, strategy, signal and shared-storage usage |
| `start_live` / `get_live` / `stop_live` | Start a strategy's live run with a source or in `WAITING`, inspect its state, and request it to stop |
| `attach_live_source` / `detach_live_source` | Add or remove a source while a run stays live; the acceptance is asynchronous and `get_live_run` reports attachment states |
| `get_live_run` | Inspect an owned run with attachment transitions, or check its ETag for changes |
| `get_live_run_paper` | Read account snapshots, open and lost positions, and instruments without quote funding |
| `get_live_run_deliveries` | Page through a run's subscription deliveries, with optional status filters |
| `get_live_run_instruments` | Page through active and previously read instruments, including their latest attachment and paper metrics |
| `get_live_run_trades` | Page through newest-first closed paper trades, with optional instrument filters |
| `rotate_live_stream` / `revoke_live_stream` | Replace or permanently revoke a run's secret plain-WebSocket signal URL |
| `list_live` / `list_public_live` | Page through all your own runs or browse currently-running public runs separately |
| `update_live` / `update_live_params` | Change run visibility/metadata or queue updates to declared strategy parameters |
| `send_live_command` | Send a transient event to a running strategy without restarting it |
| `get_live_signals` | Read retained signals in either direction with time, symbol, instrument ID, type and kind filters |

### Account and storage

Use `get_account` for tier caps and `get_account_usage` for current consumption before workflows
that retain data. Dataset bytes, strategy bytes, and retained signal bytes share the account's
storage quota. Live signal relay is **off by default**; request it only when a downstream consumer
needs the retained signal history, and check usage again before enabling it for many runs.

```json
{}
```

The empty argument object above is the input to either account tool.

`get_account` also reports the API key's resource-to-actions `scopes` map and `apiKeyExpiresAt`.
An empty scopes map means no grants; a null expiry means the key does not expire. Rotate an expiring
key before that time. An already-issued token keeps working until its own expiry. The API enforces
each protected operation's required scope and returns `403 insufficient_scope` with the missing
`resource:action` grant.

### Venue and pool discovery

Use `get_exchange_listings` to follow an exchange’s listing history. For a late attach, pass `offset` and optional `attachDelay` to `submit_backtest` or `submit_sweep`. A sweep accepts `offsets` for several attach points, and the status and sensitivity tools accept an `offset` to select one.

For paper-trading totals, conditional account and curve reads, or live attachment recording
downloads and deletion, use the [Java SDK live guide](https://github.com/QTSurfer/sdk-java/blob/main/docs/live.md).
These workflows use typed response pages, ETag caches, or signed downloads owned by the caller.
The MCP tools provide live run, instrument, trade, and delivery reads. Owner-only run-change
notifications use an SDK WebSocket subscription with REST refresh after reconnect; the tools
continue to use request-response reads.

Call `list_exchanges` first: `venueType` is `cex` or `dex`, `segments` lists catalogues,
and `liveSegments` lists the segments that can feed a live run. A catalogue is not evidence
that its segment is live-enabled. Use `list_instruments` for CEX and `list_pools` for DEX:

```json
{ "exchangeId": "robinhood", "segment": "uniswap-v3" }
```

Pass this object to `list_pools`. Omit `segment` to select the venue's first protocol.
The catalogue ranks eligible pools by recent volume. Solana pool addresses are case sensitive.
Unknown fees, prices, volumes and creation dates are absent. `volume24h` is in quote tokens and
`volume24hUsd` is in USD. A Solana live run uses the token mint in the `pumpfun` segment.
DEX catalogues cannot be passed directly to managed-data preparation or backtesting.

### Live execution

Compile a strategy first, then call `start_live` with its `strategyId`. Add `exchange` and `segment`
together to begin with one source; omit both to create a run in `WAITING` that can start once
`attach_live_source` accepts its first source. Additional sources can be attached while the run
stays live.
`compile_strategy` reports plan capabilities required by the compiled source, including
`indicators.pro` when used. Registration is allowed on any plan; running a strategy whose
requirements are not included returns HTTP `402`, with an optional upgrade URL, and is not
retryable until the plan changes.
`instruments` is optional: omit it to use the instruments declared by the compiled QTScript
strategy, or all instruments in the selected exchange/segment if the strategy declares none. An
explicit non-empty array selects instruments; empty arrays and `null` are rejected. Pair matching
is case-insensitive; either side can be `*` (for example `*/USDT` or `BTC/*`) when the account plan
allows wildcard selection. A first run starts in `SANDBOX`; a later run starts directly in `LIVE`
when a run of the same compilation was promoted and none of its runs was stopped for exceeding
resource limits, unless `sandbox=true` requests another trial. Recompiled strategies start in
`SANDBOX` again. Inspect the run with `get_live` and poll until its state changes. Optional
inputs are `type` (`ticker` by default, or `kline`), initial `params`, `visibility` (`private` by
default), `sandbox` (false by default), `name`, `description`, `relay` (false by default), and
`warmFrom` (integer seconds,
0–3600). `warmFrom=0` disables market replay; omit it to retain the platform's automatic short
warmup. It is start-only, not an `update_live_params` property, and its effective value is shown by
`get_live` and `get_live_run` for runs created after this capability existed. `sandboxMinutes`
(5–1440) requests a longer trial; omission uses the plan's shortest duration, and a value below
that plan's minimum is refused with `429`. The requested duration is a minimum, so insufficient
market feed can extend the trial. Set `stream=true` only when a plain-WebSocket consumer needs
signals: it returns a secret `streamUrl` and also enables relay. Treat that URL as a password; do
not put it in logs or untrusted prompts. `venueType` defaults to `cex`; CEX `instruments`
may include `*` on either side only if the account tier allows wildcard selection. `stop_live` takes
`strategyId` and returns the desired stop state; poll `get_live` until actual state settles.

For DEX, use `venueType=dex` and `type=kline`. Supply one EVM pool address, or a
case-sensitive base58 token mint for `exchange=solana` and `segment=pumpfun`, in `instruments`;
omission and wildcards are invalid. Select `exchange` and `segment` from discovery, not by
guessing a chain/protocol tuple. For example, after choosing an actual discovered pool:

```json
{
  "strategyId": "strategy-123",
  "venueType": "dex",
  "exchange": "robinhood",
  "segment": "uniswap-v3",
  "type": "kline",
  "instruments": ["0x0000000000000000000000000000000000000001"]
}
```

Replace the example address with the chosen pool's `id`. Invalid tuples are rejected;
pool-resolution or capacity failures during startup settle as `FAILED` with desired state
`STOPPED`, without reserving a live slot. Poll the returned state rather than assuming acceptance
means the run is running.

Use `list_live` for all owned runs (including sandbox/stopped); `list_public_live` is a different
catalog containing only public runs currently running and never exposes their owner/strategy.
Both accept optional `cursor` and `limit` (default 20, API maximum 100); pass `nextCursor` back
unchanged to fetch the next page.

`list_datasets` and `list_strategies` default to active entries; set `includeDeleted=true` to include
soft-deleted entries marked with `deletedAt`. `get_account` reports `maxSweepCartesian`, the
maximum allowed Cartesian combination count for a sweep. Dataset listing accepts a collection ID
or `none` for the root. Deleting a collection returns its datasets to the root.
A parameter update on a `WAITING` run stores values for its first source and has no effective time.
Signal channel publishing, offers, codes and subscriptions are available in the generated Java
client. The MCP tools cover owned live runs and their retained signals.

`get_live_run` takes the canonical `runId` and adds `updatedAtMs` plus optional current counters to
the normal run state and lists each attachment with its `attachmentId`, source, and state. `attach_live_source`
takes `runId`, a `source` object in the same shape as the initial source, and optional `warmFrom`,
`ref`, and `resolveInstrument`. An additional DEX source must omit warmup or set it to zero.
By default a DEX attachment waits for its first candle to resolve the pair. Sources on one run must use the same exchange for CEX, or the same chain and protocol for
DEX. The `202` means accepted, not attached: poll `get_live_run` until the state is `ATTACHED` or
`REFUSED`. Reuse `ref` to make a retry idempotent. A duplicate DEX pair may be refused; the
strategy's `onDetach` callback receives `REFUSED` for that case.

`detach_live_source` takes `runId` and `attachmentId`. Its `202` means detaching was accepted; poll
until `DETACHED`. A strategy can request its own detach. Read its `STRATEGY` reason and use
`get_live_signals` with `type=system` to find the corresponding `DETACH` record. Removing the last source returns the run to `WAITING`; strategy memory is released,
paper accounts remain, and open positions for that source are reported as gaps. `rotate_live_stream`
replaces the secret stream URL; `revoke_live_stream` permanently disables it for that run.

`update_live` takes `runId` plus at least one of `visibility`, `name`, or `description`.
`update_live_params` takes `runId` and a non-empty `params` object containing only declared strategy
properties; changes take effect at an event boundary. `get_live_signals` accepts `runId`, optional
`sinceMs`, `instrument` or `instrumentId`, `type`, `kind`, `order`, `cursor`, and `limit` (up to 500).
The cursor takes precedence over `sinceMs`. The default order is oldest first. Set `order=desc` for
a newest-first read without waiting. Pass `nextCursor` unchanged with the same filters and order,
even if the page is empty. Pause between empty polls. If retention expires a cursor, restart from
the reported `availableSinceMs` where supplied, and deduplicate by `signalId` across feeds.

Reuse the `etag` from `get_live_run` as `ifNoneMatch` to detect unchanged detail. The three
`get_live_run_*` page tools accept `cursor` and `limit`. Preserve the original filters when
you pass their returned `nextCursor` to another call.

`send_live_command` takes an owned `runId`, non-blank `command`, and optional arbitrary JSON
`properties` object. The strategy must implement `CommandRequestHandler`. Commands are transient,
not stored or replayed to later replicas; use `update_live_params` for persistent state. A `503`
means the command was not sent; ambiguous network failures have no idempotency key, so avoid blind
retries. A successful acceptance is not confirmation that the strategy finished processing it.

Example tool arguments:

```json
{
  "strategyId": "strategy-123",
  "exchange": "binance",
  "segment": "spot",
  "instruments": ["ETH/USDT"],
  "params": {"emaFast": 12},
  "relay": false
}
```

Pass those arguments to `start_live`; then poll `get_live` with `strategyId`. To read history,
call `get_live_signals` with `{ "runId": "run-123", "instrument": "ETH/USDT", "limit": 100 }`;
continue by passing its returned `nextCursor` unchanged as `cursor`.

This stdio request/response MCP does not open a WebSocket or mint a connection token. Use a direct
WebSocket client for real-time signal subscriptions; use `get_live_signals` here for retained history.

### Datasets and local files

Dataset upload and market-data export are deliberately local-stdio capabilities, with separate
least-privilege roots. Set `--upload-root /absolute/path` (or `QTSURFER_UPLOAD_ROOT`) for readable
dataset files; set `--download-root /absolute/path` (or `QTSURFER_DOWNLOAD_ROOT`) for writable
market-data output. Each capability is disabled independently when its root is absent. Every upload
`filePath` is canonicalised, must remain under its root and must be a readable regular file, so
traversal and symlink escapes are rejected. A download `outputPath` must be relative to the download
root, have an existing non-symlink parent, and does not overwrite an existing file unless
`overwrite=true`; it is written through a temporary file and atomically moved into place. The upload
tool only returns dataset/upload/ingest IDs — never the short-lived presigned storage URL.

For uploads only, mount the upload directory read-only. Add a separate deliberately writable download
directory when needed:

```bash
docker run -i --rm -e QTSURFER_APIKEY \
  -e QTSURFER_UPLOAD_ROOT=/uploads -e QTSURFER_DOWNLOAD_ROOT=/downloads \
  -v "$PWD/datasets:/uploads:ro" -v "$PWD/exports:/downloads" \
  ghcr.io/qtsurfer/mcp-java:latest
```

Once `get_dataset_upload` returns `READY`, inspect `type` with `get_dataset`, then submit a run with
`datasetId`; omit `exchangeId` and `instrument`, because MCP derives the reserved `exchangeId=user`.
`datasetVersionId` pins a prior ready version. A run is a ticker run unless it says `type: "kline"`,
which a strategy that reads candles needs: a kline strategy submitted as a ticker run ends `FAILED`
with the platform's reason. A kline run over a dataset requires the selected ready version to have
`type=klines`; a ticker run accepts either. `submit_sweep` takes the same `type`, and
`get_job_status` and `get_equity_curve` take it for a job this session did not submit, as they take
`exchangeId`. An uploaded version's type is inferred from its rows when ingest completes. `equityCurve` is accepted by both run tools and is
passed through to the API.

`submit_backtest` and `submit_sweep` take an optional `cadence`, the width of the bars the run reads,
such as `1m`, `15m` or `1h`. Omit it for the default: the plan's default for an exchange
instrument, or the dataset's own cadence for a `datasetId`, which also accepts any coarser
cadence that is an exact multiple of its own. A cadence outside the plan returns non-retryable `402`;
it is refused, not replaced. See the API's
[cadences by plan](https://www.qtsurfer.com/docs/developers/api/backtest_execute#cadences-by-plan)
table. Both tools answer with a `Cadence:` line naming the cadence in effect, the default included.

### Import market history

`import_dataset` defaults to `type=dex`. For a DEX source, pass `network` and `contract`;
`protocol` and `version` are needed for native per-trade history when the plan includes that source's
native rate. An explicit cadence requests candles, for which those two fields are ignored. For CEX,
pass `type=cex`, a discovered
`exchange`, `segment=spot`, and `dataType=ticker` or `klines`; do not include DEX fields.
Omitting cadence uses the plan's default; for DEX, a plan that includes the source's native rate can
use native per-trade data when cadence is omitted. The import response includes the effective cadence
when known. A cadence outside the plan returns non-retryable `402`; the tool includes an upgrade URL
when the API provides one.

```json
{
  "name": "BTC historical klines",
  "instrument": "BTC/USDT",
  "type": "cex",
  "exchange": "binance",
  "segment": "spot",
  "dataType": "klines",
  "from": "2026-10-01T00:00:00Z",
  "to": "2026-10-01T01:00:00Z",
  "cadence": "3m"
}
```

Choose a range within `get_account`'s import-range cap. Managed CEX and DEX candle imports accept
the cadences included in the plan; see the API's [cadences by plan](https://www.qtsurfer.com/docs/developers/api/backtest_execute#cadences-by-plan)
table. A cadence outside the plan returns non-retryable `402`. Save the returned `datasetId`/`importId`
and call `get_dataset_import` until
`READY` or `FAILED`; only a ready version can be backtested. Resume polling those ids after
an interrupted wait instead of creating another dataset. Imports consume dataset, shared-storage
and execution quotas; inspect account limits and usage first, and inspect the terminal error
for unavailable source history, invalid pools, cadence or execution-time failures.

### Recent hourly downloads

`download_tickers` and `download_klines` take `exchangeId`, `base`, `quote`, `hour`
(`YYYY-MM-DDTHH`, UTC), `outputPath`, optional `format` (`lastra` by default, or `parquet`),
and `overwrite` (`false` by default). These downloads cover recent hours. Use
`import_dataset` for older history. The result reports `contentType`, `timestampUnit`,
`dataStatus`, and `dataThrough` alongside the relative path and byte count. No binary bytes
are included in the tool reply. Lastra uses `application/vnd.qtsurfer.lastra` and microsecond
timestamps; Parquet timestamps remain milliseconds. `dataThrough` is an ISO-8601 UTC instant.

`dataStatus=provisional` means the hour can still grow: download it again later, using
`overwrite=true` deliberately if replacing the existing file. Do not archive it as a final hour.
Some deployments instead return `404 NOT_YET_AVAILABLE`; respect `Retry-After`, as for
`503 TEMPORARILY_UNAVAILABLE`. `404 NO_DATA` is a stored empty hour, not a pending one.
`400 OUTSIDE_WINDOW` suggests an HTTP dataset-import request; translate its source/range
into the `import_dataset` inputs and supply a name. Never execute a suggested recovery call
automatically. Treat unknown reasons like absent reasons, using HTTP status and message.

### Sweeps

A sweep runs the same strategy once per parameter vector and ranks the results as one job, which
is not the same thing as a loop of backtests. What the loop cannot produce:

- a **plateau ranking** rather than a raw one — a point's score is the worst run in its
  neighbourhood, so a spike that does not survive small parameter moves ranks low;
- a **deflated Sharpe** per row, discounting for how many vectors were tried;
- a **probability of backtest overfitting** for the search as a whole;
- **walk-forward validation**, where the answer is one row per fold scored out-of-sample instead
  of a ranked grid;
- **sensitivity marginals**, which say whether an axis moved the objective at all — a question
  the leaderboard cannot answer, since a sweep can spend its whole budget on an axis that did
  nothing and the top rows will not show it.

`submit_sweep` blocks until the platform accepts the sweep: it compiles the strategy and prepares
the dataset first, which takes as long as it takes on a long window. The read/cancel tools work on
sweeps submitted in the current session. If the sweep was requested with retained curves,
`get_sweep_run_equity_curve` reads one `runIx` with a 1,000-point default (10,000 absolute MCP
maximum); it asks the platform for compact differential data but returns normalized absolute points.

### Sweeps over several datasets

A sweep of one dataset says how a setting did on that dataset. `submit_sweep_group` asks whether it
holds up beyond it: each of your own datasets gets an ordinary sweep with the same grid, the same
seed and the same objective, over the whole span of its current version, and every parameter vector
is scored across all of them. Name the datasets with `collectionId` (optionally with
`excludeDatasetIds`) or with `datasetIds`, at least two; the selection is frozen when the platform
accepts the group. A group has no `exchangeId`, `instrument`, `from` or `to`, and takes no
`walkForward`, `attachContext` or `cadence`: submit a sweep of one dataset for those. Sweeps do not retain emitted signals.

Pass `offsets` with 2 to 16 attach points to run every vector at each point on each dataset.
Check the request first with `validate_sweep_group`, which returns out-of-range dataset/offset
pairs without queuing a group. Pass `baseConfig.initialFunding` as a number or as an object keyed
by quote currency, and `baseConfig.entryPct` to size each entry. Backtest and sweep submissions also
accept these settings. For live paper trading, use `start_live` with the same fields under `paper`.

`get_sweep_group_status` reads the group while it runs and after:

- `RUNNING` keeps going, and its leaderboard counts only the datasets whose sweep has ended.
  `COMPLETED`, `PARTIAL` and `CANCELLED` are final. `PARTIAL` means every dataset's sweep has ended
  and at least one did not complete: `failed` names each with its reason, and the leaderboard still
  counts what they produced.
- A row's `entries` counts the datasets where the vector entered: it closed at least one trade and
  its run did not abort. `winRate` is the share of those datasets where it gained, not the share of
  trades that won, and `totalPnlPct` sums `pnlPct` over them. `winRate` is absent when there are no
  entries; `profitRatio` is absent then too, and also when no entry lost, which ranks as the best.
- Every `byDataset` cell carries `entered`. With `entered` false the cell's `pnlPct` and `pnl` are
  not a gain or a loss of the vector. `pnl` is in the currency of each dataset's instrument; only
  `pnlPct` adds up across datasets.
- `rank` picks the order, `winRate` (the default), `profitRatio` or `total`, without running
  anything again. List several metrics in priority order, for example `profitRatio,winRate`.
  Pass `offset` to read one attach point of a multi-offset group.

Like sweeps, groups are only readable and cancellable in the session that submitted them.

### Notice data for a run

A strategy that attaches live can read the data a notice carries. `submit_backtest`,
`submit_sweep` and `validate_sweep` accept it as `attachContext`, a flat object of text,
numbers or booleans. The strategy reads all values as text through `onAttach`.
The platform permits up to 32 entries with keys such as `risk.score` or `delaySec`; key case is
preserved. Text values take 1 to 256 characters. An invalid entry returns HTTP 400.

Use `validate_sweep` to check the grid size, shard count and all out-of-range offsets.
Validation does not queue a sweep. Submission checks remaining capacity separately.
Use `get_plans` to compare public plan limits and `get_account` for the current tier.

### Example session

```
> list_exchanges
Available exchanges:
- binance: Binance — Binance spot exchange
- binancefutures: Binance Futures — Binance perpetual futures exchange

> list_instruments exchangeId=binance
Instruments on binance (142 total):
- BTC/USDT (last: 84250.50) data: 2026-03-17 → 2026-05-17
- ETH/USDT (last: 3120.75) data: 2026-03-17 → 2026-05-17
...

> submit_backtest exchangeId=binance instrument=BTC/USDT from=2026-05-10 to=2026-05-16 strategyCode=<...>
Backtest submitted. Job ID: abc123
Cadence: 1m
Use get_job_status with jobId="abc123" to poll results.

> get_job_status jobId=abc123
Job abc123: COMPLETED
Exchange: binance | Instrument: BTC/USDT

=== Results ===
P&L:          +42.7500
Trades:       156 (win rate: 58.3%)
Sharpe:       1.245 | Sortino: 1.872
CAGR:         15.34%
Max Drawdown: 8.75%
Signals:      100000
```

### Example sweep

```
> submit_sweep exchangeId=binance instrument=BTC/USDT from=2026-01-01 to=2026-03-31
             params={"rsiPeriod":{"from":7,"to":28,"step":1},"stopLossPct":{"values":[1,2,3]}}
Sweep submitted. Sweep ID: sw-d4748fdb
Runs: 66 across 1 shard(s)
Seed: 42 (resubmit this seed to replay the same draw)
Poll with get_sweep_status using sweepId="sw-d4748fdb".

> get_sweep_status sweepId=sw-d4748fdb topN=3
Sweep sw-d4748fdb: COMPLETED
Objective: sharpe | Order: ranked | Ranking applied: plateau
Progress: 66/66 runs
PBO: 0.320 over 8 splits — probability the in-sample winner lands below median out-of-sample; ...

Leaderboard: showing 3 of 25 rows carried by the platform's response; it reports 66 row(s)
available and flags its own leaderboard as truncated. 22 carried row(s) not shown — raise topN.
#1 runIx=41  plateau=1.4000 (neighbours=4)  sharpe=1.6000  dSharpe=0.9700  pnl=150.0000  trades=90
#2 runIx=17  plateau=1.3700 (neighbours=3)  sharpe=1.5700  dSharpe=0.9500  pnl=146.0000  trades=89
#3 runIx=52  plateau=1.3400 (neighbours=4)  sharpe=1.5400  dSharpe=0.9300  pnl=142.0000  trades=88

> get_sweep_sensitivity sweepId=sw-d4748fdb
Marginals (one axis at a time, every other axis collapsed):
rsiPeriod:
  7.0 → best 1.5000  mean 0.9000  worst 0.2000  (n=4)
  ...
stopLossPct:
  1 → best 1.5000  mean 0.9000  worst 0.2000  (n=4)
  ...
```

## Strategy format

Strategies are plain Java classes compiled server-side — no local Java compiler required. Each one extends a strategy base class chosen by its data source; `AbstractTickerStrategy` (live tickers) is the most common.

```java
import com.wualabs.qtsurfer.engine.strategy.AbstractTickerStrategy;

public class MyStrategy extends AbstractTickerStrategy {
    @Override
    protected void setupIndicators(InstrumentGroupRTIndicator indicators) {
        // define indicators and trade logic here
    }
}
```

The **[QTSurfer Strategy Skills](https://github.com/QTSurfer/strategy-skills)** are the source of truth for writing strategies — the full base-class family, indicator catalogue, window listeners, state management, signal emission, worked examples, and advanced patterns. Install:

```bash
npx skills add QTSurfer/strategy-skills
```

## Building from source

```bash
git clone https://github.com/QTSurfer/mcp-java.git
cd mcp-java

# Fat JAR
./mvnw package -DskipTests          # → target/mcp-java-<version>-all.jar (runnable);
                                 #   target/mcp-java-<version>.jar is the thin library jar

# Unit + integration tests
./mvnw verify

# Native binary (requires GraalVM 21+)
./mvnw -Pnative -DskipTests package native:compile-no-fork   # → target/qtsurfer-mcp

# Native via Docker (Linux x86_64, no local GraalVM needed)
docker build --platform linux/amd64 -f Dockerfile.native -t qtsurfer/mcp-native .
docker cp $(docker create qtsurfer/mcp-native):/app/qtsurfer-mcp ./qtsurfer-mcp
```

Requires JDK 21+ (GraalVM for native). The wrapper installs the pinned Maven version. Use `mvnw.cmd` on Windows.

## Use as a library

Besides the standalone server, `mcp-java` is a regular Maven artifact that another JVM project can embed. The main artifact is a thin jar with a normal dependency POM (the QTSurfer SDK, the MCP SDK and Jackson 3 come in transitively). It brings **no logging backend** and no `logback.xml` — only the SLF4J API — so the host application keeps control of its own logging. [JitPack](https://jitpack.io/#QTSurfer/mcp-java) builds it from any release tag:

```xml
<repositories>
  <repository>
    <id>jitpack.io</id>
    <url>https://jitpack.io</url>
  </repository>
</repositories>

<dependency>
  <groupId>com.qtsurfer</groupId>
  <artifactId>mcp-java</artifactId>
  <version>RELEASE_TAG</version>
</dependency>
```

Jackson: the MCP SDK's JSON mapper (Jackson 3) needs `com.fasterxml.jackson.core:jackson-annotations` **2.20 or newer**. If your build manages Jackson 2 through an older BOM, override `jackson-annotations` in your `dependencyManagement`, or `initialize` fails with `NoSuchMethodError`.

Entry points: `McpTools.build(BacktestingService, String apiUrl)` returns the tool specifications; `McpServerRunner.INSTRUCTIONS` is the server-instructions text; `SdkBacktestingService` (real backend), `BacktestingServiceStub` and `ProxyConfig` are public as well. The runnable fat JAR is attached to the same build with the `all` classifier.

## License

Apache-2.0 — see [LICENSE](./LICENSE).
