package com.qtsurfer.mcp.tool;

import com.qtsurfer.api.client.model.CollectionCreateRequest;
import com.qtsurfer.api.client.model.ExecuteSweepGroupAccepted;
import com.qtsurfer.api.client.model.ExecuteSweepGroupResult;
import com.qtsurfer.api.client.model.ExecuteSweepGroupResultFailedInner;
import com.qtsurfer.api.client.model.ExecuteSweepGroupResultProgress;
import com.qtsurfer.api.client.model.StartLiveRequest;
import com.qtsurfer.api.client.model.SweepGroupDataset;
import com.qtsurfer.api.client.model.SweepGroupVector;
import com.qtsurfer.api.sdk.SweepGroupRank;
import com.qtsurfer.api.sdk.SweepGroupRequest;
import com.qtsurfer.api.sdk.SweepObjective;
import com.qtsurfer.api.sdk.SweepSampler;
import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import com.qtsurfer.mcp.model.EquityPoint;
import com.qtsurfer.api.client.model.DataSourceType;
import com.qtsurfer.mcp.model.DatasetImportStatus;
import com.qtsurfer.mcp.model.DatasetSummary;
import com.qtsurfer.mcp.model.JobResult;
import com.qtsurfer.mcp.model.JobStatus;
import com.qtsurfer.mcp.model.JobSummary;
import com.qtsurfer.mcp.model.MarketDataDownload;
import com.qtsurfer.api.client.invoker.ApiException;
import com.qtsurfer.api.sdk.errors.QTSDownloadError;
import com.qtsurfer.mcp.service.BacktestingServiceStub;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.net.http.HttpHeaders;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for the MCP tool handlers. Uses the in-memory stub so no Mockito
 * byte-buddy dependency is required — the stub is deterministic and fast enough
 * for this purpose, and avoids Java 25 agent-attachment issues with Mockito.
 */
class McpToolsTest {

  BacktestingServiceStub service;
  List<SyncToolSpecification> tools;

  @BeforeEach
  void setUp() {
    service = new BacktestingServiceStub();
    tools = McpTools.build(service, "https://api.qtsurfer.net/v1");
  }

  private SyncToolSpecification tool(String name) {
    return tools.stream().filter(t -> t.tool().name().equals(name)).findFirst()
        .orElseThrow(() -> new AssertionError("Tool not found: " + name));
  }

  private CallToolResult call(String toolName, Map<String, Object> args) {
    // exchange is unused by all handlers — null is safe
    return tool(toolName).callHandler().apply(null, new CallToolRequest(toolName, args));
  }

  private String textOf(CallToolResult result) {
    return result.content().stream()
        .map(c -> c instanceof TextContent tc ? tc.text() : "")
        .reduce("", String::concat);
  }

  // ---- tool registration --------------------------------------------------

  @Test
  void listsPublicPlansAndValidatesSweep() {
    assertThat(callText(tools, "get_plans", Map.of())).contains("free");
    assertThat(callText(tools, "validate_sweep", Map.of(
        "strategyCode", STRATEGY, "datasetId", "ds_1", "from", "2026-08-01",
        "to", "2026-08-02", "params", Map.of("multiplier", Map.of("values", List.of(2, 3))))))
        .contains("Sweep validated", "Runs: 2", "Grid size: 2");
  }

  @Test
  void registersExactlySixtyFourTools() {
    assertThat(tools).hasSize(64);
  }

  @Test
  void toolNamesAreCorrect() {
    var names = tools.stream().map(t -> t.tool().name()).toList();
    assertThat(names).containsExactlyInAnyOrder(
        "version", "compile_strategy", "upload_dataset", "import_dataset", "list_datasets", "create_collection", "list_collections",
        "get_collection", "update_collection", "delete_collection", "move_dataset", "get_dataset", "get_dataset_upload", "get_dataset_import",
        "finalize_dataset_upload", "delete_dataset", "list_exchanges", "get_exchange_listings", "list_instruments", "list_pools", "download_tickers",
        "download_klines", "submit_backtest",
        "get_job_status", "cancel_backtest", "get_equity_curve", "list_jobs", "list_backtests",
        "submit_sweep", "validate_sweep", "get_sweep_status", "get_sweep_run_equity_curve", "cancel_sweep", "get_sweep_sensitivity",
        "submit_sweep_group", "validate_sweep_group", "get_sweep_group_status", "cancel_sweep_group",
        "list_strategies", "validate_strategy", "get_strategy", "delete_strategy", "get_strategy_code",
        "get_account", "get_plans", "get_account_usage", "start_live", "attach_live_source", "detach_live_source", "get_live", "get_live_run", "get_live_run_paper", "get_live_run_deliveries", "get_live_run_instruments", "get_live_run_trades", "stop_live", "rotate_live_stream", "revoke_live_stream", "list_live",
        "list_public_live", "update_live", "update_live_params", "send_live_command", "get_live_signals");
  }

  @Test
  void liveReviewToolsReturnEmptyPagesWithoutLosingTheirMeaning() {
    var strategy = service.compileStrategy("class Example {}");
    var run = service.startLive(strategy.strategyId(), new StartLiveRequest());
    var args = Map.<String, Object>of("runId", run.getRunId());

    assertThat(textOf(call("get_live_run_deliveries", args))).contains("Subscription deliveries:", "None.");
    assertThat(textOf(call("get_live_run_instruments", args))).contains("Live instruments:", "None.");
    assertThat(textOf(call("get_live_run_trades", args))).contains("Closed paper trades:", "None.");
  }

  @Test
  void accountToolsExposeLimitsAndSharedUsage() {
    assertThat(textOf(call("get_account", Map.of())))
        .contains("Account tier: free", "Shared storage max bytes: 10000000",
            "Maximum Cartesian sweep combinations: 10000", "Maximum DEX import range hours: 168", "Collections max: 3",
            "Key scopes (enforced per protected operation):", "exchanges=[read]",
            "API key expires at: 2030-01-01T00:00Z");
    assertThat(textOf(call("get_account_usage", Map.of())))
        .contains("Current account usage", "Shared storage: 0 bytes");
  }

  @Test
  void liveToolsCoverStartLifecycleUpdatesAndRetainedSignals() {
    String strategyId = service.compileStrategy("public class Demo {}").strategyId();
    String started = textOf(call("start_live", Map.of(
        "strategyId", strategyId,
        "exchange", "binance",
        "segment", "spot",
        "instruments", List.of("BTC/USDT"),
        "stream", true,
        "warmFrom", 0,
        "sandboxMinutes", 60)));
    assertThat(started).contains("Stage: SANDBOX", "Relay: false", "Warm from: 0 seconds",
        "Sandbox minutes: 60", "streamUrl=wss://");
    assertThat(service.getLastStartLiveRequest().getSandboxMinutes()).isEqualTo(60);
    String runId = started.lines().findFirst().orElseThrow().substring("Live run ".length());

    assertThat(textOf(call("get_live", Map.of("strategyId", strategyId))))
        .contains(runId, "Desired: RUNNING", "streamUrl=wss://");
    assertThat(textOf(call("get_live_run", Map.of("runId", runId))))
        .contains(runId, "updatedAtMs=", "Warm from: 0 seconds");
    assertThat(textOf(call("rotate_live_stream", Map.of("runId", runId))))
        .contains("streamUrl=wss://");
    assertThat(textOf(call("revoke_live_stream", Map.of("runId", runId))))
        .contains("Live stream revoked");
    assertThat(textOf(call("list_live", Map.of()))).contains("Owned live runs:");
    assertThat(textOf(call("list_public_live", Map.of()))).contains("Public live runs:");
    assertThat(textOf(call("update_live", Map.of("runId", runId, "visibility", "public"))))
        .contains("visibility=public");
    assertThat(textOf(call("update_live_params", Map.of(
        "runId", runId, "params", Map.of("fastPeriod", 12))))).contains("paramsVersion=2");
    assertThat(textOf(call("send_live_command", Map.of(
        "runId", runId,
        "command", "rebalance",
        "properties", Map.of("targetWeight", 0.25)))))
        .contains("Command accepted", "commandId=cmd-stub", "effectiveAtMs=");
    assertThat(textOf(call("get_live_signals", Map.of("runId", runId))))
        .contains("Retained signals (oldest first):", "None.");
    assertThat(textOf(call("stop_live", Map.of("strategyId", strategyId))))
        .contains("Desired: STOPPED");
  }

  @Test
  void liveRunCanWaitForSourceAndAttachmentsCanChangeWhileItRuns() {
    String strategyId = service.compileStrategy("public class Demo {}").strategyId();
    String waiting = textOf(call("start_live", Map.of("strategyId", strategyId)));
    assertThat(waiting).contains("State: WAITING");
    assertThat(service.getLastStartLiveRequest().getSources()).isNull();
    String runId = waiting.lines().findFirst().orElseThrow().substring("Live run ".length());

    Map<String, Object> source = Map.of(
        "venueType", "cex", "exchange", "binance", "segment", "spot", "type", "ticker",
        "instruments", List.of("BTC/USDT"));
    String attached = textOf(call("attach_live_source", Map.of(
        "runId", runId, "source", source, "warmFrom", 120, "ref", "alert-8841")));
    assertThat(attached).contains("is ATTACHING", "Poll get_live_run");
    String attachmentId = service.getLiveRun(runId).getAttachments().get(0).getAttachmentId();
    assertThat(textOf(call("get_live_run", Map.of("runId", runId))))
        .contains("Attachments:", attachmentId + " ATTACHING");

    assertThat(textOf(call("detach_live_source", Map.of(
        "runId", runId, "attachmentId", attachmentId))))
        .contains("is DETACHING", "Poll get_live_run");
    assertThat(textOf(call("get_live_run", Map.of("runId", runId))))
        .contains(attachmentId + " DETACHING");
  }

  @Test
  void startLiveRequiresExchangeAndSegmentTogether() {
    String strategyId = service.compileStrategy("public class Demo {}").strategyId();
    assertThat(call("start_live", Map.of("strategyId", strategyId, "exchange", "binance")).isError())
        .isTrue();
    assertThat(call("start_live", Map.of("strategyId", strategyId, "type", "ticker")).isError())
        .isTrue();
  }

  @Test
  void startLiveAllowsOmittingInstruments() {
    String strategyId = service.compileStrategy("public class Demo {} ").strategyId();

    String started = textOf(call("start_live", Map.of(
        "strategyId", strategyId,
        "exchange", "binance",
        "segment", "spot")));

    assertThat(started).contains("Stage: SANDBOX");
    assertThat(service.getLive(strategyId).getSources()).hasSize(1);
    assertThat(service.getLastStartLiveRequest().getSources().get(0).getInstruments()).isNull();
    assertThat(service.getLastStartLiveRequest().getSources().get(0).getVenueType().getValue()).isEqualTo("cex");
  }

  @Test
  void startLiveRejectsSandboxMinutesOutsideApiRange() {
    String strategyId = service.compileStrategy("public class Demo {} ").strategyId();
    var result = call("start_live", Map.of(
        "strategyId", strategyId,
        "exchange", "binance",
        "segment", "spot",
        "sandboxMinutes", 4));

    assertThat(result.isError()).isTrue();
    assertThat(textOf(result)).contains("sandboxMinutes must be between 5 and 1440 minutes");
  }

  @Test
  void startLiveDexRequiresOnePoolAddressAndKlines() {
    String strategyId = service.compileStrategy("public class DexDemo {}").strategyId();
    Map<String, Object> args = new HashMap<>(Map.of("strategyId", strategyId,
        "venueType", "dex", "exchange", "robinhood", "segment", "uniswap-v3"));
    assertThat(call("start_live", args).isError()).isTrue();
    args.put("type", "kline");
    args.put("instruments", List.of("*"));
    assertThat(call("start_live", args).isError()).isTrue();
    args.put("instruments", List.of("0x0000000000000000000000000000000000000001"));
    assertThat(call("start_live", args).isError()).isNotEqualTo(Boolean.TRUE);
    assertThat(service.getLastStartLiveRequest().getSources().get(0).getVenueType().getValue()).isEqualTo("dex");
  }

  @Test
  void waitingParamsHaveNoEffectiveTimestamp() {
    String strategyId = service.compileStrategy("public class Demo {}").strategyId();
    call("start_live", Map.of("strategyId", strategyId));
    String runId = service.getLive(strategyId).getRunId();

    assertThat(textOf(call("update_live_params", Map.of("runId", runId, "params", Map.of("period", 12)))))
        .contains("stored until the first source is attached").doesNotContain("effectiveAtMs=");
  }

  @Test
  void solanaLiveSourcePreservesMintCase() {
    String strategyId = service.compileStrategy("public class Demo {}").strategyId();
    String mint = "Czfq3xZZDmsdGdUyrNLtRhGc47cXcZtLG4crryfu44zE";
    assertThat(call("start_live", Map.of("strategyId", strategyId, "venueType", "dex",
        "exchange", "solana", "segment", "pumpfun", "type", "kline", "instruments", List.of(mint))).isError())
        .isNotEqualTo(Boolean.TRUE);
    assertThat(service.getLastStartLiveRequest().getSources().get(0).getInstruments()).containsExactly(mint);
  }

  @Test
  void collectionsMoveDatasetsAndKeepThemOnDelete() {
    call("create_collection", Map.of("name", "Research", "description", "Drafts"));
    String id = service.listCollections().get(0).getCollectionId();
    var created = service.importDataset("BTC sample", "BTC/USDT",
        "2026-11-01T00:00:00Z", "2026-11-02T00:00:00Z", "ethereum", null, null,
        "0x0000000000000000000000000000000000000001");
    assertThat(call("update_collection", Map.of("collectionId", id, "description", "")).isError())
        .isNotEqualTo(Boolean.TRUE);
    assertThat(service.getCollection(id).getDescription()).isNull();

    assertThat(textOf(call("move_dataset", Map.of("datasetId", created.datasetId(), "collectionId", id))))
        .contains("collectionId=" + id);
    assertThat(textOf(call("list_datasets", Map.of("collectionId", id)))).contains(created.datasetId());
    assertThat(call("delete_collection", Map.of("collectionId", id)).isError()).isNotEqualTo(Boolean.TRUE);
    assertThat(textOf(call("list_datasets", Map.of("collectionId", "none")))).contains(created.datasetId());
  }

  @Test
  void cexImportsUseTypedBlockAndExpandedCadence() {
    var result = call("import_dataset", Map.of("name", "BTC history", "instrument", "BTC/USDT",
        "from", "2026-10-01T00:00:00Z", "to", "2026-10-02T00:00:00Z", "type", "cex",
        "exchange", "binance", "segment", "spot", "dataType", "klines", "cadence", "3m"));
    assertThat(result.isError()).isNotEqualTo(Boolean.TRUE);
    var body = service.getLastDatasetImportRequest();
    assertThat(body.getType().getValue()).isEqualTo("cex");
    assertThat(body.getCadence().getValue()).isEqualTo("3m");
    assertThat(body.getCex().getExchange()).isEqualTo("binance");
    assertThat(body.getDex()).isNull();
    assertThat(textOf(result)).contains("cadence=3m");
  }

  @Test
  void dexCandleImportsCanOmitProtocolAndVersion() {
    var result = call("import_dataset", Map.of("name", "WETH candles", "instrument", "WETH/USDC",
        "from", "2026-10-01T00:00:00Z", "to", "2026-10-02T00:00:00Z", "type", "dex",
        "network", "ethereum", "contract", "0x88e6a0c2ddd26feeb64f039a2c41296fcb3f5640",
        "cadence", "3m"));
    assertThat(result.isError()).isNotEqualTo(Boolean.TRUE);
    var body = service.getLastDatasetImportRequest();
    assertThat(body.getType().getValue()).isEqualTo("dex");
    assertThat(body.getCadence().getValue()).isEqualTo("3m");
    assertThat(body.getDex().getId()).isNull();
    assertThat(body.getDex().getVersion()).isNull();
  }

  @Test
  void poolDiscoveryReturnsActualPoolFields() {
    String result = textOf(call("list_pools", Map.of("exchangeId", "robinhood", "segment", "uniswap-v3")));
    assertThat(result).contains("\"id\":\"0x", "\"symbol\":\"WETH/USDC\"", "\"baseAddress\"",
        "\"quoteAddress\"", "\"feePercent\"", "\"tvlUsd\"", "\"volume24hUsd\"");
    assertThat(textOf(call("list_exchanges", Map.of()))).contains("venueType=dex", "liveSegments=[uniswap-v3]");
  }

  @Test
  void downloadErrorsExposeStructuredRecoveryWithoutSendingIt() {
    tools = McpTools.build(new BacktestingServiceStub() {
      @Override
      public MarketDataDownload downloadTickers(String exchangeId, String base, String quote,
          String hour, String format, String outputPath, boolean overwrite) {
        throw new QTSDownloadError("Use dataset import", new ApiException(400, "outside window",
            HttpHeaders.of(Map.of("Retry-After", List.of("30")), (key, value) -> true), """
                {"message":"Use an import","reason":"OUTSIDE_WINDOW",
                "next":{"method":"POST","path":"/datasets/imports","body":{"type":"cex"}}}
                """));
      }
    }, "https://api.qtsurfer.net/v1");
    var result = call("download_tickers", Map.of("exchangeId", "binance", "base", "BTC",
        "quote", "USDT", "hour", "2026-01-15T10", "outputPath", "btc.lastra"));
    assertThat(result.isError()).isTrue();
    assertThat(textOf(result)).contains("\"reason\":\"OUTSIDE_WINDOW\"", "\"next\":{",
        "\"method\":\"POST\"", "\"path\":\"/datasets/imports\"", "\"body\":{\"type\":\"cex\"}",
        "\"Retry-After\":\"30\"");
  }

  @Test
  void startLiveCanRequestAnotherSandboxTrial() {
    String strategyId = service.compileStrategy("public class Demo {} ").strategyId();

    String started = textOf(call("start_live", Map.of(
        "strategyId", strategyId,
        "exchange", "binance",
        "segment", "spot",
        "sandbox", true)));

    assertThat(started).contains("Stage: SANDBOX");
    assertThat(service.getLastStartLiveRequest().getSandbox()).isTrue();
    assertThat(tool("start_live").tool().description())
        .contains("starts directly in LIVE", "sandbox=true");
  }

  // ---- version ------------------------------------------------------------

  @Test
  void versionReturnsServerNameAndApiUrl() {
    var result = call("version", Map.of());
    assertThat(result.isError()).isNotEqualTo(Boolean.TRUE);
    assertThat(textOf(result))
        .contains("qtsurfer-mcp")
        .contains("api.qtsurfer.net");
  }

  @Test
  void allToolsHaveNonBlankDescriptions() {
    tools.forEach(t -> assertThat(t.tool().description())
        .as("description for %s", t.tool().name()).isNotBlank());
  }

  @Test
  void agentFacingDescriptionsExplainTheFileAndStrategyLifecycles() {
    assertThat(tool("upload_dataset").tool().description())
        .contains("CSV needs a header", "timestamp and close", "get_dataset_upload", "READY",
            "submit_backtest or submit_sweep");
    assertThat(tool("download_tickers").tool().description())
        .contains("server running MCP", "lastra and may be parquet", "relative path, byte count",
            "timestamp unit", "provisional-data status/through time");
    assertThat(tool("download_klines").tool().description())
        .contains("server running MCP", "lastra and may be parquet", "relative path, byte count",
            "timestamp unit", "provisional-data status/through time");
    assertThat(tool("get_strategy").tool().description())
        .contains("compile_strategy, submit_backtest, submit_sweep, or list_strategies");
    assertThat(tool("delete_strategy").tool().description())
        .contains("get_strategy_code", "list_strategies");
    assertThat(tool("get_strategy_code").tool().description())
        .contains("get_strategy", "compile_strategy or list_strategies");
    assertThat(tool("get_sweep_status").tool().description())
        .contains("submitted in this session", "no lookup for a sweep id from anywhere else");
    assertThat(tool("submit_sweep_group").tool().description())
        .contains("collectionId", "excludeDatasetIds", "datasetIds with at least two",
            "frozen when the group is accepted", "There is no exchangeId, instrument, from or to",
            "get_sweep_group_status", "cancel_sweep_group", "get_sweep_status cannot read");
    assertThat(tool("get_sweep_group_status").tool().description())
        .contains("submitted in this session", "no lookup for a group id from anywhere else",
            "RUNNING means", "COMPLETED, PARTIAL and CANCELLED are final", "entered",
            "winRate is absent, not zero", "profitRatio is absent", "no entry lost");
    assertThat(tool("cancel_sweep_group").tool().description())
        .contains("submitted in this session", "CANCELLED at once", "get_sweep_group_status");
    for (String name : List.of("submit_backtest", "submit_sweep", "validate_sweep")) {
      assertThat(tool(name).tool().description()).as(name).contains("attachContext", "onAttach");
    }
  }

  @Test
  void compileStrategyReturnsRegisteredId() {
    var result = call("compile_strategy", Map.of("strategyCode", "class DemoStrategy {}"));

    assertThat(result.isError()).isNotEqualTo(Boolean.TRUE);
    assertThat(textOf(result)).contains("strategyId=st-");
    assertThat(textOf(result)).contains("Requires: none");
  }

  // ---- datasets ----------------------------------------------------------

  @Test
  void uploadDatasetCreatesAndStartsIngestWithoutLeakingStorageUrl() {
    var result = call("upload_dataset", Map.of(
        "name", "BTC ticks", "instrument", "BTC/USDT", "filePath", "/uploads/btc.csv"));

    assertThat(result.isError()).isNotEqualTo(Boolean.TRUE);
    assertThat(textOf(result)).contains("datasetId=ds-").contains("uploadId=up-")
        .contains("ingestJobId=ing-").doesNotContain("http");
  }

  @Test
  void uploadDatasetRequiresMetadataForNewDataset() {
    var result = call("upload_dataset", Map.of("filePath", "/uploads/btc.csv"));

    assertThat(result.isError()).isEqualTo(Boolean.TRUE);
    assertThat(textOf(result)).contains("name and instrument are required");
  }

  @Test
  void datasetUploadCanBeReadAfterAtomicUpload() {
    var upload = call("upload_dataset", Map.of(
        "name", "BTC ticks", "instrument", "BTC/USDT", "filePath", "/uploads/btc.csv"));
    String body = textOf(upload);
    String datasetId = body.substring(body.indexOf("datasetId=") + 10, body.indexOf(" uploadId="));
    String uploadId = body.substring(body.indexOf("uploadId=") + 9, body.indexOf(" ingestJobId="));

    var status = call("get_dataset_upload", Map.of("datasetId", datasetId, "uploadId", uploadId));

    assertThat(status.isError()).isNotEqualTo(Boolean.TRUE);
    assertThat(textOf(status)).contains("INGESTING").doesNotContain("http");
  }

  @Test
  void datasetImportStartsAndCanBeRead() {
    var imported = call("import_dataset", Map.of("name", "WETH week", "instrument", "WETH/USDC",
        "from", "2026-08-01T00:00:00Z", "to", "2026-08-08T00:00:00Z", "network", "ethereum",
        "protocol", "uniswap", "version", "v3", "contract", "0x88e6a0c2ddd26feeb64f039a2c41296fcb3f5640"));
    String body = textOf(imported);
    String datasetId = body.substring(body.indexOf("datasetId=") + 10, body.indexOf(" importId="));
    String importId = body.substring(body.indexOf("importId=") + 9, body.indexOf(" ingestJobId="));

    var state = call("get_dataset_import", Map.of("datasetId", datasetId, "importId", importId));
    assertThat(state.isError()).isNotEqualTo(Boolean.TRUE);
    assertThat(textOf(state)).contains("FETCHING");
  }

  // ---- list_exchanges -----------------------------------------------------

  @Test
  void listExchangesReturnsBinance() {
    assertThat(textOf(call("list_exchanges", Map.of()))).contains("binance");
  }

  @Test
  void listExchangesIsNotError() {
    assertThat(call("list_exchanges", Map.of()).isError()).isNotEqualTo(Boolean.TRUE);
  }

  // ---- list_instruments ---------------------------------------------------

  @Test
  void listInstrumentsRequiresExchangeId() {
    var result = call("list_instruments", Map.of());
    assertThat(result.isError()).isEqualTo(Boolean.TRUE);
    assertThat(textOf(result)).contains("exchangeId");
  }

  @Test
  void listInstrumentsReturnsBtcForBinance() {
    var result = call("list_instruments", Map.of("exchangeId", "binance"));
    assertThat(result.isError()).isNotEqualTo(Boolean.TRUE);
    assertThat(textOf(result)).contains("BTC/USDT");
  }

  @Test
  void listInstrumentsReturnsPerpForFutures() {
    var result = call("list_instruments", Map.of("exchangeId", "binancefutures"));
    assertThat(result.isError()).isNotEqualTo(Boolean.TRUE);
    assertThat(textOf(result)).contains("BTC/USDT:USDT");
  }

  @Test
  void downloadTickersReportsOnlyTheOutputMetadata() {
    var result = call("download_tickers", Map.of(
        "exchangeId", "binance", "base", "BTC", "quote", "USDT", "hour", "2026-01-15T10",
        "outputPath", "exports/btc.lastra"));
    assertThat(result.isError()).isNotEqualTo(Boolean.TRUE);
    assertThat(textOf(result)).contains("outputPath=exports/btc.lastra").contains("bytes=0")
        .doesNotContain("http");
  }

  @Test
  void downloadKlinesRejectsAnUnsupportedFormat() {
    var result = call("download_klines", Map.of(
        "exchangeId", "binance", "base", "BTC", "quote", "USDT", "hour", "2026-01-15T10",
        "format", "csv", "outputPath", "exports/btc.csv"));
    assertThat(result.isError()).isEqualTo(Boolean.TRUE);
    assertThat(textOf(result)).contains("format must be lastra or parquet");
  }

  // ---- submit_backtest ----------------------------------------------------

  @Test
  void submitBacktestReturnsJobId() {
    var result = call("submit_backtest", Map.of(
        "strategyCode", "// code", "exchangeId", "binance",
        "instrument", "BTC/USDT", "from", "2024-01-01", "to", "2024-03-31"));
    assertThat(result.isError()).isNotEqualTo(Boolean.TRUE);
    assertThat(textOf(result)).contains("bt-");
  }

  @Test
  void submitBacktestAcceptsScalarParamsAndRejectsCompositeValues() {
    var accepted = call("submit_backtest", Map.of(
        "strategyCode", "// code", "exchangeId", "binance", "instrument", "BTC/USDT",
        "from", "2024-01-01", "to", "2024-03-31",
        "params", Map.of("ema.fast", 9, "enabled", true, "label", "fast")));
    assertThat(accepted.isError()).isNotEqualTo(Boolean.TRUE);

    var rejected = call("submit_backtest", Map.of(
        "strategyCode", "// code", "exchangeId", "binance", "instrument", "BTC/USDT",
        "from", "2024-01-01", "to", "2024-03-31", "params", Map.of("ema.fast", List.of(9, 21))));
    assertThat(rejected.isError()).isEqualTo(Boolean.TRUE);
    assertThat(textOf(rejected)).contains("params values");
  }

  @Test
  void submitBacktestReturnsErrorOnBlankStrategy() {
    var result = call("submit_backtest", Map.of(
        "strategyCode", "   ", "exchangeId", "binance",
        "instrument", "BTC/USDT", "from", "2024-01-01", "to", "2024-03-31"));
    assertThat(result.isError()).isEqualTo(Boolean.TRUE);
  }

  @Test
  void submitBacktestReturnsErrorOnMissingArg() {
    // "to" is missing
    var result = call("submit_backtest", Map.of(
        "strategyCode", "// c", "exchangeId", "binance",
        "instrument", "BTC/USDT", "from", "2024-01-01"));
    assertThat(result.isError()).isEqualTo(Boolean.TRUE);
    assertThat(textOf(result)).contains("to");
  }

  // ---- get_job_status -----------------------------------------------------

  @Test
  void getJobStatusTellsAnAgentToSupplyExchangeIdForAnUnknownId() {
    assertThat(textOf(call("get_job_status", Map.of("jobId", "bt-unknown"))))
        .contains("was not submitted in this session")
        .contains("exchangeId");
  }

  @Test
  void getJobStatusReportsAPlatformMissWhenExchangeIdWasGiven() {
    String text = textOf(call("get_job_status",
        Map.of("jobId", "bt-unknown", "exchangeId", "binance")));
    assertThat(text).contains("the platform returned nothing").contains("binance");
  }

  @Test
  void getJobStatusReturnsDetailsAfterSubmit() {
    var submitted = call("submit_backtest", Map.of(
        "strategyCode", "// c", "exchangeId", "binance",
        "instrument", "ETH/USDT", "from", "2024-01-01", "to", "2024-01-31"));
    String text = textOf(submitted);
    String jobId = text.substring(text.indexOf("bt-"), text.indexOf("bt-") + 11);

    var status = call("get_job_status", Map.of("jobId", jobId));
    assertThat(textOf(status)).contains(jobId, "ETH/USDT");
  }

  @Test
  void getJobStatusRendersWinRateAndCagrAsPercentFromApiFractions() {
    // JobResult.winRate/cagr arrive from the API as 0-1 fractions --
    // the tool text must multiply by 100, not print the raw fraction with a bare "%".
    BacktestingServiceStub stub = new BacktestingServiceStub() {
      @Override
      public Optional<JobSummary> getJobStatus(String jobId, String exchangeId) {
        if (!"bt-metrics".equals(jobId)) return super.getJobStatus(jobId, exchangeId);
        JobResult r = new JobResult(
            100.0, 10L, 0.6, 1.2, 1.5, 0.15, -5.0, -4.5, 0L, "host", 1000.0, List.of());
        return Optional.of(new JobSummary(
            "bt-metrics", "BTC/USDT", "binance", JobStatus.COMPLETED, "2024-01-01T00:00:00Z", r));
      }
    };
    String text = callText(McpTools.build(stub, "https://api.qtsurfer.net/v1"),
        "get_job_status", Map.of("jobId", "bt-metrics"));

    assertThat(text).contains("win rate: 60.0%").contains("CAGR:         15.00%");
  }

  @Test
  void getJobStatusShowsRetryabilityWhenTheApiProvidesIt() {
    BacktestingServiceStub stub = new BacktestingServiceStub() {
      @Override
      public Optional<JobSummary> getJobStatus(String jobId, String exchangeId) {
        if (!"bt-retryable".equals(jobId)) return super.getJobStatus(jobId, exchangeId);
        return Optional.of(new JobSummary("bt-retryable", "BTC/USDT", "binance",
            JobStatus.FAILED, "2026-10-23T00:00:00Z", null, true));
      }
    };
    assertThat(callText(McpTools.build(stub, "https://api.qtsurfer.net/v1"),
        "get_job_status", Map.of("jobId", "bt-retryable")))
        .contains("Retryable: true");
  }

  // ---- the data type of a run ---------------------------------------------------------

  /** Records the request each submit tool hands to the service. */
  private static final class RecordingStub extends BacktestingServiceStub {
    com.qtsurfer.api.sdk.BacktestRequest backtest;
    com.qtsurfer.api.sdk.SweepRequest sweep;
    SweepGroupRequest sweepGroup;
    String statusExchange;
    DataSourceType statusType;

    @Override
    public String submitBacktest(com.qtsurfer.api.sdk.BacktestRequest request) {
      backtest = request;
      return super.submitBacktest(request);
    }

    @Override
    public com.qtsurfer.api.client.model.ExecuteSweepAccepted submitSweep(com.qtsurfer.api.sdk.SweepRequest request) {
      sweep = request;
      return super.submitSweep(request);
    }

    @Override
    public ExecuteSweepGroupAccepted submitSweepGroup(SweepGroupRequest request) {
      sweepGroup = request;
      return super.submitSweepGroup(request);
    }

    @Override
    public Optional<JobSummary> getJobStatus(String jobId, String exchangeId, DataSourceType type) {
      statusExchange = exchangeId;
      statusType = type;
      return super.getJobStatus(jobId, exchangeId);
    }
  }

  private static final String STRATEGY = "public class S extends AbstractTickerStrategy {}";

  @Test
  void submitBacktestIsATickerRunUnlessItAsksForKline() {
    RecordingStub stub = new RecordingStub();
    var server = McpTools.build(stub, "https://api.qtsurfer.net/v1");

    callText(server, "submit_backtest", Map.of("strategyCode", STRATEGY, "exchangeId", "binance",
        "instrument", "BTC/USDT", "from", "2026-08-01", "to", "2026-08-02"));
    assertThat(stub.backtest.type()).isEqualTo(DataSourceType.TICKER);

    callText(server, "submit_backtest", Map.of("strategyCode", STRATEGY, "datasetId", "ds_1",
        "from", "2026-08-01", "to", "2026-08-02", "type", "kline"));
    assertThat(stub.backtest.type()).isEqualTo(DataSourceType.KLINE);
    assertThat(stub.backtest.exchangeId()).isEqualTo("user");

    callText(server, "submit_backtest", Map.of("strategyCode", STRATEGY, "datasetId", "ds_1",
        "from", "2026-08-01", "to", "2026-08-02", "type", "KLINE"));
    assertThat(stub.backtest.type()).as("the name is not case-sensitive").isEqualTo(DataSourceType.KLINE);
  }

  @Test
  void submitBacktestRefusesATypeItCannotRun() {
    RecordingStub stub = new RecordingStub();
    String text = callText(McpTools.build(stub, "https://api.qtsurfer.net/v1"), "submit_backtest",
        Map.of("strategyCode", STRATEGY, "exchangeId", "binance", "instrument", "BTC/USDT",
            "from", "2026-08-01", "to", "2026-08-02", "type", "funding"));

    assertThat(text).contains("type must be ticker or kline").contains("funding");
    assertThat(stub.backtest).as("nothing was submitted").isNull();
  }

  @Test
  void submitSweepTakesTheSameType() {
    RecordingStub stub = new RecordingStub();
    var server = McpTools.build(stub, "https://api.qtsurfer.net/v1");
    Map<String, Object> grid = Map.of("multiplier", Map.of("values", List.of(2, 3)));

    callText(server, "submit_sweep", Map.of("strategyCode", STRATEGY, "datasetId", "ds_1",
        "from", "2026-08-01", "to", "2026-08-02", "params", grid));
    assertThat(stub.sweep.type()).isEqualTo(DataSourceType.TICKER);

    callText(server, "submit_sweep", Map.of("strategyCode", STRATEGY, "datasetId", "ds_1",
        "from", "2026-08-01", "to", "2026-08-02", "params", grid, "type", "kline"));
    assertThat(stub.sweep.type()).isEqualTo(DataSourceType.KLINE);
  }

  // ---- cadence of a run ------------------------------------------------------------

  @Test
  void submitBacktestHandsItsCadenceToTheRunAndReportsTheOneInEffect() {
    RecordingStub stub = new RecordingStub();
    var server = McpTools.build(stub, "https://api.qtsurfer.net/v1");
    Map<String, Object> args = Map.of("strategyCode", STRATEGY, "exchangeId", "binance",
        "instrument", "BTC/USDT", "from", "2026-08-01", "to", "2026-08-02");

    String withoutCadence = callText(server, "submit_backtest", args);
    assertThat(stub.backtest.cadence()).as("none given, none sent").isNull();
    assertThat(withoutCadence).as("the platform reported none").doesNotContain("Cadence");

    Map<String, Object> withCadence = new LinkedHashMap<>(args);
    withCadence.put("cadence", " 15m ");
    String named = callText(server, "submit_backtest", withCadence);
    assertThat(stub.backtest.cadence()).isEqualTo("15m");
    assertThat(named).contains("Cadence: 15m");
    assertThat(named.indexOf("Cadence: 15m")).as("after the job id, before the polling hint")
        .isBetween(named.indexOf("bt-"), named.indexOf("get_job_status"));

    withCadence.put("cadence", "  ");
    callText(server, "submit_backtest", withCadence);
    assertThat(stub.backtest.cadence()).as("a blank cadence is no cadence").isNull();
  }

  @Test
  void submitBacktestOverADatasetPassesAnyCadenceOnToThePlatform() {
    RecordingStub stub = new RecordingStub();
    var server = McpTools.build(stub, "https://api.qtsurfer.net/v1");

    // A dataset takes any exact multiple of its own cadence, 15s included, whatever the plan:
    // only the platform can say whether a label fits, so the tool does not check it.
    String text = callText(server, "submit_backtest", Map.of("strategyCode", STRATEGY,
        "datasetId", "ds_1", "from", "2026-08-01", "to", "2026-08-02", "cadence", "15s"));
    assertThat(stub.backtest.cadence()).isEqualTo("15s");
    assertThat(text).contains("Cadence: 15s");
  }

  @Test
  void submitBacktestReportsTheDefaultCadenceThePlatformChose() {
    var server = McpTools.build(new BacktestingServiceStub() {
      @Override
      public Optional<String> getBacktestCadence(String jobId) {
        return Optional.of("5m");
      }
    }, "https://api.qtsurfer.net/v1");

    assertThat(callText(server, "submit_backtest", Map.of("strategyCode", STRATEGY,
        "exchangeId", "binance", "instrument", "BTC/USDT", "from", "2026-08-01", "to", "2026-08-02")))
        .as("the cadence in effect is reported even though none was named")
        .contains("Cadence: 5m");
  }

  @Test
  void submitSweepHandsItsCadenceToTheSweepAndReportsTheOneInEffect() {
    RecordingStub stub = new RecordingStub();
    var server = McpTools.build(stub, "https://api.qtsurfer.net/v1");
    Map<String, Object> args = new LinkedHashMap<>(Map.of("strategyCode", STRATEGY, "datasetId", "ds_1",
        "from", "2026-08-01", "to", "2026-08-02",
        "params", Map.of("multiplier", Map.of("values", List.of(2, 3)))));

    String withoutCadence = callText(server, "submit_sweep", args);
    assertThat(stub.sweep.cadence()).as("none given, none sent").isNull();
    assertThat(withoutCadence).as("the platform reported none").doesNotContain("Cadence");

    args.put("cadence", "1h");
    String named = callText(server, "submit_sweep", args);
    assertThat(stub.sweep.cadence()).isEqualTo("1h");
    assertThat(named).contains("Cadence: 1h");
    assertThat(named.indexOf("Cadence: 1h")).as("after the sweep id, before the polling hint")
        .isBetween(named.indexOf("sw-"), named.indexOf("get_sweep_status"));

    args.put("cadence", "15s");
    callText(server, "submit_sweep", args);
    assertThat(stub.sweep.cadence()).as("the label is the platform's to judge").isEqualTo("15s");
  }

  @Test
  void submitSweepReportsTheDefaultCadenceThePlatformChose() {
    var server = McpTools.build(new BacktestingServiceStub() {
      @Override
      public Optional<String> getSweepCadence(String sweepId) {
        return Optional.of("1m");
      }
    }, "https://api.qtsurfer.net/v1");

    assertThat(callText(server, "submit_sweep", Map.of("strategyCode", STRATEGY, "datasetId", "ds_1",
        "from", "2026-08-01", "to", "2026-08-02",
        "params", Map.of("multiplier", Map.of("values", List.of(2, 3))))))
        .as("the cadence in effect is reported even though none was named")
        .contains("Cadence: 1m");
  }

  @Test
  void bothSubmitToolsOfferCadenceAsAnOptionalText() {
    for (String name : List.of("submit_backtest", "submit_sweep")) {
      var schema = tool(name).tool().inputSchema();
      assertThat(schema.properties()).as(name).containsKey("cadence");
      assertThat(schema.required()).as(name).doesNotContain("cadence");
      Map<?, ?> property = (Map<?, ?>) schema.properties().get("cadence");
      assertThat(property.get("type")).as(name).isEqualTo("string");
      assertThat((String) property.get("description")).as(name)
          .contains("plan", "refused (402), not replaced", "Not valid on a sweep group");
    }
  }

  // ---- notice data for a run ----------------------------------------------------------

  @Test
  void submitBacktestHandsItsAttachContextToTheStrategy() {
    RecordingStub stub = new RecordingStub();
    var server = McpTools.build(stub, "https://api.qtsurfer.net/v1");
    Map<String, Object> args = Map.of("strategyCode", STRATEGY, "exchangeId", "binance",
        "instrument", "BTC/USDT", "from", "2026-08-01", "to", "2026-08-02");

    callText(server, "submit_backtest", args);
    assertThat(stub.backtest.attachContext()).as("none given, none sent").isEmpty();

    Map<String, Object> withContext = new LinkedHashMap<>(args);
    withContext.put("attachContext", Map.of("risk.score", "72", "risk.band", "medium"));
    callText(server, "submit_backtest", withContext);
    assertThat(stub.backtest.attachContext())
        .isEqualTo(Map.of("risk.score", "72", "risk.band", "medium"));
  }

  @Test
  void submitSweepGivesTheWholeSweepOneAttachContext() {
    RecordingStub stub = new RecordingStub();
    var server = McpTools.build(stub, "https://api.qtsurfer.net/v1");
    Map<String, Object> args = Map.of("strategyCode", STRATEGY, "datasetId", "ds_1",
        "from", "2026-08-01", "to", "2026-08-02",
        "params", Map.of("multiplier", Map.of("values", List.of(2, 3))));

    callText(server, "submit_sweep", args);
    assertThat(stub.sweep.attachContext()).as("none given, none sent").isEmpty();

    Map<String, Object> withContext = new LinkedHashMap<>(args);
    withContext.put("attachContext", Map.of("risk.score", "72"));
    callText(server, "submit_sweep", withContext);
    assertThat(stub.sweep.attachContext()).isEqualTo(Map.of("risk.score", "72"));
  }

  @Test
  void attachContextAcceptsScalarsAndRejectsOtherValues() {
    RecordingStub stub = new RecordingStub();
    var server = McpTools.build(stub, "https://api.qtsurfer.net/v1");
    Map<String, Object> backtest = new LinkedHashMap<>(Map.of("strategyCode", STRATEGY,
        "exchangeId", "binance", "instrument", "BTC/USDT", "from", "2026-08-01", "to", "2026-08-02"));
    Map<String, Object> sweep = new LinkedHashMap<>(Map.of("strategyCode", STRATEGY, "datasetId", "ds_1",
        "from", "2026-08-01", "to", "2026-08-02",
        "params", Map.of("multiplier", Map.of("values", List.of(2, 3)))));
    Map<String, Object> nullValue = new HashMap<>();
    nullValue.put("risk.score", null);

    for (Object bad : List.<Object>of(Map.of("risk.score", List.of(72)), nullValue)) {
      backtest.put("attachContext", bad);
      sweep.put("attachContext", bad);
      assertThat(callText(server, "submit_backtest", backtest))
          .contains("attachContext values must be text, numbers, or booleans");
      assertThat(callText(server, "submit_sweep", sweep))
          .contains("attachContext values must be text, numbers, or booleans");
    }
    backtest.put("attachContext", "72");
    assertThat(callText(server, "submit_backtest", backtest)).contains("attachContext must be an object");
    assertThat(stub.backtest).as("nothing was submitted").isNull();
    assertThat(stub.sweep).as("nothing was submitted").isNull();

    sweep.put("attachContext", Map.of("delaySec", 1.50, "enabled", true));
    callText(server, "submit_sweep", sweep);
    assertThat(stub.sweep.attachContext()).containsEntry("delaySec", "1.5").containsEntry("enabled", "true");

  }

  @Test
  void attachContextIsAnOptionalObjectOnTheBacktestAndSweepTools() {
    for (String name : List.of("submit_backtest", "submit_sweep", "validate_sweep")) {
      var schema = tool(name).tool().inputSchema();
      assertThat(schema.properties()).as(name).containsKey("attachContext");
      assertThat(schema.required()).as(name).doesNotContain("attachContext");
      Map<?, ?> property = (Map<?, ?>) schema.properties().get("attachContext");
      assertThat(property.get("type")).as(name).isEqualTo("object");
      assertThat(property.get("maxProperties")).as(name).isEqualTo(32);
      assertThat(property.get("additionalProperties")).as(name)
          .isEqualTo(Map.of("type", List.of("string", "number", "boolean")));
      assertThat((String) property.get("description")).as(name).contains("onAttach", "retain their case");
    }
  }

  @Test
  void aRunFromAnotherSessionIsReadByItsType() {
    RecordingStub stub = new RecordingStub();
    var server = McpTools.build(stub, "https://api.qtsurfer.net/v1");

    callText(server, "get_job_status", Map.of("jobId", "j1", "exchangeId", "user", "type", "kline"));
    assertThat(stub.statusType).isEqualTo(DataSourceType.KLINE);
    assertThat(stub.statusExchange).isEqualTo("user");

    callText(server, "get_job_status", Map.of("jobId", "j1", "exchangeId", "user"));
    assertThat(stub.statusType).as("a ticker read unless told otherwise").isEqualTo(DataSourceType.TICKER);

    callText(server, "get_equity_curve", Map.of("jobId", "j1", "exchangeId", "user", "type", "kline"));
    assertThat(stub.statusType).isEqualTo(DataSourceType.KLINE);
  }

  @Test
  void theReadToolsRefuseATypeTheyCannotAddress() {
    RecordingStub stub = new RecordingStub();
    var server = McpTools.build(stub, "https://api.qtsurfer.net/v1");

    assertThat(callText(server, "get_job_status", Map.of("jobId", "j1", "exchangeId", "user", "type", "x")))
        .contains("type must be ticker or kline");
    assertThat(callText(server, "get_equity_curve", Map.of("jobId", "j1", "exchangeId", "user", "type", "x")))
        .contains("type must be ticker or kline");
    assertThat(stub.statusType).as("nothing was read").isNull();
  }

  @Test
  void getDatasetImportReportsWhyAReadFailedInsteadOfNotFound() {
    BacktestingServiceStub stub = new BacktestingServiceStub() {
      @Override
      public Optional<DatasetImportStatus> getDatasetImport(String datasetId, String importId) {
        throw new RuntimeException("dataset import response could not be read");
      }
    };
    String text = callText(McpTools.build(stub, "https://api.qtsurfer.net/v1"),
        "get_dataset_import", Map.of("datasetId", "ds_1", "importId", "imp_1"));

    assertThat(text).contains("Failed to read dataset import").contains("could not be read")
        .doesNotContain("not found");
  }

  @Test
  void getJobStatusShowsWhyAFailedRunEndedWithoutResults() {
    String reason = "This strategy reads kline data, but the run was submitted against ticker data.";
    BacktestingServiceStub stub = new BacktestingServiceStub() {
      @Override
      public Optional<JobSummary> getJobStatus(String jobId, String exchangeId) {
        if (!"bt-failed".equals(jobId)) return super.getJobStatus(jobId, exchangeId);
        return Optional.of(new JobSummary("bt-failed", "dataset:ds_1", "user",
            JobStatus.FAILED, "2026-10-23T00:00:00Z", null, null, reason));
      }
    };
    String text = callText(McpTools.build(stub, "https://api.qtsurfer.net/v1"),
        "get_job_status", Map.of("jobId", "bt-failed"));

    assertThat(text).contains("Job bt-failed: FAILED").contains("Detail: " + reason);
  }

  @Test
  void getDatasetShowsTheResolvedTypeForBacktestSelection() {
    BacktestingServiceStub stub = new BacktestingServiceStub() {
      @Override
      public Optional<DatasetSummary> getDataset(String datasetId) {
        return Optional.of(new DatasetSummary(datasetId, "BTC candles", "BTC/USDT", "klines",
            "version-1", "2026-10-01T00:00:00Z", "2026-10-02T00:00:00Z", "1m", "CSV", null));
      }
    };
    assertThat(callText(McpTools.build(stub, "https://api.qtsurfer.net/v1"),
        "get_dataset", Map.of("datasetId", "dataset-1")))
        .contains("type=klines");
  }

  // ---- cancel_backtest ------------------------------------------------------

  @Test
  void cancelBacktestStopsARunningJobOnceAndThenReportsNothingToStop() {
    var submitted = call("submit_backtest", Map.of(
        "strategyCode", "// c", "exchangeId", "binance",
        "instrument", "BTC/USDT", "from", "2024-01-01", "to", "2024-01-31"));
    String text = textOf(submitted);
    String jobId = text.substring(text.indexOf("bt-"), text.indexOf("bt-") + 11);

    assertThat(textOf(call("cancel_backtest", Map.of("jobId", jobId))))
        .contains("Cancellation requested");
    assertThat(textOf(call("cancel_backtest", Map.of("jobId", jobId))))
        .contains("was not running");
  }

  @Test
  void cancelBacktestReportsAnUnknownJob() {
    assertThat(textOf(call("cancel_backtest", Map.of("jobId", "bt-unknown"))))
        .contains("was not submitted in this session");
  }

  // ---- list_jobs ----------------------------------------------------------

  @Test
  void listJobsEmptyInitially() {
    assertThat(textOf(call("list_jobs", Map.of()))).contains("No jobs found");
  }

  @Test
  void listJobsReturnsJobsAfterSubmit() {
    call("submit_backtest", Map.of(
        "strategyCode", "// c", "exchangeId", "binance",
        "instrument", "BTC/USDT", "from", "2024-01-01", "to", "2024-01-31"));
    assertThat(textOf(call("list_jobs", Map.of()))).contains("BTC/USDT");
  }

  @Test
  void listJobsRejectsUnknownStatus() {
    var result = call("list_jobs", Map.of("status", "NOT_A_STATUS"));
    assertThat(result.isError()).isEqualTo(Boolean.TRUE);
    assertThat(textOf(result)).contains("Unknown status");
  }

  @Test
  void listJobsFilterByStatus() {
    call("submit_backtest", Map.of(
        "strategyCode", "// c", "exchangeId", "binance",
        "instrument", "BTC/USDT", "from", "2024-01-01", "to", "2024-01-31"));
    // Jobs start as EXECUTING in stub
    assertThat(textOf(call("list_jobs", Map.of("status", "EXECUTING")))).contains("BTC/USDT");
    assertThat(textOf(call("list_jobs", Map.of("status", "COMPLETED")))).contains("No jobs found");
  }

  // ---- equity curve -------------------------------------------------------

  /** Stub reporting one COMPLETED job ("bt-curve") with a synthetic 1000-point curve. */
  private static List<SyncToolSpecification> toolsWithCurve() {
    BacktestingServiceStub stub = new BacktestingServiceStub() {
      @Override
      public Optional<JobSummary> getJobStatus(String jobId, String exchangeId) {
        if (!"bt-curve".equals(jobId)) return super.getJobStatus(jobId, exchangeId);
        List<EquityPoint> curve = new ArrayList<>();
        long t0 = 1_700_000_000_000L;
        for (int i = 0; i < 1000; i++) {
          curve.add(new EquityPoint(t0 + i * 60_000L, 100.0 + Math.sin(i / 50.0) * 10 + i * 0.01));
        }
        JobResult r = new JobResult(12.3, 5L, 60.0, 1.2, 1.5, 0.2, -5.0, -4.5, 7L, "host", 1000.0, curve);
        return Optional.of(new JobSummary(
            "bt-curve", "BTC/USDT", "binance", JobStatus.COMPLETED, "2024-01-01T00:00:00Z", r));
      }
    };
    return McpTools.build(stub, "https://api.qtsurfer.net/v1");
  }

  private static String callText(List<SyncToolSpecification> t, String name, Map<String, Object> args) {
    CallToolResult r = t.stream().filter(s -> s.tool().name().equals(name)).findFirst().orElseThrow()
        .callHandler().apply(null, new CallToolRequest(name, args));
    return r.content().stream()
        .map(c -> c instanceof TextContent tc ? tc.text() : "").reduce("", String::concat);
  }

  @Test
  void getEquityCurveReturnsDownsampledCompactJson() {
    String json = callText(toolsWithCurve(), "get_equity_curve",
        Map.of("jobId", "bt-curve", "maxPoints", 50));
    assertThat(json)
        .contains("\"unit\":\"epoch_ms\"")
        .contains("\"totalPoints\":1000")
        .contains("\"downsampled\":true")
        .contains("\"t\":[")
        .contains("\"equity\":[");
  }

  @Test
  void getEquityCurveReturnsNotFoundForUnknownJob() {
    assertThat(callText(toolsWithCurve(), "get_equity_curve", Map.of("jobId", "bt-missing")))
        .contains("was not submitted in this session");
  }

  @Test
  void getSweepRunEquityCurveReturnsSdkBoundedJson() {
    String sweep = callText(tools, "submit_sweep", sweepArguments());
    String sweepId = sweepIdFrom(sweep);
    String json = callText(tools, "get_sweep_run_equity_curve", Map.of(
        "sweepId", sweepId, "runIx", 1, "maxResample", 1_000));
    assertThat(json)
        .contains("\"sweepId\":\"" + sweepId + "\"")
        .contains("\"runIx\":1")
        .contains("\"points\":3")
        .contains("\"inputPointCount\":12")
        .contains("\"resampled\":true")
        .contains("\"t\":[")
        .contains("\"equity\":[");
  }

  @Test
  void getSweepRunEquityCurveRejectsUnknownSweepAndUnsafeLimit() {
    assertThat(callText(tools, "get_sweep_run_equity_curve", Map.of("sweepId", "sw-missing", "runIx", 0)))
        .contains("was not submitted in this session");
    String sweepId = sweepIdFrom(callText(tools, "submit_sweep", sweepArguments()));
    var result = call("get_sweep_run_equity_curve", Map.of(
        "sweepId", sweepId, "runIx", 0, "maxResample", 10_001));
    assertThat(result.isError()).isEqualTo(Boolean.TRUE);
    assertThat(textOf(result)).contains("maxResample must be between 1 and 10000");
  }

  @Test
  void getJobStatusOmitsCurveByDefaultAndIncludesItWhenRequested() {
    var tools = toolsWithCurve();
    assertThat(callText(tools, "get_job_status", Map.of("jobId", "bt-curve")))
        .doesNotContain("Equity curve");
    assertThat(callText(tools, "get_job_status",
        Map.of("jobId", "bt-curve", "includeEquityCurve", true)))
        .contains("Equity curve")
        .contains("\"totalPoints\":1000");
  }

  // ---- strategies ----------------------------------------------------------

  private String strategyIdFrom(String submitBacktestResultText) {
    int at = submitBacktestResultText.indexOf("st-");
    return submitBacktestResultText.substring(at, at + 11);
  }

  private Map<String, Object> sweepArguments() {
    return Map.of(
        "strategyCode", "// c", "exchangeId", "binance", "instrument", "BTC/USDT",
        "from", "2024-01-01", "to", "2024-01-31",
        "params", Map.of("period", Map.of("values", List.of(7, 14))));
  }

  private String sweepIdFrom(String submitSweepResultText) {
    int start = submitSweepResultText.indexOf("sw-");
    int end = submitSweepResultText.indexOf('\n', start);
    return submitSweepResultText.substring(start, end);
  }

  @Test
  void listStrategiesEmptyInitially() {
    assertThat(textOf(call("list_strategies", Map.of()))).contains("No registered strategies");
  }

  @Test
  void listStrategiesReturnsAStrategyAfterSubmit() {
    call("submit_backtest", Map.of(
        "strategyCode", "// c", "exchangeId", "binance",
        "instrument", "BTC/USDT", "from", "2024-01-01", "to", "2024-01-31"));
    assertThat(textOf(call("list_strategies", Map.of()))).contains("st-").contains("compiled");
  }

  @Test
  void validatesAndReadsRegisteredStrategy() {
    String compiled = textOf(call("compile_strategy", Map.of("strategyCode", "// c")));
    String strategyId = strategyIdFrom(compiled);
    assertThat(textOf(call("validate_strategy", Map.of("strategyId", strategyId))))
        .contains("No validation was queued").contains("Validation: passed");
    assertThat(textOf(call("get_strategy", Map.of("strategyId", strategyId))))
        .contains("Strategy " + strategyId).contains("Validation: passed");
  }

  @Test
  void getStrategyCodeReturnsTheSourceLastRegistered() {
    call("submit_backtest", Map.of(
        "strategyCode", "// unique-marker-42", "exchangeId", "binance",
        "instrument", "BTC/USDT", "from", "2024-01-01", "to", "2024-01-31"));
    String strategyId = strategyIdFrom(textOf(call("list_strategies", Map.of())));
    assertThat(textOf(call("get_strategy_code", Map.of("strategyId", strategyId))))
        .isEqualTo("// unique-marker-42");
  }

  @Test
  void getStrategyCodeReportsAnUnknownId() {
    var result = call("get_strategy_code", Map.of("strategyId", "st-unknown"));
    assertThat(result.isError()).isEqualTo(Boolean.TRUE);
    assertThat(textOf(result)).contains("No such strategy");
  }

  @Test
  void deleteStrategyRemovesItFromTheList() {
    call("submit_backtest", Map.of(
        "strategyCode", "// c", "exchangeId", "binance",
        "instrument", "BTC/USDT", "from", "2024-01-01", "to", "2024-01-31"));
    String strategyId = strategyIdFrom(textOf(call("list_strategies", Map.of())));

    assertThat(textOf(call("delete_strategy", Map.of("strategyId", strategyId))))
        .contains("deleted");
    assertThat(textOf(call("list_strategies", Map.of()))).contains("No registered strategies");
  }

  @Test
  void deleteStrategyReportsAnUnknownId() {
    var result = call("delete_strategy", Map.of("strategyId", "st-unknown"));
    assertThat(result.isError()).isEqualTo(Boolean.TRUE);
    assertThat(textOf(result)).contains("No such strategy");
  }

  @Test
  void deleteStrategyRequiresStrategyId() {
    var result = call("delete_strategy", Map.of());
    assertThat(result.isError()).isEqualTo(Boolean.TRUE);
    assertThat(textOf(result)).contains("strategyId");
  }

  // ---- sweeps -------------------------------------------------------------

  /** A grid of 40 vectors — more than the stub carries, and far more than the tool shows. */
  private static final Map<String, Object> WIDE_GRID =
      Map.of("rsiPeriod", Map.of("from", 1, "to", 40, "step", 1));

  private String submitSweep(Map<String, Object> params, Object walkForward) {
    Map<String, Object> args = new java.util.LinkedHashMap<>(Map.of(
        "strategyCode", "// code",
        "exchangeId", "binance",
        "instrument", "BTC/USDT",
        "from", "2024-01-01",
        "to", "2024-03-31",
        "params", params));
    if (walkForward != null) args.put("walkForward", walkForward);
    String text = textOf(call("submit_sweep", args));
    assertThat(text).as(text).contains("Sweep ID: sw-");
    int at = text.indexOf("sw-");
    return text.substring(at, at + 11);
  }

  @Test
  void submitSweepReportsGridSizeAndSeed() {
    String text = textOf(call("submit_sweep", Map.of(
        "strategyCode", "// code", "exchangeId", "binance", "instrument", "BTC/USDT",
        "from", "2024-01-01", "to", "2024-03-31", "params", WIDE_GRID)));
    assertThat(text).contains("Runs: 40").contains("Seed:").contains("get_sweep_status");
  }

  @Test
  void submitSweepRejectsAMissingGrid() {
    var result = call("submit_sweep", Map.of(
        "strategyCode", "// code", "exchangeId", "binance", "instrument", "BTC/USDT",
        "from", "2024-01-01", "to", "2024-03-31"));
    assertThat(result.isError()).isEqualTo(Boolean.TRUE);
    assertThat(textOf(result)).contains("params");
  }

  @Test
  void submitSweepRejectsAnAxisThatIsNeitherRangeNorValues() {
    var result = call("submit_sweep", Map.of(
        "strategyCode", "// code", "exchangeId", "binance", "instrument", "BTC/USDT",
        "from", "2024-01-01", "to", "2024-03-31",
        "params", Map.of("rsiPeriod", Map.of("min", 1))));
    assertThat(result.isError()).isEqualTo(Boolean.TRUE);
    assertThat(textOf(result)).contains("rsiPeriod");
  }

  @Test
  void submitSweepAcceptsBooleanAxesAndSamplers() {
    String text = textOf(call("submit_sweep", Map.of(
        "strategyCode", "// code", "exchangeId", "binance", "instrument", "BTC/USDT",
        "from", "2024-01-01", "to", "2024-03-31",
        "params", Map.of(
            "useTrendFilter", Map.of("values", List.of(true, false)),
            "rsiPeriod", List.of(7, 14, 21)),
        "sampler", "lhs", "samples", 4, "seed", 99, "objective", "sortino")));
    assertThat(text).contains("Runs: 6").contains("Seed: 99");
  }

  @Test
  void submitSweepRejectsAnUnknownObjective() {
    var result = call("submit_sweep", Map.of(
        "strategyCode", "// code", "exchangeId", "binance", "instrument", "BTC/USDT",
        "from", "2024-01-01", "to", "2024-03-31", "params", WIDE_GRID,
        "objective", "kelly"));
    assertThat(result.isError()).isEqualTo(Boolean.TRUE);
    assertThat(textOf(result)).contains("sharpe, sortino, pnl, maxdd");
  }

  @Test
  void submitSweepAnnouncesTheWalkForwardShape() {
    String text = textOf(call("submit_sweep", Map.of(
        "strategyCode", "// code", "exchangeId", "binance", "instrument", "BTC/USDT",
        "from", "2024-01-01", "to", "2024-03-31", "params", WIDE_GRID,
        "walkForward", Map.of("folds", 4, "inSamplePct", 60))));
    assertThat(text).contains("Walk-forward: 4 folds").contains("60% in-sample")
        .contains("one row per fold");
  }

  @Test
  void submitSweepRejectsFewerThanTwoFolds() {
    var result = call("submit_sweep", Map.of(
        "strategyCode", "// code", "exchangeId", "binance", "instrument", "BTC/USDT",
        "from", "2024-01-01", "to", "2024-03-31", "params", WIDE_GRID,
        "walkForward", Map.of("folds", 1)));
    assertThat(result.isError()).isEqualTo(Boolean.TRUE);
    assertThat(textOf(result)).contains("folds");
  }

  @Test
  void getSweepStatusRendersLeaderboardWinRateAsPercentFromApiFraction() {
    // SweepRunRow.winRate also arrives as a 0-1 fraction; the stub's first
    // row is 0.57 -- the leaderboard line must show win%=57.0000, not win%=0.5700.
    String sweepId = submitSweep(WIDE_GRID, null);
    String text = textOf(call("get_sweep_status", Map.of("sweepId", sweepId)));
    assertThat(text).contains("win%=57.0000");
  }

  @Test
  void getSweepStatusCapsTheLeaderboardAndSaysSoWithThreeNumbers() {
    String sweepId = submitSweep(WIDE_GRID, null);
    String text = textOf(call("get_sweep_status", Map.of("sweepId", sweepId)));
    assertThat(text)
        .contains("showing 10 of 25 rows carried")
        .contains("40 row(s) available")
        .contains("truncated")
        .contains("15 carried row(s) not shown");
    assertThat(text.lines().filter(l -> l.startsWith("#")).count()).isEqualTo(10);
  }

  @Test
  void getSweepStatusHonoursTopNUpToTheHardCap() {
    String sweepId = submitSweep(WIDE_GRID, null);
    assertThat(textOf(call("get_sweep_status", Map.of("sweepId", sweepId, "topN", 3)))
        .lines().filter(l -> l.startsWith("#")).count()).isEqualTo(3);
    // 500 is clamped to MAX_TOP_N, which is still more than the 25 rows carried.
    assertThat(textOf(call("get_sweep_status", Map.of("sweepId", sweepId, "topN", 500)))
        .lines().filter(l -> l.startsWith("#")).count()).isEqualTo(25);
  }

  @Test
  void getSweepStatusFlagsAnUnevidencedPlateauScore() {
    String sweepId = submitSweep(WIDE_GRID, null);
    String text = textOf(call("get_sweep_status", Map.of("sweepId", sweepId)));
    assertThat(text).contains("neighbours=0, unevidenced");
  }

  @Test
  void getSweepStatusReportsTheWalkForwardShape() {
    String sweepId = submitSweep(WIDE_GRID, Map.of("folds", 3));
    String text = textOf(call("get_sweep_status", Map.of("sweepId", sweepId)));
    assertThat(text)
        .contains("Walk-forward: 3 folds")
        .contains("runIx is the fold index")
        .contains("Param drift: 0.250")
        .doesNotContain("plateau=");
  }

  @Test
  void getSweepStatusExplainsThatSweepsAreSessionScoped() {
    String text = textOf(call("get_sweep_status", Map.of("sweepId", "sw-unknown")));
    assertThat(text).contains("was not submitted in this session")
        .contains("cannot be polled, cancelled or analysed here");
  }

  @Test
  void cancelSweepStopsARunningSweepOnceAndThenReportsNothingToStop() {
    String sweepId = submitSweep(WIDE_GRID, null);
    assertThat(textOf(call("cancel_sweep", Map.of("sweepId", sweepId))))
        .contains("Cancellation requested");
    assertThat(textOf(call("cancel_sweep", Map.of("sweepId", sweepId))))
        .contains("was not running");
  }

  @Test
  void cancelSweepReportsAnUnknownSweep() {
    assertThat(textOf(call("cancel_sweep", Map.of("sweepId", "sw-unknown"))))
        .contains("was not submitted in this session");
  }

  @Test
  void sweepSensitivityReturnsMarginalsAndNoHeatmapByDefault() {
    String sweepId = submitSweep(
        Map.of("rsiPeriod", List.of(7, 14), "emaPeriod", List.of(20, 50)), null);
    String text = textOf(call("get_sweep_sensitivity", Map.of("sweepId", sweepId)));
    assertThat(text).contains("Marginals").contains("rsiPeriod:").contains("emaPeriod:")
        .contains("best").contains("mean").contains("worst")
        .doesNotContain("Interaction");
  }

  @Test
  void sweepSensitivityReturnsOnePairWhenAsked() {
    String sweepId = submitSweep(
        Map.of("rsiPeriod", List.of(7, 14), "emaPeriod", List.of(20, 50)), null);
    String text = textOf(call("get_sweep_sensitivity",
        Map.of("sweepId", sweepId, "paramA", "rsiPeriod", "paramB", "emaPeriod")));
    assertThat(text).contains("Interaction").doesNotContain("Marginals");
  }

  @Test
  void sweepSensitivityRejectsHalfAPair() {
    var result = call("get_sweep_sensitivity",
        Map.of("sweepId", "sw-anything", "paramA", "rsiPeriod"));
    assertThat(result.isError()).isEqualTo(Boolean.TRUE);
    assertThat(textOf(result)).contains("must be given together");
  }

  @Test
  void sweepSensitivitySurfacesHeatmapsTruncated() {
    // Four axes make six pairs; the stub caps them, exactly as the platform does.
    String sweepId = submitSweep(Map.of(
        "a", List.of(1, 2), "b", List.of(1, 2),
        "c", List.of(1, 2), "d", List.of(1, 2)), null);
    assertThat(textOf(call("get_sweep_sensitivity", Map.of("sweepId", sweepId))))
        .contains("heatmapsTruncated is set");
  }

  @Test
  void sweepSensitivityBlamesTheCapForAMissingPairWhenTruncated() {
    // The stub keeps the first three pairs in axis-name order, so c × d is one it drops.
    String sweepId = submitSweep(Map.of(
        "a", List.of(1, 2), "b", List.of(1, 2),
        "c", List.of(1, 2), "d", List.of(1, 2)), null);
    String text = textOf(call("get_sweep_sensitivity",
        Map.of("sweepId", sweepId, "paramA", "c", "paramB", "d")));
    assertThat(text).contains("No interaction surface")
        .contains("probably dropped by the cap")
        .contains("Axes swept:");
  }

  @Test
  void sweepSensitivityExplainsAMissingPairWhenNothingWasTruncated() {
    String sweepId = submitSweep(
        Map.of("rsiPeriod", List.of(7, 14), "emaPeriod", List.of(20, 50)), null);
    String text = textOf(call("get_sweep_sensitivity",
        Map.of("sweepId", sweepId, "paramA", "rsiPeriod", "paramB", "nosuchparam")));
    assertThat(text).contains("No interaction surface")
        .contains("not among them")
        .contains("Axes swept: emaPeriod, rsiPeriod");
  }

  // ---- sweep groups -------------------------------------------------------

  private static final Map<String, Object> GROUP_GRID =
      Map.of("rsiPeriod", Map.of("values", List.of(7, 14, 21)));

  /** A collection of {@code count} datasets, created on the stub under test. */
  private String collectionOf(int count) {
    String collectionId = service.createCollection(new CollectionCreateRequest().name("Majors")).getCollectionId();
    for (int i = 0; i < count; i++) {
      String datasetId = service.importDataset("Majors " + i, "BTC/USDT", "2026-11-01T00:00:00Z",
          "2026-11-02T00:00:00Z", "ethereum", null, null,
          "0x0000000000000000000000000000000000000001").datasetId();
      service.moveDataset(datasetId, collectionId);
    }
    return collectionId;
  }

  private String submitGroup(Map<String, Object> selection, Object grid) {
    Map<String, Object> args = new LinkedHashMap<>(selection);
    args.put("strategyCode", "// code");
    args.put("params", grid);
    String text = textOf(call("submit_sweep_group", args));
    assertThat(text).as(text).contains("Group ID: sg-");
    int at = text.indexOf("sg-");
    return text.substring(at, at + 11);
  }

  @Test
  void submitSweepGroupOverACollectionReportsTheFrozenDatasetsAndTheSeed() {
    String collectionId = collectionOf(3);
    String text = textOf(call("submit_sweep_group", Map.of(
        "strategyCode", "// code", "collectionId", collectionId, "params", GROUP_GRID)));

    assertThat(text).contains("Sweep group submitted. Group ID: sg-", "Datasets: 3",
        "frozen at submit", "Grid size: 3 | Runs: 9 across 3 datasets",
        "Seed: 42 (resubmit this seed to repeat the group)", "get_sweep_group_status");
    for (var dataset : service.listDatasets(false, collectionId)) {
      assertThat(text).contains(dataset.datasetId(), dataset.name());
    }
  }

  @Test
  void submitSweepGroupLeavesOutTheExcludedDatasetsOfACollection() {
    String collectionId = collectionOf(3);
    String excluded = service.listDatasets(false, collectionId).get(0).datasetId();

    String text = textOf(call("submit_sweep_group", Map.of("strategyCode", "// code",
        "collectionId", collectionId, "excludeDatasetIds", List.of(excluded), "params", GROUP_GRID)));

    assertThat(text).contains("Datasets: 2").doesNotContain(excluded);
  }

  @Test
  void submitSweepGroupTakesAListOfAtLeastTwoDatasets() {
    String text = textOf(call("submit_sweep_group", Map.of("strategyCode", "// code",
        "datasetIds", List.of("ds_b", "ds_a"), "params", GROUP_GRID, "seed", 4_000_000_000L)));

    assertThat(text).contains("Datasets: 2", "Seed: 4000000000");
    assertThat(text.indexOf("ds_a")).as("frozen in ascending order of id").isLessThan(text.indexOf("ds_b"));
  }

  @Test
  void submitSweepGroupNeedsExactlyOneWayOfNamingTheDatasets() {
    Map<String, Object> grid = Map.of("strategyCode", "// code", "params", GROUP_GRID);
    Map<String, Object> both = new LinkedHashMap<>(grid);
    both.put("collectionId", "dc_1");
    both.put("datasetIds", List.of("ds_a", "ds_b"));
    assertThat(textOf(call("submit_sweep_group", both))).contains("exactly one of collectionId or datasetIds");

    assertThat(textOf(call("submit_sweep_group", grid))).contains("exactly one of collectionId or datasetIds");

    Map<String, Object> single = new LinkedHashMap<>(grid);
    single.put("datasetIds", List.of("ds_a"));
    assertThat(textOf(call("submit_sweep_group", single))).contains("at least 2 datasets", "submit_sweep");

    Map<String, Object> excludeWithoutCollection = new LinkedHashMap<>(grid);
    excludeWithoutCollection.put("datasetIds", List.of("ds_a", "ds_b"));
    excludeWithoutCollection.put("excludeDatasetIds", List.of("ds_a"));
    assertThat(textOf(call("submit_sweep_group", excludeWithoutCollection)))
        .contains("excludeDatasetIds only applies together with collectionId");

    Map<String, Object> notAnArray = new LinkedHashMap<>(grid);
    notAnArray.put("datasetIds", "ds_a,ds_b");
    assertThat(textOf(call("submit_sweep_group", notAnArray))).contains("datasetIds must be an array of strings");
  }

  @Test
  void submitSweepGroupRefusesWhatAGroupDoesNotTakeInsteadOfDroppingIt() {
    RecordingStub stub = new RecordingStub();
    var server = McpTools.build(stub, "https://api.qtsurfer.net/v1");
    Map<String, Object> refused = new LinkedHashMap<>();
    refused.put("exchangeId", "binance");
    refused.put("instrument", "BTC/USDT");
    refused.put("datasetId", "ds_1");
    refused.put("datasetVersionId", "v1");
    refused.put("from", "2026-01-01");
    refused.put("to", "2026-02-01");
    refused.put("walkForward", Map.of("folds", 3));
    refused.put("storeSignals", true);
    refused.put("attachContext", Map.of("risk.score", "72"));
    refused.put("cadence", "1h");

    refused.forEach((name, value) -> {
      Map<String, Object> args = new LinkedHashMap<>(Map.of("strategyCode", STRATEGY,
          "datasetIds", List.of("ds_a", "ds_b"), "params", GROUP_GRID));
      args.put(name, value);
      assertThat(callText(server, "submit_sweep_group", args)).as(name).containsAnyOf(
          name + " does not apply to a sweep group", name + " is not available on a sweep group");
    });
    assertThat(stub.sweepGroup).as("nothing was submitted").isNull();
  }

  @Test
  void submitSweepGroupHandsTheGridAndTheOptionsToTheService() {
    RecordingStub stub = new RecordingStub();
    var server = McpTools.build(stub, "https://api.qtsurfer.net/v1");

    callText(server, "submit_sweep_group", Map.of("strategyCode", STRATEGY,
        "datasetIds", List.of("ds_a", "ds_b"), "params", GROUP_GRID, "type", "kline",
        "objective", "sortino", "sampler", "lhs", "samples", 4, "offset", "1h", "attachDelay", "5s"));

    SweepGroupRequest sent = stub.sweepGroup;
    assertThat(sent.datasetIds()).containsExactly("ds_a", "ds_b");
    assertThat(sent.collectionId()).isNull();
    assertThat(sent.type()).isEqualTo(DataSourceType.KLINE);
    assertThat(sent.objective()).isEqualTo(SweepObjective.SORTINO);
    assertThat(sent.sampler()).isEqualTo(SweepSampler.LHS);
    assertThat(sent.samples()).isEqualTo(4);
    assertThat(sent.offset()).isEqualTo("1h");
    assertThat(sent.attachDelay()).isEqualTo("5s");
    assertThat(sent.seed()).as("no seed given, the platform picks one").isNull();
    assertThat(sent.params()).containsOnlyKeys("rsiPeriod");

    callText(server, "submit_sweep_group", Map.of("strategyCode", STRATEGY,
        "datasetIds", List.of("ds_a", "ds_b"), "params", GROUP_GRID));
    assertThat(stub.sweepGroup.type()).as("a ticker group unless it says kline").isEqualTo(DataSourceType.TICKER);
  }

  @Test
  void validatesGroupOffsetsWithoutSubmittingAndReadsAnOffsetByCompositeRank() {
    RecordingStub stub = new RecordingStub();
    var server = McpTools.build(stub, "https://api.qtsurfer.net/v1");
    var args = Map.<String, Object>of("strategyCode", STRATEGY, "params", GROUP_GRID,
        "datasetIds", List.of("ds_a", "ds_b"), "offsets", List.of("1h", "2h"),
        "baseConfig", Map.of("initialFunding", Map.of("BTC", 2), "entryPct", 15));

    assertThat(callText(server, "validate_sweep_group", args))
        .contains("totalRuns", "ds_b", "offsets", "2h");
    assertThat(stub.sweepGroup).isNull();

    String accepted = callText(server, "submit_sweep_group", args);
    String groupId = accepted.lines().findFirst().orElseThrow().split("Group ID: ")[1];
    assertThat(accepted).contains("Offsets: [1h, 2h]");
    assertThat(stub.sweepGroup.baseConfig().getInitialFunding().getAmountsByCurrency().get("BTC"))
        .isEqualByComparingTo("2");
    assertThat(stub.sweepGroup.baseConfig().getEntryPct()).isEqualTo(15d);
    assertThat(callText(server, "get_sweep_group_status",
        Map.of("groupId", groupId, "rank", "profitRatio,total", "offset", "2h")))
        .contains("Leaderboard order: profitRatio,total", "Offset: 2h");
  }

  @Test
  void readsBacktestHistoryAndPaperSnapshot() {
    assertThat(textOf(call("list_backtests", Map.of("kind", "group", "limit", 5))))
        .contains("backtests");
    assertThat(textOf(call("get_live_run_paper", Map.of("runId", "test-run"))))
        .startsWith("{");
  }

  @Test
  void submitSweepGroupRejectsAGridOrAnObjectiveItCannotRun() {
    Map<String, Object> datasets = Map.of("strategyCode", "// code", "datasetIds", List.of("ds_a", "ds_b"));
    assertThat(textOf(call("submit_sweep_group", datasets))).contains("params");

    Map<String, Object> unknownObjective = new LinkedHashMap<>(datasets);
    unknownObjective.put("params", GROUP_GRID);
    unknownObjective.put("objective", "kelly");
    assertThat(textOf(call("submit_sweep_group", unknownObjective))).contains("sharpe, sortino, pnl, maxdd");
  }

  @Test
  void sweepGroupToolsDeclareTheirInputs() {
    var submit = tool("submit_sweep_group").tool().inputSchema();
    assertThat(submit.properties()).containsKeys("strategyCode", "collectionId", "excludeDatasetIds",
        "datasetIds", "type", "params", "objective", "sampler", "samples", "seed", "offset",
        "attachDelay", "equityCurve", "offsets", "baseConfig")
        .doesNotContainKeys("exchangeId", "instrument", "from", "to", "datasetId",
            "walkForward", "storeSignals", "attachContext", "cadence");
    assertThat(submit.required()).containsExactlyInAnyOrder("strategyCode", "params");

    var status = tool("get_sweep_group_status").tool().inputSchema();
    assertThat(status.properties()).containsOnlyKeys("groupId", "rank", "offset", "topN");
    assertThat(status.required()).containsExactly("groupId");

    var cancel = tool("cancel_sweep_group").tool().inputSchema();
    assertThat(cancel.properties()).containsOnlyKeys("groupId");
    assertThat(cancel.required()).containsExactly("groupId");
  }

  @Test
  void getSweepGroupStatusShowsTheFirstRowsAndSaysWhatAbsentFiguresMean() {
    String groupId = submitGroup(Map.of("collectionId", collectionOf(3)), WIDE_GRID);
    String text = textOf(call("get_sweep_group_status", Map.of("groupId", groupId, "topN", 50)));

    assertThat(text).contains("Sweep group " + groupId + ": COMPLETED", "Leaderboard order: winRate",
        "Progress: 3/3 datasets ended, 120/120 runs", "Datasets (3):",
        "showing 25 of 25 rows carried", "40 row(s) available", "truncated");
    // The first vector gained everywhere: no loss to divide by, so no profitRatio, and it ranks best.
    assertThat(text).contains("#1 gridIx=0  entries=3/3  wins=3  winRate=100.0%  "
        + "profitRatio=absent (no entry lost: ranks as the best)  totalPnlPct=9.6000");
    // The next one lost on the first dataset only.
    assertThat(text).contains("#2 gridIx=1  entries=3/3  wins=2  winRate=66.7%  profitRatio=1.9500");
    // The last one entered no dataset: nothing to rate, and its cells say they do not count.
    assertThat(text).contains("#25 gridIx=24  entries=0/3  wins=0  winRate=absent (no entries)  "
        + "profitRatio=absent (no entries)");
    assertThat(text).contains("entered=false  trades=0", "(does not count)");
    assertThat(text).doesNotContain("winRate=0.0%");
  }

  @Test
  void getSweepGroupStatusCapsTheLeaderboardAndPrintsCellsOnlyForTheRowsItShows() {
    String groupId = submitGroup(Map.of("collectionId", collectionOf(3)), WIDE_GRID);
    String text = textOf(call("get_sweep_group_status", Map.of("groupId", groupId)));

    assertThat(text)
        .contains("showing 10 of 25 rows carried")
        .contains("40 row(s) available")
        .contains("15 carried row(s) not shown");
    assertThat(text.lines().filter(l -> l.startsWith("#")).count()).isEqualTo(10);
    assertThat(text.lines().filter(l -> l.contains("entered=")).count())
        .as("three datasets for each of the ten rows shown").isEqualTo(30);

    String three = textOf(call("get_sweep_group_status", Map.of("groupId", groupId, "topN", 3)));
    assertThat(three.lines().filter(l -> l.startsWith("#")).count()).isEqualTo(3);
    String clamped = textOf(call("get_sweep_group_status", Map.of("groupId", groupId, "topN", 500)));
    assertThat(clamped.lines().filter(l -> l.startsWith("#")).count()).isEqualTo(25);
  }

  @Test
  void getSweepGroupStatusReadsTheSameGroupInAnotherOrder() {
    String groupId = submitGroup(Map.of("datasetIds", List.of("ds_a", "ds_b")), GROUP_GRID);

    assertThat(textOf(call("get_sweep_group_status", Map.of("groupId", groupId, "rank", "total"))))
        .contains("Leaderboard order: total");
    assertThat(textOf(call("get_sweep_group_status", Map.of("groupId", groupId, "rank", "profitRatio"))))
        .contains("Leaderboard order: profitRatio");
    assertThat(textOf(call("get_sweep_group_status", Map.of("groupId", groupId, "rank", "PROFITRATIO"))))
        .as("the order is not case-sensitive").contains("Leaderboard order: profitRatio");

    var unknown = call("get_sweep_group_status", Map.of("groupId", groupId, "rank", "sharpe"));
    assertThat(unknown.isError()).isEqualTo(Boolean.TRUE);
    assertThat(textOf(unknown)).contains("Unknown rank 'sharpe'", "winRate, profitRatio, total");
  }

  @Test
  void getSweepGroupStatusSpellsOutAPartialGroupAndItsFailedDatasets() {
    ExecuteSweepGroupResult partial = new ExecuteSweepGroupResult()
        .groupId("sg-partial")
        .status(ExecuteSweepGroupResult.StatusEnum.PARTIAL)
        .rank("winRate")
        .datasets(List.of(
            new SweepGroupDataset().datasetId("ds_a").name("A").status(SweepGroupDataset.StatusEnum.COMPLETED),
            new SweepGroupDataset().datasetId("ds_b").name("B")
                .status(SweepGroupDataset.StatusEnum.PARTIAL).failReason("shard failed")))
        .progress(new ExecuteSweepGroupResultProgress().datasetsDone(2).datasets(2).runsDone(5L).runs(6L))
        .failed(List.of(new ExecuteSweepGroupResultFailedInner().datasetId("ds_b").reason("shard failed")))
        .leaderboardSize(1).truncated(false)
        .leaderboard(List.of(new SweepGroupVector().rank(1).gridIx(0).datasets(2).entries(1).wins(1)
            .winRate(1.0).totalPnlPct(2.5).aborted(false)));
    BacktestingServiceStub stub = new BacktestingServiceStub() {
      @Override
      public Optional<ExecuteSweepGroupResult> getSweepGroupStatus(String groupId, SweepGroupRank rank) {
        return Optional.of(partial);
      }
    };

    String text = callText(McpTools.build(stub, "https://api.qtsurfer.net/v1"),
        "get_sweep_group_status", Map.of("groupId", "sg-partial"));

    assertThat(text).contains("Sweep group sg-partial: PARTIAL", "Partial: every dataset's sweep has ended",
        "one dataset fewer", "Failed datasets (1):", "- ds_b: shard failed", "ds_b  B", "PARTIAL — shard failed",
        "entries=1/2", "winRate=100.0%", "profitRatio=absent (no entry lost: ranks as the best)");
  }

  @Test
  void getSweepGroupStatusSaysThatARunningGroupsLeaderboardIsPartial() {
    ExecuteSweepGroupResult running = new ExecuteSweepGroupResult()
        .groupId("sg-running")
        .status(ExecuteSweepGroupResult.StatusEnum.RUNNING)
        .progress(new ExecuteSweepGroupResultProgress().datasetsDone(0).datasets(2).runsDone(1L).runs(6L))
        .leaderboardSize(0).truncated(false).leaderboard(List.of());
    BacktestingServiceStub stub = new BacktestingServiceStub() {
      @Override
      public Optional<ExecuteSweepGroupResult> getSweepGroupStatus(String groupId, SweepGroupRank rank) {
        return Optional.of(running);
      }
    };

    String text = callText(McpTools.build(stub, "https://api.qtsurfer.net/v1"),
        "get_sweep_group_status", Map.of("groupId", "sg-running"));

    assertThat(text).contains("Sweep group sg-running: RUNNING", "Progress: 0/2 datasets ended, 1/6 runs",
        "Still running", "its order can change", "No rows yet.");
  }

  @Test
  void getSweepGroupStatusExplainsThatGroupsAreSessionScoped() {
    String text = textOf(call("get_sweep_group_status", Map.of("groupId", "sg-unknown")));
    assertThat(text).contains("was not submitted in this session")
        .contains("cannot be polled or cancelled here");
  }

  @Test
  void getSweepGroupStatusReportsWhyAReadFailed() {
    BacktestingServiceStub stub = new BacktestingServiceStub() {
      @Override
      public Optional<ExecuteSweepGroupResult> getSweepGroupStatus(String groupId, SweepGroupRank rank) {
        throw new RuntimeException("the platform did not answer");
      }
    };
    String text = callText(McpTools.build(stub, "https://api.qtsurfer.net/v1"), "get_sweep_group_status",
        Map.of("groupId", "sg-1"));
    assertThat(text).contains("Failed to read sweep group sg-1", "the platform did not answer")
        .doesNotContain("was not submitted in this session");
  }

  @Test
  void cancelSweepGroupStopsARunningGroupOnceAndThenReportsNothingToStop() {
    String groupId = submitGroup(Map.of("datasetIds", List.of("ds_a", "ds_b")), GROUP_GRID);

    assertThat(textOf(call("cancel_sweep_group", Map.of("groupId", groupId))))
        .contains("Cancellation requested for sweep group " + groupId, "CANCELLED at once");
    assertThat(textOf(call("cancel_sweep_group", Map.of("groupId", groupId))))
        .contains("was not running");
    assertThat(textOf(call("get_sweep_group_status", Map.of("groupId", groupId))))
        .contains("Sweep group " + groupId + ": CANCELLED", "Cancelled: the datasets whose sweep had already finished");
  }

  @Test
  void cancelSweepGroupReportsAnUnknownGroup() {
    assertThat(textOf(call("cancel_sweep_group", Map.of("groupId", "sg-unknown"))))
        .contains("was not submitted in this session");
  }

  @Test
  void aServiceWithoutSweepGroupsAnswersWithAnErrorNotACrash() {
    var bare = McpTools.build(new BacktestingServiceStub() {
      @Override
      public ExecuteSweepGroupAccepted submitSweepGroup(SweepGroupRequest request) {
        throw new UnsupportedOperationException("Sweep groups are unavailable");
      }
    }, "https://api.qtsurfer.net/v1");

    assertThat(callText(bare, "submit_sweep_group", Map.of("strategyCode", "// code",
        "datasetIds", List.of("ds_a", "ds_b"), "params", GROUP_GRID)))
        .contains("Backend error: Sweep groups are unavailable");
  }
}
