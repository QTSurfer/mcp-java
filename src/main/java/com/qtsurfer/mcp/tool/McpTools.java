package com.qtsurfer.mcp.tool;

import com.qtsurfer.api.client.model.BacktestKind;
import com.qtsurfer.api.client.model.LivePaperConfig;
import com.qtsurfer.api.client.model.SweepBaseConfig;
import com.qtsurfer.api.sdk.BacktestHistoryQuery;
import com.qtsurfer.api.client.model.SweepOffsetRow;
import com.qtsurfer.api.client.model.ExchangeListingPage;
import com.qtsurfer.api.sdk.MarketListingsQuery;
import com.fasterxml.jackson.core.JsonProcessingException;
import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.JsonSchema;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import com.qtsurfer.mcp.McpServerRunner;
import com.qtsurfer.api.client.model.CexImportInstrumentUsage;
import com.qtsurfer.api.client.model.Collection;
import com.qtsurfer.api.client.model.CollectionCreateRequest;
import com.qtsurfer.api.client.model.CollectionUpdateRequest;
import com.qtsurfer.api.client.model.Exchange;
import com.qtsurfer.api.client.invoker.ApiClient;
import com.qtsurfer.api.client.model.DataSourceType;
import com.qtsurfer.api.client.model.DatasetImportRequest;
import com.qtsurfer.api.client.model.DatasetImportCexRequest;
import com.qtsurfer.api.client.model.DatasetImportDexRequest;
import com.qtsurfer.api.client.model.PoolDetail;
import com.qtsurfer.api.sdk.errors.QTSError;
import com.qtsurfer.api.client.model.Account;
import com.qtsurfer.api.client.model.AccountUsage;
import com.qtsurfer.api.client.model.LiveListResponse;
import com.qtsurfer.api.client.model.AttachLiveSourceRequest;
import com.qtsurfer.api.client.model.LiveAttachment;
import com.qtsurfer.api.client.model.LiveAttachmentAccepted;
import com.qtsurfer.api.client.model.LiveParamsUpdateResult;
import com.qtsurfer.api.client.model.LiveCommandResult;
import com.qtsurfer.api.client.model.LiveRun;
import com.qtsurfer.api.client.model.LiveRunCompact;
import com.qtsurfer.api.client.model.LiveRunDetail;
import com.qtsurfer.api.client.model.LiveRunWithStream;
import com.qtsurfer.api.client.model.LiveSignal;
import com.qtsurfer.api.client.model.SignalDeliveryPage;
import com.qtsurfer.api.client.model.LiveInstrumentPage;
import com.qtsurfer.api.client.model.LiveTradePage;
import com.qtsurfer.api.client.model.LiveSignalPage;
import com.qtsurfer.api.sdk.LiveSignalsQuery;
import com.qtsurfer.api.sdk.errors.QTSLiveSignalCursorExpiredError;
import com.qtsurfer.api.sdk.LiveRunSnapshot;
import com.qtsurfer.api.client.model.LiveStreamRevoked;
import com.qtsurfer.api.client.model.LiveStreamUrl;
import com.qtsurfer.api.client.model.LiveSourceRequest;
import com.qtsurfer.api.client.model.PublicLiveListResponse;
import com.qtsurfer.api.client.model.PublicLiveRun;
import com.qtsurfer.api.client.model.StartLiveRequest;
import com.qtsurfer.api.client.model.UpdateLiveRequest;
import com.qtsurfer.api.client.model.LiveRunSummary;
import com.qtsurfer.api.client.model.ExecuteSweepAccepted;
import com.qtsurfer.api.client.model.ExecuteSweepGroupAccepted;
import com.qtsurfer.api.client.model.ExecuteSweepGroupResult;
import com.qtsurfer.api.client.model.ExecuteSweepGroupResultFailedInner;
import com.qtsurfer.api.client.model.ExecuteSweepGroupResultProgress;
import com.qtsurfer.api.client.model.ExecuteSweepResult;
import com.qtsurfer.api.client.model.InstrumentDetail;
import com.qtsurfer.api.client.model.SweepGroupCell;
import com.qtsurfer.api.client.model.SweepGroupDataset;
import com.qtsurfer.api.client.model.SweepGroupVector;
import com.qtsurfer.api.client.model.SweepHeatmap;
import com.qtsurfer.api.client.model.SweepHeatmapCell;
import com.qtsurfer.api.client.model.SweepMarginal;
import com.qtsurfer.api.client.model.SweepMarginalPoint;
import com.qtsurfer.api.client.model.SweepProgress;
import com.qtsurfer.api.client.model.SweepRunRow;
import com.qtsurfer.api.client.model.StrategySummary;
import com.qtsurfer.api.client.model.SweepSensitivity;
import com.qtsurfer.api.client.model.WalkForwardResult;
import com.qtsurfer.api.client.model.EquityCurveOptions;
import com.qtsurfer.api.client.model.EquityCurveRequest;
import com.qtsurfer.api.client.model.EquityCurveOutMode;
import com.qtsurfer.api.sdk.ParamAxis;
import com.qtsurfer.api.sdk.BacktestRequest;
import com.qtsurfer.api.sdk.BoundedEquityCurve;
import com.qtsurfer.api.sdk.EquityCurvePoint;
import com.qtsurfer.api.sdk.SweepGroupRank;
import com.qtsurfer.api.sdk.SweepGroupRequest;
import com.qtsurfer.api.sdk.SweepObjective;
import com.qtsurfer.api.sdk.SweepRequest;
import com.qtsurfer.api.sdk.SweepSampler;
import com.qtsurfer.api.sdk.WalkForwardSpec;
import com.qtsurfer.api.sdk.LiveCommandRequestBuilder;
import com.qtsurfer.api.sdk.ValidationOutcome;
import com.qtsurfer.mcp.model.EquityPoint;
import com.qtsurfer.mcp.model.DatasetSummary;
import com.qtsurfer.mcp.model.DatasetUploadResult;
import com.qtsurfer.mcp.model.DatasetUploadStatus;
import com.qtsurfer.mcp.model.DatasetImportResult;
import com.qtsurfer.mcp.model.DatasetImportStatus;
import com.qtsurfer.mcp.model.StrategyCompilation;
import com.qtsurfer.mcp.model.StrategyProperty;
import com.qtsurfer.mcp.model.JobResult;
import com.qtsurfer.mcp.model.JobStatus;
import com.qtsurfer.mcp.model.MarketDataDownload;
import com.qtsurfer.mcp.service.BacktestingService;

import java.util.stream.Collectors;

import java.time.OffsetDateTime;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

/**
 * Builds the MCP tools that expose QTSurfer over the Model Context Protocol.
 *
 * <p>Each {@link SyncToolSpecification} pairs a {@link Tool} (name + description + JSON Schema)
 * with a lambda handler that delegates to {@link BacktestingService}. No MCP protocol detail
 * leaks into the service layer.
 *
 * <p>The descriptions are the interface. An agent calling these tools reads nothing else, so
 * anything it has to know to read an answer correctly — that the leaderboard is plateau-ordered
 * rather than objective-ordered, that a walk-forward sweep answers in a different shape, that a
 * list is session-scoped and not a statement about the account — belongs in the description
 * rather than in a comment here.
 */
public final class McpTools {

  private McpTools() {}

  /** Default sample cap for the inline equity-curve preview in {@code get_job_status}. */
  private static final int PREVIEW_POINTS = 200;
  /** Default sample cap for the dedicated {@code get_equity_curve} tool. */
  private static final int DEFAULT_MAX_POINTS = 500;
  /** Hard upper bound on points returned by {@code get_equity_curve}. */
  private static final int MAX_POINTS_LIMIT = 5000;
  /** Default leaderboard rows returned by {@code get_sweep_status}. */
  private static final int DEFAULT_TOP_N = 10;
  /** Hard upper bound on leaderboard rows returned by {@code get_sweep_status}. */
  private static final int MAX_TOP_N = 50;
  /** Arguments of a single-dataset run that a sweep group has no use for: its data is its datasets. */
  private static final List<String> GROUP_DATA_FIELDS =
      List.of("exchangeId", "instrument", "datasetId", "datasetVersionId", "from", "to");
  /** Arguments of a single-dataset sweep that the platform does not take on a sweep group. */
  private static final List<String> GROUP_UNSUPPORTED_FIELDS =
      List.of("walkForward", "storeSignals", "attachContext", "cadence");

  public static List<SyncToolSpecification> build(BacktestingService service, String apiUrl) {
    return List.of(
        version(apiUrl),
        compileStrategy(service),
        uploadDataset(service),
        importDataset(service),
        listDatasets(service),
        createCollection(service),
        listCollections(service),
        getCollection(service),
        updateCollection(service),
        deleteCollection(service),
        moveDataset(service),
        getDataset(service),
        getDatasetUpload(service),
        getDatasetImport(service),
        finalizeDatasetUpload(service),
        deleteDataset(service),
        listExchanges(service),
        getExchangeListings(service),
        listInstruments(service),
        listPools(service),
        downloadTickers(service),
        downloadKlines(service),
        submitBacktest(service),
        getJobStatus(service),
        cancelBacktest(service),
        getEquityCurve(service),
        listJobs(service),
        submitSweep(service, false),
        submitSweep(service, true),
        getSweepStatus(service),
        getSweepRunEquityCurve(service),
        cancelSweep(service),
        getSweepSensitivity(service),
        listBacktests(service),
        submitSweepGroup(service, false),
        submitSweepGroup(service, true),
        getSweepGroupStatus(service),
        cancelSweepGroup(service),
        listStrategies(service),
        validateStrategy(service),
        getStrategy(service),
        deleteStrategy(service),
        getStrategyCode(service),
        getAccount(service),
        getPlans(service),
        getAccountUsage(service),
        startLive(service),
        attachLiveSource(service),
        detachLiveSource(service),
        getLive(service),
        getLiveRun(service),
        getLiveRunPaper(service),
        getLiveRunDeliveries(service),
        getLiveRunInstruments(service),
        getLiveRunTrades(service),
        stopLive(service),
        rotateLiveStream(service),
        revokeLiveStream(service),
        listLive(service),
        listPublicLive(service),
        updateLive(service),
        updateLiveParams(service),
        sendLiveCommand(service),
        getLiveSignals(service));
  }

  // ---- datasets ------------------------------------------------------------

  private static SyncToolSpecification compileStrategy(BacktestingService service) {
    Tool tool = Tool.builder().name("compile_strategy")
        .description("Compile and register Java or QTScript strategy source without starting a run. Returns the strategy id "
            + "and the platform's best-effort declared @StrategyProperty metadata, suitable for choosing "
            + "submit_sweep parameter names, plus required plan capabilities such as indicators.pro.")
        .inputSchema(schema(Map.of("strategyCode", prop("string", "Complete Java or QTScript strategy source")),
            List.of("strategyCode"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        StrategyCompilation result = service.compileStrategy(required(request.arguments(), "strategyCode"));
        StringBuilder output = new StringBuilder("Strategy compiled. strategyId=").append(result.strategyId());
        if (result.name() != null) output.append("\nName: ").append(result.name());
        if (result.language() != null) output.append("\nLanguage: ").append(result.language());
        output.append("\nRequires: ")
            .append(result.requires().isEmpty() ? "none" : String.join(", ", result.requires()));
        if (result.declaredProperties().isEmpty()) {
          output.append("\nNo declared properties were found.");
        } else {
          output.append("\nDeclared properties:");
          result.declaredProperties().forEach(property -> output.append("\n- ").append(formatProperty(property)));
        }
        return text(output.toString());
      } catch (Exception e) {
        return error("Compilation failed: " + e.getMessage());
      }
    });
  }

  private static String formatProperty(StrategyProperty property) {
    StringBuilder value = new StringBuilder(property.name());
    if (property.defaultValue() != null) value.append(" default=").append(property.defaultValue());
    if (property.min() != null || property.max() != null) {
      value.append(" range=").append(valueOrUnknown(property.min())).append("..").append(valueOrUnknown(property.max()));
    }
    if (property.step() != null) value.append(" step=").append(property.step());
    if (property.type() != null) value.append(" type=").append(property.type());
    if (property.builtIn() != null) value.append(" builtIn=").append(property.builtIn());
    if (property.description() != null && !property.description().isBlank()) {
      value.append(" — ").append(property.description());
    }
    return value.toString();
  }

  private static SyncToolSpecification uploadDataset(BacktestingService service) {
    Tool tool = Tool.builder()
        .name("upload_dataset")
        .description("Create a caller-owned dataset or upload its next version from a local file, then "
            + "start asynchronous ingest. File access is disabled unless the server operator configured "
            + "an upload root; filePath must resolve beneath it. Never pass URLs or file contents. "
            + "A CSV needs a header with required timestamp and close columns; Parquet is accepted as-is. When datasetId is "
            + "absent, name and instrument are required. Returns ids only, never a presigned storage URL; "
            + "poll with get_dataset_upload until READY, then use datasetId with submit_backtest or "
            + "submit_sweep. FAILED requires a corrected new version.")
        .inputSchema(schema(Map.of(
            "datasetId", prop("string", "Existing dataset id for a new version; omit to create one"),
            "name", prop("string", "Dataset name; required when datasetId is omitted"),
            "instrument", prop("string", "CCXT instrument, e.g. BTC/USDT; required for a new dataset"),
            "filePath", prop("string", "Local CSV or Parquet path beneath the server's configured upload root")),
            List.of("filePath")))
        .build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        Map<String, Object> args = request.arguments();
        DatasetUploadResult result = service.uploadDataset(optional(args, "datasetId"), optional(args, "name"),
            optional(args, "instrument"), required(args, "filePath"));
        return text("Dataset upload accepted. datasetId=" + result.datasetId()
            + " uploadId=" + result.uploadId() + " ingestJobId=" + result.ingestJobId()
            + " bytes=" + result.bytes() + "\nPoll get_dataset_upload with datasetId and uploadId.");
      } catch (IllegalArgumentException | IllegalStateException e) {
        return error(e.getMessage());
      } catch (Exception e) {
        return error("Dataset upload failed: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification importDataset(BacktestingService service) {
    Tool tool = Tool.builder().name("import_dataset")
        .description("Create a dataset from CEX market history or DEX pool history. type defaults to dex. "
            + "For cex provide exchange, segment=spot and dataType=ticker|klines. For dex provide network, "
            + "and contract. Optional cadence requests candles at a cadence included in your plan; omission uses "
            + "the plan default. DEX accepts all listed plan cadences; native per-trade history is available only "
            + "when the plan includes that source's native rate and requires protocol and version. A cadence "
            + "outside the plan is a non-retryable 402. Solana supports candles only, uses the plan default "
            + "when cadence is omitted, and needs no protocol or version; pass its case-sensitive base58 pool address "
            + "as written. Older candle ranges can be refused. DEX candle bars can be absent "
            + "for intervals with no trades. The response reports the effective cadence when known. "
            + "Returns datasetId and importId; "
            + "poll get_dataset_import until READY before using the dataset in a run.")
        .inputSchema(schema(mapOf(
            "name", prop("string", "Unique dataset name"),
            "instrument", prop("string", "Pair symbol, e.g. WETH/USDC"),
            "from", prop("string", "Inclusive ISO-8601 timestamp"),
            "to", prop("string", "Exclusive ISO-8601 timestamp"),
            "type", prop("string", "dex (default) or cex"),
            "collectionId", prop("string", "Optional collection ID for the new dataset"),
            "meta", prop("object", "Optional provenance fields in the pool.* or user.* namespaces"),
            "cadence", prop("string", "Optional plan cadence. Explicit cadence requests candles; omission uses the plan default"),
            "exchange", prop("string", "CEX exchange id from list_exchanges"),
            "segment", prop("string", "CEX import segment, currently spot"),
            "dataType", prop("string", "CEX source and resulting dataset type: ticker or klines"),
            "network", prop("string", "DEX network: ethereum, robinhood, or solana (candles only)"),
            "contract", prop("string", "Pool or pair contract address"),
            "protocol", prop("string", "DEX protocol, currently uniswap; provide with version for native per-trade imports"),
            "version", prop("string", "Protocol version, v2 or v3; provide with protocol for native per-trade imports")),
            List.of("name", "instrument", "from", "to"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        Map<String, Object> args = request.arguments();
        String type = optional(args, "type") == null ? "dex" : required(args, "type").trim().toLowerCase(Locale.ROOT);
        DatasetImportRequest body = new DatasetImportRequest().name(required(args, "name"))
            .instrument(required(args, "instrument"))
            .from(OffsetDateTime.parse(required(args, "from"))).to(OffsetDateTime.parse(required(args, "to")))
            .type(DatasetImportRequest.TypeEnum.fromValue(type))
            .collectionId(optional(args, "collectionId"));
        if (args.containsKey("meta")) {
          Map<String, String> meta = new LinkedHashMap<>();
          objectMap(args.get("meta"), "meta").forEach((key, value) -> {
            if (!(value instanceof String text)) throw new IllegalArgumentException("meta values must be strings");
            meta.put(key, text);
          });
          body.meta(meta);
        }
        String cadence = optional(args, "cadence");
        if (cadence != null) {
          body.cadence(DatasetImportRequest.CadenceEnum.fromValue(cadence));
        }
        if ("cex".equals(type)) {
          rejectFields(args, "network", "contract", "protocol", "version");
          body.cex(new DatasetImportCexRequest().exchange(required(args, "exchange"))
              .segment(DatasetImportCexRequest.SegmentEnum.fromValue(required(args, "segment")))
              .dataType(DatasetImportCexRequest.DataTypeEnum.fromValue(required(args, "dataType"))));
        } else {
          rejectFields(args, "exchange", "segment", "dataType");
          String protocol = optional(args, "protocol");
          String version = optional(args, "version");
          if ((protocol == null) != (version == null)) {
            throw new IllegalArgumentException("protocol and version must be provided together");
          }
          DatasetImportDexRequest dex = new DatasetImportDexRequest()
              .network(DatasetImportDexRequest.NetworkEnum.fromValue(required(args, "network")))
              .contract(required(args, "contract"));
          if (protocol != null) {
            dex.id(DatasetImportDexRequest.IdEnum.fromValue(protocol))
                .version(DatasetImportDexRequest.VersionEnum.fromValue(version));
          }
          body.dex(dex);
        }
        DatasetImportResult result = service.importDataset(body);
        String cadenceResult = result.cadence() == null ? "" : " cadence=" + result.cadence();
        return text("Dataset import accepted. datasetId=" + result.datasetId() + " importId=" + result.importId()
            + " ingestJobId=" + result.jobId() + cadenceResult
            + "\nPoll get_dataset_import with datasetId and importId.");
      } catch (QTSError e) {
        String upgrade = e.getUpgradeUrl().map(uri -> " Upgrade plan: " + uri).orElse("");
        String noRetry = e.getPlanRequiredError().isPresent() ? " This plan refusal is not retryable." : "";
        String reason = e.getReason().map(value -> " reason=" + value).orElse("");
        String retryable = e.getRetryable().map(value -> " retryable=" + value).orElse("");
        String retryAfter = e.getResponseHeaders().flatMap(headers -> headers.firstValue("Retry-After"))
            .map(value -> " Retry-After=" + value).orElse("");
        return error("Failed to start dataset import: " + e.getMessage() + reason + retryable + retryAfter
            + noRetry + upgrade);
      } catch (Exception e) {
        return error("Failed to start dataset import: " + e.getMessage());
      }
    });
  }

  private static void rejectFields(Map<String, Object> args, String... names) {
    for (String name : names) {
      if (args.containsKey(name)) throw new IllegalArgumentException(name + " does not belong to this import type");
    }
  }

  private static SyncToolSpecification listDatasets(BacktestingService service) {
    Tool tool = Tool.builder().name("list_datasets")
        .description("List datasets owned by the authenticated account. A dataset becomes runnable only "
            + "after get_dataset_upload reports READY with a version. Set includeDeleted=true to also "
            + "include deleted datasets marked with deletedAt for local catalogue reconciliation.")
        .inputSchema(schema(Map.of(
            "includeDeleted", prop("boolean", "Also include deleted datasets; defaults to false"),
            "collectionId", prop("string", "Collection ID, none for root, or omit for all datasets")),
            List.of())).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        boolean includeDeleted = optionalBoolean(request.arguments(), "includeDeleted", false);
        String collectionId = optional(request.arguments(), "collectionId");
        List<DatasetSummary> datasets = collectionId == null ? service.listDatasets(includeDeleted)
            : service.listDatasets(includeDeleted, collectionId);
        if (datasets.isEmpty()) return text("No datasets found for this account.");
        return text(datasets.stream().map(McpTools::formatDataset).collect(Collectors.joining("\n")));
      } catch (Exception e) {
        return error("Failed to list datasets: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification createCollection(BacktestingService service) {
    Tool tool = Tool.builder().name("create_collection")
        .description("Create a dataset collection with a unique name.")
        .inputSchema(schema(Map.of("name", prop("string", "Collection name"),
            "description", prop("string", "Optional description")), List.of("name"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        Map<String, Object> args = request.arguments();
        return text(formatCollection(service.createCollection(new CollectionCreateRequest()
            .name(required(args, "name")).description(optional(args, "description")))));
      } catch (Exception e) {
        return error("create_collection failed: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification listCollections(BacktestingService service) {
    Tool tool = Tool.builder().name("list_collections")
        .description("List the caller’s dataset collections and their dataset counts.")
        .inputSchema(schema(Map.of(), List.of())).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        List<Collection> collections = service.listCollections();
        if (collections.isEmpty()) return text("No dataset collections.");
        return text(collections.stream().map(McpTools::formatCollection)
            .collect(Collectors.joining("\n")));
      } catch (Exception e) {
        return error("list_collections failed: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification getCollection(BacktestingService service) {
    Tool tool = Tool.builder().name("get_collection")
        .description("Read a dataset collection and its dataset counts.")
        .inputSchema(schema(Map.of("collectionId", prop("string", "Collection ID")), List.of("collectionId"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        Map<String, Object> args = request.arguments();
        return text(formatCollection(service.getCollection(required(args, "collectionId"))));
      } catch (Exception e) {
        return error("get_collection failed: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification updateCollection(BacktestingService service) {
    Tool tool = Tool.builder().name("update_collection")
        .description("Rename a dataset collection, or update its description. Set description to an empty string to clear it.")
        .inputSchema(schema(Map.of("collectionId", prop("string", "Collection ID"),
            "name", prop("string", "New name"), "description", prop("string", "New description or empty string to clear")), List.of("collectionId"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        Map<String, Object> args = request.arguments();
        String name = optional(args, "name");
        Object rawDescription = args.get("description");
        if (rawDescription != null && !(rawDescription instanceof String)) {
          throw new IllegalArgumentException("description must be a string");
        }
        String description = (String) rawDescription;
        if (name == null && description == null) throw new IllegalArgumentException("Supply name or description");
        var body = new CollectionUpdateRequest().name(name).description(description);
        return text(formatCollection(service.updateCollection(required(args, "collectionId"), body)));
      } catch (Exception e) {
        return error("update_collection failed: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification deleteCollection(BacktestingService service) {
    Tool tool = Tool.builder().name("delete_collection")
        .description("Delete a collection and return its datasets to the root. The datasets are kept.")
        .inputSchema(schema(Map.of("collectionId", prop("string", "Collection ID")), List.of("collectionId"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        Map<String, Object> args = request.arguments();
        String id = required(args, "collectionId");
        service.deleteCollection(id);
        return text("Deleted collection " + id + "; its datasets are at the root.");
      } catch (Exception e) {
        return error("delete_collection failed: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification moveDataset(BacktestingService service) {
    Tool tool = Tool.builder().name("move_dataset")
        .description("Move a dataset to a collection or return it to the root if collectionId is omitted.")
        .inputSchema(schema(Map.of("datasetId", prop("string", "Dataset ID"),
            "collectionId", prop("string", "Destination collection ID; omit for root")), List.of("datasetId"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        Map<String, Object> args = request.arguments();
        return text(formatDataset(service.moveDataset(required(args, "datasetId"), optional(args, "collectionId"))));
      } catch (Exception e) {
        return error("move_dataset failed: " + e.getMessage());
      }
    });
  }

  private static String formatCollection(Collection collection) {
    return "Collection " + collection.getCollectionId() + ": " + collection.getName()
        + " | datasets=" + collection.getDatasetCount()
        + (collection.getDatasetCountByType() == null || collection.getDatasetCountByType().isEmpty()
            ? "" : " | byType=" + collection.getDatasetCountByType())
        + (collection.getDescription() == null ? "" : " | description=" + collection.getDescription());
  }

  private static SyncToolSpecification getDataset(BacktestingService service) {
    Tool tool = Tool.builder().name("get_dataset")
        .description("Read metadata, current ready version, and resolved dataset type for one "
            + "caller-owned dataset. A user-data kline backtest requires type=klines; prepare "
            + "rejects other dataset types before queueing.")
        .inputSchema(schema(Map.of("datasetId", prop("string", "Dataset id")), List.of("datasetId"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      String datasetId = required(request.arguments(), "datasetId");
      try {
        return service.getDataset(datasetId).map(McpTools::formatDataset)
            .map(McpTools::text).orElseGet(() -> text("Dataset not found: " + datasetId));
      } catch (Exception e) {
        return error("Failed to get dataset: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification getDatasetUpload(BacktestingService service) {
    Tool tool = Tool.builder().name("get_dataset_upload")
        .description("Poll dataset ingest after upload_dataset or finalize_dataset_upload. READY carries "
            + "the usable version; FAILED means upload a corrected new version.")
        .inputSchema(schema(Map.of(
            "datasetId", prop("string", "Dataset id"),
            "uploadId", prop("string", "Upload id returned by upload_dataset")),
            List.of("datasetId", "uploadId"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      String datasetId = required(request.arguments(), "datasetId");
      String uploadId = required(request.arguments(), "uploadId");
      try {
        return service.getDatasetUpload(datasetId, uploadId).map(McpTools::formatUploadStatus)
            .map(McpTools::text).orElseGet(() -> text("Dataset upload not found."));
      } catch (Exception e) {
        return error("Failed to read dataset upload: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification getDatasetImport(BacktestingService service) {
    Tool tool = Tool.builder().name("get_dataset_import")
        .description("Poll the asynchronous fetch and ingest started by import_dataset. FETCHING and INGESTING "
            + "are non-terminal; READY carries a runnable version and FAILED carries its error.")
        .inputSchema(schema(Map.of("datasetId", prop("string", "Dataset id"),
            "importId", prop("string", "Import id returned by import_dataset")),
            List.of("datasetId", "importId"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      String datasetId = required(request.arguments(), "datasetId");
      String importId = required(request.arguments(), "importId");
      try {
        return service.getDatasetImport(datasetId, importId).map(McpTools::formatImportStatus)
            .map(McpTools::text).orElseGet(() -> text("Dataset import not found."));
      } catch (Exception e) {
        return error("Failed to read dataset import: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification finalizeDatasetUpload(BacktestingService service) {
    Tool tool = Tool.builder().name("finalize_dataset_upload")
        .description("Retry the finalization step only after a file PUT succeeded but the original MCP "
            + "call failed before returning. It never accepts or exposes an upload URL.")
        .inputSchema(schema(Map.of(
            "datasetId", prop("string", "Dataset id"),
            "uploadId", prop("string", "Upload id")), List.of("datasetId", "uploadId"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        String datasetId = required(request.arguments(), "datasetId");
        String uploadId = required(request.arguments(), "uploadId");
        String jobId = service.finalizeDatasetUpload(datasetId, uploadId);
        return text("Dataset ingest finalization accepted. ingestJobId=" + jobId);
      } catch (Exception e) {
        return error("Failed to finalize dataset upload: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification deleteDataset(BacktestingService service) {
    Tool tool = Tool.builder().name("delete_dataset")
        .description("Delete a caller-owned dataset and its versions. This cannot be undone.")
        .inputSchema(schema(Map.of("datasetId", prop("string", "Dataset id to delete")),
            List.of("datasetId"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        String datasetId = required(request.arguments(), "datasetId");
        service.deleteDataset(datasetId);
        return text("Dataset deleted: " + datasetId);
      } catch (Exception e) {
        return error("Failed to delete dataset: " + e.getMessage());
      }
    });
  }

  private static String formatDataset(DatasetSummary dataset) {
    return "Dataset " + dataset.datasetId() + ": " + dataset.name() + " | instrument=" + dataset.instrument()
        + " | type=" + valueOrUnknown(dataset.type())
        + " | currentVersion=" + valueOrUnknown(dataset.currentVersionId()) + " | range="
        + valueOrUnknown(dataset.from()) + " → " + valueOrUnknown(dataset.to()) + " | cadence="
        + valueOrUnknown(dataset.cadence()) + " | dataFormat=" + valueOrUnknown(dataset.dataFormat())
        + (dataset.collectionId() == null ? "" : " | collectionId=" + dataset.collectionId())
        + (dataset.meta() == null || dataset.meta().isEmpty() ? "" : " | meta=" + dataset.meta())
        + (dataset.deletedAt() == null ? "" : " | deletedAt=" + dataset.deletedAt());
  }

  private static String formatUploadStatus(DatasetUploadStatus upload) {
    String value = "Dataset upload " + upload.uploadId() + ": " + upload.status() + " | ingestJobId="
        + valueOrUnknown(upload.ingestJobId());
    if (upload.versionId() != null) {
      value += " | version=" + upload.versionId() + " | rows=" + valueOrUnknown(upload.rows())
          + " | bytes=" + valueOrUnknown(upload.bytes()) + " | cadence=" + valueOrUnknown(upload.cadence())
          + " | gaps=" + valueOrUnknown(upload.gaps());
    }
    return value;
  }

  private static String formatImportStatus(DatasetImportStatus imported) {
    String value = "Dataset import " + imported.importId() + ": " + imported.status() + " | ingestJobId="
        + valueOrUnknown(imported.jobId());
    if (imported.versionId() != null) value += " | version=" + imported.versionId();
    if (imported.error() != null) value += " | error=" + imported.error();
    return value;
  }

  private static String valueOrUnknown(Object value) {
    return value == null ? "unknown" : value.toString();
  }

  // ---- version ------------------------------------------------------------

  private static SyncToolSpecification version(String apiUrl) {
    Tool tool = Tool.builder()
        .name("version")
        .description("Return the qtsurfer-mcp server version and the API endpoint in use.")
        .inputSchema(emptySchema())
        .build();
    String info = McpServerRunner.SERVER_NAME + " " + McpServerRunner.SERVER_VERSION
        + "\nAPI: " + apiUrl;
    return new SyncToolSpecification(tool, (exchange, request) -> text(info));
  }

  // ---- list_exchanges -----------------------------------------------------

  private static SyncToolSpecification getExchangeListings(BacktestingService service) {
    Tool tool = Tool.builder()
        .name("get_exchange_listings")
        .description("Read an exchange's listings, openings, halts, resumptions, and removals. "
            + "Events are newest first subject to the account's plan delay. Follow _links.next "
            + "with its cursor for the next page. Historical event timestamps have limited precision.")
        .inputSchema(schema(Map.of(
            "exchangeId", prop("string", "Exchange identifier, for example binance"),
            "segment", prop("string", "Optional exchange segment, for example spot"),
            "kind", prop("string", "Optional listing event kind"),
            "symbol", prop("string", "Optional exact instrument symbol"),
            "sinceMs", prop("integer", "Earliest event time in epoch milliseconds"),
            "cursor", prop("string", "Opaque continuation position"),
            "limit", prop("integer", "Maximum listing events per page")), List.of("exchangeId")))
        .build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        Map<String, Object> args = request.arguments();
        MarketListingsQuery query = new MarketListingsQuery(optional(args, "segment"),
            optional(args, "kind"), optional(args, "symbol"), asLong(args.get("sinceMs")),
            optional(args, "cursor"), asInteger(args.get("limit")));
        ExchangeListingPage page = service.getExchangeListings(required(args, "exchangeId"), query);
        return text(new ApiClient().getObjectMapper().writeValueAsString(page));
      } catch (Exception e) {
        return error("Failed to read exchange listings: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification listExchanges(BacktestingService service) {
    Tool tool = Tool.builder()
        .name("list_exchanges")
        .description("List available exchanges on the QTSurfer platform. "
            + "Call this first to discover valid exchangeId values for list_instruments and submit_backtest.")
        .inputSchema(emptySchema())
        .build();
    return new SyncToolSpecification(tool,
        (exchange, request) -> {
          try {
            List<Exchange> exchanges = service.listExchanges();
            if (exchanges.isEmpty()) return text("No exchanges available.");
            StringBuilder sb = new StringBuilder("Available exchanges:\n");
            exchanges.forEach(e -> {
              sb.append("- ").append(e.getId()).append(": ").append(e.getName());
              if (e.getDescription() != null && !e.getDescription().isBlank()) {
                sb.append(" — ").append(e.getDescription());
              }
              sb.append(" | venueType=").append(e.getVenueType())
                  .append(" | segments=").append(e.getSegments())
                  .append(" | liveSegments=").append(e.getLiveSegments());
              sb.append('\n');
            });
            return text(sb.toString().stripTrailing());
          } catch (Exception e) {
            return error("Failed to list exchanges: " + e.getMessage());
          }
        });
  }

  // ---- list_instruments ---------------------------------------------------

  private static SyncToolSpecification listInstruments(BacktestingService service) {
    Tool tool = Tool.builder()
        .name("list_instruments")
        .description("List CEX instruments available on an exchange, including data availability. For DEX use list_pools. "
            + "Call list_exchanges first to get a valid exchangeId. "
            + "Use the returned instrument ids with submit_backtest.")
        .inputSchema(schema(
            Map.of("exchangeId", prop("string",
                "Exchange identifier, e.g. 'binance' (spot) or 'binancefutures' (perps)"),
                "segment", prop("string", "Optional market segment: spot or futures")),
            List.of("exchangeId")))
        .build();
    return new SyncToolSpecification(tool,
        (exchange, request) -> {
          try {
            String exchangeId = required(request.arguments(), "exchangeId");
            String segment = optional(request.arguments(), "segment");
            List<InstrumentDetail> instruments = service.listInstruments(exchangeId, segment);
            if (instruments.isEmpty()) return text("No instruments found for exchange: " + exchangeId);
            StringBuilder sb = new StringBuilder(
                "Instruments on " + exchangeId + " (" + instruments.size() + " total):\n");
            instruments.forEach(i -> {
              sb.append("- ").append(i.getId());
              if (i.getLastPrice() != null) {
                sb.append(" (last: ").append(i.getLastPrice()).append(')');
              }
              appendCoverage(sb, i);
              if (i.getSymbol() != null) sb.append(" symbol=").append(i.getSymbol());
              if (i.getSettle() != null) sb.append(" settle=").append(i.getSettle());
              if (i.getVolume24h() != null) sb.append(" volume24h=").append(i.getVolume24h());
              sb.append('\n');
            });
            return text(sb.toString().stripTrailing());
          } catch (IllegalArgumentException e) {
            return error(e.getMessage());
          } catch (Exception e) {
            return error("Failed to list instruments: " + e.getMessage());
          }
        });
  }

  private static SyncToolSpecification listPools(BacktestingService service) {
    Tool tool = Tool.builder().name("list_pools")
        .description("Discover DEX pools for a chain/protocol from list_exchanges. Use the address in id, "
            + "preserving case on Solana. For a Solana live run use a token mint in the pumpfun segment. "
            + "Absent fee, price, quote volume or creation time means unknown; volume24h is in quote tokens.")
        .inputSchema(schema(Map.of("exchangeId", prop("string", "DEX chain id, e.g. robinhood"),
            "segment", prop("string", "Protocol, e.g. uniswap-v3; defaults to the venue's first segment")),
            List.of("exchangeId"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        List<PoolDetail> pools = service.listPools(required(request.arguments(), "exchangeId"),
            optional(request.arguments(), "segment"));
        return text(new ApiClient().getObjectMapper().writeValueAsString(pools));
      } catch (Exception e) {
        return error("Failed to list pools: " + e.getMessage());
      }
    });
  }

  /**
   * Appends a {@code " data: <from> → <to>"} suffix derived from the instrument's
   * coverage, preferring the {@code tickers} window and falling back to
   * {@code klines}. Appends nothing when coverage, both windows, or either
   * endpoint of the chosen window is unavailable.
   */
  private static void appendCoverage(StringBuilder sb, InstrumentDetail instrument) {
    if (instrument.getCoverage() == null) return;
    var coverage = instrument.getCoverage();
    OffsetDateTime from = null;
    OffsetDateTime to = null;
    if (coverage.getTickers() != null) {
      from = coverage.getTickers().getFrom();
      to = coverage.getTickers().getTo();
    } else if (coverage.getKlines() != null) {
      from = coverage.getKlines().getFrom();
      to = coverage.getKlines().getTo();
    }
    if (from == null || to == null) return;
    sb.append(" data: ").append(from.toLocalDate()).append(" → ").append(to.toLocalDate());
  }

  // ---- market-data downloads ---------------------------------------------

  private static SyncToolSpecification downloadTickers(BacktestingService service) {
    return downloadMarketData(service, "download_tickers", "raw ticker events", true);
  }

  private static SyncToolSpecification downloadKlines(BacktestingService service) {
    return downloadMarketData(service, "download_klines", "aggregated exchange-native klines", false);
  }

  private static SyncToolSpecification downloadMarketData(
      BacktestingService service, String name, String kind, boolean tickers) {
    Tool tool = Tool.builder().name(name)
        .description("Stream exactly one UTC hour of " + kind + " to a local file beneath the "
            + "server operator's configured download root, on the server running MCP rather than the "
            + "caller's workstation. hour is YYYY-MM-DDTHH within the recent download window; older hours return "
            + "OUTSIDE_WINDOW and a suggested HTTP import call (method/path/body); translate its body "
            + "into import_dataset arguments if you choose to import. Recent hours may be provisional or "
            + "NOT_YET_AVAILABLE; honour Retry-After for that reason and 503 TEMPORARILY_UNAVAILABLE. "
            + "NO_DATA means the stored hour has no rows. Lastra ts is microseconds; Parquet is milliseconds. format defaults "
            + "to lastra and may be parquet. outputPath is relative to that root; its parent must "
            + "already exist. Existing files are rejected unless overwrite=true. The response "
            + "contains the relative path, byte count, content type, timestamp unit and optional "
            + "provisional-data status/through time, never binary data.")
        .inputSchema(schema(Map.of(
            "exchangeId", prop("string", "Exchange id, e.g. binance"),
            "base", prop("string", "Base asset symbol, e.g. BTC"),
            "quote", prop("string", "Quote asset symbol, e.g. USDT"),
            "hour", prop("string", "UTC hour in YYYY-MM-DDTHH form within the recent download window"),
            "format", prop("string", "Optional output format: lastra (default) or parquet"),
            "outputPath", prop("string", "Relative output file beneath the configured download root"),
            "overwrite", prop("boolean", "Replace an existing regular file atomically; default false")),
            List.of("exchangeId", "base", "quote", "hour", "outputPath"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        Map<String, Object> args = request.arguments();
        MarketDataDownload result = tickers
            ? service.downloadTickers(required(args, "exchangeId"), required(args, "base"),
                required(args, "quote"), required(args, "hour"), optional(args, "format"),
                required(args, "outputPath"), optionalBoolean(args, "overwrite", false))
            : service.downloadKlines(required(args, "exchangeId"), required(args, "base"),
                required(args, "quote"), required(args, "hour"), optional(args, "format"),
                required(args, "outputPath"), optionalBoolean(args, "overwrite", false));
        return text("Downloaded " + result.format() + " segment. outputPath=" + result.outputPath()
            + " bytes=" + result.bytes() + " contentType=" + valueOrUnknown(result.contentType())
            + " timestampUnit=" + valueOrUnknown(result.timestampUnit())
            + " dataStatus=" + valueOrUnknown(result.dataStatus())
            + " dataThrough=" + valueOrUnknown(result.dataThrough()));
      } catch (IllegalArgumentException | IllegalStateException e) {
        return error(e.getMessage());
      } catch (QTSError e) {
        return error(formatDownloadError(e));
      } catch (Exception e) {
        return error("Market-data download failed: " + e.getMessage());
      }
    });
  }

  private static String formatDownloadError(QTSError error) {
    Map<String, Object> recovery = new LinkedHashMap<>();
    error.getReason().ifPresent(value -> recovery.put("reason", value));
    error.getNext().ifPresent(value -> recovery.put("next", value));
    error.getResponseHeaders().flatMap(headers -> headers.firstValue("Retry-After"))
        .ifPresent(value -> recovery.put("Retry-After", value));
    String detail = "";
    if (!recovery.isEmpty()) {
      try {
        detail = "\nRecovery: " + new ApiClient().getObjectMapper().writeValueAsString(recovery);
      } catch (JsonProcessingException ignored) {
        detail = "\nRecovery reason: " + error.getReason().orElse("unknown");
      }
    }
    return "Market-data download failed: " + error.getMessage() + detail;
  }

  // ---- submit_backtest ----------------------------------------------------

  private static SyncToolSpecification submitBacktest(BacktestingService service) {
    Tool tool = Tool.builder()
        .name("submit_backtest")
        .description("Compile a Java strategy and queue a backtesting run on QTSurfer. "
            + "Returns the job ID immediately — poll with get_job_status. "
            + "Provide either exchangeId plus instrument, or datasetId (the server derives exchangeId=user). "
            + "Set type=kline for a strategy that reads candles; the default, ticker, is for one that reads "
            + "trades. A kline strategy submitted as a ticker run ends FAILED with the platform's reason, and a "
            + "kline run over a datasetId needs a ready dataset version of type=klines (a ticker run accepts either). "
            + "Set storeSignals only for selected runs that need emitted signals: it is disabled by default "
            + "and retained signals consume the account's storage quota. "
            + "To try the same strategy at many parameter settings, use submit_sweep instead of "
            + "calling this in a loop. Set attachContext to give a strategy that reads notice data in "
            + "onAttach the data a notice would deliver live. Set cadence to run at a bar width other "
            + "than the default; the response reports the cadence the run uses. "
            + "If execution returns HTTP 409 because the "
            + "compiled strategy is incompatible with the current engine, register the same source again "
            + "and resubmit with the new compilation; do not retry the stale compiled strategy.")
        .inputSchema(schema(
            mapOf(
                "strategyCode", prop("string",
                    "Complete Java source of the strategy class to compile and run"),
                "exchangeId",   prop("string",
                    "Exchange identifier for an instrument source; omit for datasetId"),
                "instrument",   prop("string",
                    "CCXT instrument symbol; mutually exclusive with datasetId"),
                "datasetId", prop("string", "Ready caller-uploaded dataset id; mutually exclusive with instrument"),
                "datasetVersionId", prop("string", "Optional historical version of datasetId"),
                "from",         prop("string", "Backtest start date, ISO-8601 (e.g. 2024-01-01)"),
                "to",           prop("string", "Backtest end date, ISO-8601 (e.g. 2024-03-31)"),
                "params", prop("object", "Optional scalar strategy properties for this one run; values are numbers, strings, or booleans"),
                "storeSignals", prop("boolean", "Optional, false by default. Retain emitted signals for this run; consumes storage quota"),
                "offset", prop("string", "Attach after this duration or at this ISO-8601 date-time"),
                "attachDelay", prop("string", "Additional attach delay, such as 5s"),
                "attachContext", attachContextProp("the run"),
                "cadence", cadenceProp("the run"),
                "baseConfig", simulationConfigProp(),
                "equityCurve", prop("object", "Optional {resample,differential,outMode}; outMode is array, short or url"),
                "type", dataTypeProp()),
            List.of("strategyCode", "from", "to")))
        .build();
    return new SyncToolSpecification(tool,
        (exchange, request) -> {
          try {
            Map<String, Object> args = request.arguments();
            BacktestRequest.Builder builder = BacktestRequest.builder()
                .strategy(required(args, "strategyCode")).from(required(args, "from")).to(required(args, "to"));
            configureBacktestSource(builder, args);
            SweepBaseConfig base = simulationConfig(args);
            if (base != null) builder.baseConfig(base);
            String offset = optional(args, "offset");
            if (offset != null) builder.offset(offset);
            String attachDelay = optional(args, "attachDelay");
            if (attachDelay != null) builder.attachDelay(attachDelay);
            builder.type(parseDataType(args));
            Map<String, Object> attachContext = objectMap(args.get("attachContext"), "attachContext");
            if (attachContext != null) builder.attachContext(attachContext);
            String cadence = optionalCadence(args);
            if (cadence != null) builder.cadence(cadence);
            Map<String, Object> params = parseBacktestParams(args.get("params"));
            if (!params.isEmpty()) builder.params(params);
            if (args.containsKey("storeSignals")) builder.storeSignals(optionalBoolean(args, "storeSignals", false));
            EquityCurveOptions equityCurve = parseBacktestCurve(args.get("equityCurve"));
            if (equityCurve != null) builder.equityCurve(equityCurve);
            String jobId = service.submitBacktest(builder.build());
            String effectiveCadence = service.getBacktestCadence(jobId).orElse(null);
            return text("Backtest submitted. Job ID: " + jobId
                + (effectiveCadence == null ? "" : "\nCadence: " + effectiveCadence)
                + "\nUse get_job_status with jobId=\"" + jobId + "\" to poll results.");
          } catch (IllegalArgumentException e) {
            return error(e.getMessage());
          } catch (Exception e) {
            return error("Backend error: " + e.getMessage());
          }
        });
  }

  // ---- get_job_status -----------------------------------------------------

  private static SyncToolSpecification getJobStatus(BacktestingService service) {
    Tool tool = Tool.builder()
        .name("get_job_status")
        .description("Get the current status of a backtesting job. "
            + "A failed job may include retryable, indicating whether the same request can succeed on retry, "
            + "and Detail, the reason the platform gave for ending the run without a result. "
            + "A job submitted by this server in this session is answered from its own state and "
            + "needs nothing but the jobId. Any other job id — from the web app, another session, "
            + "or this server before a restart — is read straight off the platform, which "
            + "addresses a backtest result by exchange as well as job, so those need exchangeId "
            + "too and cannot be answered without it. "
            + "Set includeEquityCurve=true to append the equity curve (downsampled to ~"
            + PREVIEW_POINTS + " points) as compact JSON; use get_equity_curve for finer control.")
        .inputSchema(schema(
            Map.of(
                "jobId", prop("string", "Job ID returned by submit_backtest"),
                "exchangeId", prop("string",
                    "Exchange the run was submitted against. Only needed for a job this session "
                        + "did not submit; ignored for one it did."),
                "type", prop("string",
                    "ticker (the default) or kline: the type the run was submitted with. Only needed "
                        + "for a job this session did not submit, like exchangeId; ignored for one it did."),
                "includeEquityCurve", prop("boolean",
                    "When true, append the equity curve (downsampled) to the result. Default false.")),
            List.of("jobId")))
        .build();
    return new SyncToolSpecification(tool,
        (exchange, request) -> {
          Map<String, Object> args = request.arguments();
          String jobId = required(args, "jobId");
          String exchangeId = optional(args, "exchangeId");
          boolean includeCurve = asBool(args == null ? null : args.get("includeEquityCurve"));
          try {
            return service.getJobStatus(jobId, exchangeId, parseDataType(args))
                .map(j -> {
                  String body = formatJobStatus(j.jobId(), j.instrument(), j.exchangeId(),
                      j.status(), j.submittedAt(), j.result(), j.retryable(), j.statusDetail());
                  if (includeCurve && j.result() != null
                      && j.result().equityCurve() != null && !j.result().equityCurve().isEmpty()) {
                    body += "\n\nEquity curve:\n"
                        + equityCurveJson(j.jobId(), j.result().equityCurve(), PREVIEW_POINTS);
                  }
                  return text(body);
                })
                .orElseGet(() -> text(jobNotFound(jobId, exchangeId)));
          } catch (Exception e) {
            return error(e.getMessage());
          }
        });
  }

  /**
   * The message an agent gets for a job id that produced nothing. It has to distinguish the two
   * reasons, because only one of them is recoverable and the recovery is to supply an argument
   * the agent did not know it needed.
   */
  private static String jobNotFound(String jobId, String exchangeId) {
    if (exchangeId == null) {
      return "Job " + jobId + " was not submitted in this session, and no exchangeId was given, "
          + "so the platform could not be asked: a backtest result is addressed by exchange as "
          + "well as job id. Call again with exchangeId set to the exchange the run was submitted "
          + "against (e.g. 'binance') to look it up directly; a kline run also needs type='kline'.";
    }
    return "Job " + jobId + " was not submitted in this session and the platform returned nothing "
        + "for it on exchange " + exchangeId + ". A run is addressed by exchange, type and job id: "
        + "if it was submitted with type=kline, pass type='kline'.";
  }

  // ---- cancel_backtest ------------------------------------------------------

  private static SyncToolSpecification cancelBacktest(BacktestingService service) {
    Tool tool = Tool.builder()
        .name("cancel_backtest")
        .description("Ask the platform to stop a backtest submitted in this session. Unlike "
            + "cancel_sweep, a single backtest has no partial leaderboard to preserve — cancelling "
            + "one stuck in EXECUTING simply abandons it. Only jobs submitted in this session can "
            + "be cancelled; a job id from the web app or another session has no local handle to "
            + "cancel through, whatever get_job_status can read off the platform for it.")
        .inputSchema(schema(
            Map.of("jobId", prop("string", "Job ID returned by submit_backtest")),
            List.of("jobId")))
        .build();
    return new SyncToolSpecification(tool,
        (exchange, request) -> {
          String jobId = required(request.arguments(), "jobId");
          try {
            if (service.cancelBacktest(jobId)) {
              return text("Cancellation requested for job " + jobId
                  + ". Poll get_job_status for the platform's confirmation.");
            }
            return service.getJobStatus(jobId, null).isPresent()
                ? text("Job " + jobId + " was not running, so nothing was cancelled. "
                    + "It had already finished, failed or been cancelled.")
                : text(jobNotFound(jobId, null));
          } catch (Exception e) {
            return error("Failed to cancel job " + jobId + ": " + e.getMessage());
          }
        });
  }

  // ---- get_equity_curve ---------------------------------------------------

  private static SyncToolSpecification getEquityCurve(BacktestingService service) {
    Tool tool = Tool.builder()
        .name("get_equity_curve")
        .description("Return the equity curve of a COMPLETED backtest as compact JSON: parallel "
            + "arrays t[] (epoch-millis timestamps) and equity[] (account equity). Curves longer "
            + "than maxPoints are downsampled, always preserving the first/last points and the "
            + "global min and max (worst drawdown and peak). "
            + "As with get_job_status, a job this session did not submit needs exchangeId.")
        .inputSchema(schema(
            Map.of(
                "jobId", prop("string", "Job ID returned by submit_backtest"),
                "exchangeId", prop("string",
                    "Exchange the run was submitted against. Only needed for a job this session "
                        + "did not submit; ignored for one it did."),
                "type", prop("string",
                    "ticker (the default) or kline: the type the run was submitted with. Only needed "
                        + "for a job this session did not submit, like exchangeId; ignored for one it did."),
                "maxPoints", prop("integer", "Max points to return (default " + DEFAULT_MAX_POINTS
                    + ", max " + MAX_POINTS_LIMIT + "). The curve is downsampled if longer.")),
            List.of("jobId")))
        .build();
    return new SyncToolSpecification(tool,
        (exchange, request) -> {
          Map<String, Object> args = request.arguments();
          String jobId = required(args, "jobId");
          String exchangeId = optional(args, "exchangeId");
          int maxPoints = clamp(asInt(args.get("maxPoints"), DEFAULT_MAX_POINTS), 1, MAX_POINTS_LIMIT);
          DataSourceType type;
          try {
            type = parseDataType(args);
          } catch (IllegalArgumentException e) {
            return error(e.getMessage());
          }
          var summary = service.getJobStatus(jobId, exchangeId, type);
          if (summary.isEmpty()) {
            return text(jobNotFound(jobId, exchangeId));
          }
          JobResult result = summary.get().result();
          if (result == null) {
            return text("Job " + jobId + " has no results yet (status: "
                + summary.get().status() + ").");
          }
          List<EquityPoint> curve = result.equityCurve();
          if (curve == null || curve.isEmpty()) {
            return text("Job " + jobId + " produced no equity curve "
                + "(the strategy may have emitted no yield events).");
          }
          return text(equityCurveJson(jobId, curve, maxPoints));
        });
  }

  // ---- list_jobs ----------------------------------------------------------

  private static SyncToolSpecification listJobs(BacktestingService service) {
    Tool tool = Tool.builder()
        .name("list_jobs")
        .description("List backtesting jobs submitted through this server in this session. "
            + "The API has no operation that lists a caller's jobs, so this cannot fall back to "
            + "the platform: an empty result means this session submitted nothing, not that the "
            + "account has no jobs. A job id obtained elsewhere is still readable — pass it to "
            + "get_job_status together with its exchangeId. "
            + "Optionally filter by status: COMPILING, PREPARING, EXECUTING, COMPLETED, FAILED, CANCELED.")
        .inputSchema(schema(
            Map.of("status", prop("string",
                "Optional status filter. One of: COMPILING, PREPARING, EXECUTING, COMPLETED, FAILED, CANCELED")),
            List.of()))
        .build();
    return new SyncToolSpecification(tool,
        (exchange, request) -> {
          Map<String, Object> args = request.arguments();
          JobStatus statusFilter = null;
          if (args != null) {
            Object raw = args.get("status");
            if (raw instanceof String s && !s.isBlank()) {
              try {
                statusFilter = JobStatus.valueOf(s.toUpperCase(Locale.ROOT));
              } catch (IllegalArgumentException e) {
                return error("Unknown status '" + s + "'. Valid: COMPILING, PREPARING, EXECUTING, COMPLETED, FAILED, CANCELED");
              }
            }
          }
          var jobList = service.listJobs(statusFilter);
          if (jobList.isEmpty()) {
            return text("No jobs found" + (statusFilter != null ? " with status " + statusFilter : "")
                + " in this session.");
          }
          StringBuilder sb = new StringBuilder();
          jobList.forEach(j -> sb.append(j).append('\n'));
          return text(sb.toString().stripTrailing());
        });
  }

  // ---- submit_sweep -------------------------------------------------------

  private static SyncToolSpecification submitSweep(BacktestingService service, boolean validationOnly) {
    Tool tool = Tool.builder()
        .name(validationOnly ? "validate_sweep" : "submit_sweep")
        .description(validationOnly
            ? "Check a parameter sweep's grid, run count, shards and invalid offsets before submitting it. "
                + "Compilation and dataset preparation may still be needed. No sweep is queued. "
                + "Use attachContext to validate the notice data that the strategy would read in onAttach."
            : "Run one strategy over a grid of parameter settings on an instrument or ready dataset and "
            + "window, scored and ranked against a single objective. Use this rather than calling "
            + "submit_backtest in a loop: the platform schedules the whole grid as one job and "
            + "computes the ranking, the plateau scores, the deflated Sharpe per row and the "
            + "probability of backtest overfitting for the search as a whole — none of which a "
            + "loop of independent runs produces. "
            + "This call blocks until the platform accepts the sweep: it compiles the strategy and "
            + "prepares the dataset first, which can take minutes on a long window. If it does "
            + "return late, do not resubmit blindly — an identical resubmission is reported back "
            + "with queued=false and starts nothing new, but any difference starts a second sweep. "
            + "Set walkForward to validate out-of-sample instead of ranking in-sample; that changes "
            + "what runs and the shape of the answer (see get_sweep_status). "
            + "Returns the sweep id: poll it with get_sweep_status, stop it with cancel_sweep, and "
            + "ask which parameter mattered with get_sweep_sensitivity. Those three only answer for "
            + "sweeps submitted in this session. Use validate_sweep to check size and offsets first. "
            + "Set attachContext to give a strategy that reads notice data in onAttach the data a "
            + "notice would deliver live; the whole sweep reads one set of entries. "
            + "Set cadence to run every trial at a bar width other than the default; the response "
            + "reports the cadence the sweep uses. "
            + "To run the same grid over several of your own datasets and rank each vector across all "
            + "of them, use submit_sweep_group. "
            + "If execution returns HTTP 409 because the compiled strategy is incompatible with the "
            + "current engine, register the same source again and resubmit with the new compilation.")
        .inputSchema(schema(
            mapOf(
                "strategyCode", prop("string",
                    "Complete Java source of the strategy class. Compiled once and reused by every "
                        + "trial; the swept names must be settable properties on it."),
                "exchangeId", prop("string",
                    "Exchange identifier for an instrument source; omit for datasetId"),
                "instrument", prop("string",
                    "CCXT instrument symbol; mutually exclusive with datasetId"),
                "datasetId", prop("string", "Ready caller-uploaded dataset id; mutually exclusive with instrument"),
                "datasetVersionId", prop("string", "Optional historical version of datasetId"),
                "from", prop("string", "Sweep window start, ISO-8601 (e.g. 2024-01-01)"),
                "to", prop("string", "Sweep window end, ISO-8601 (e.g. 2024-03-31)"),
                "type", dataTypeProp(),
                "params", gridProp(),
                "objective", prop("string",
                    "Metric to optimize and rank by: sharpe (default), sortino, pnl or maxdd. It is "
                        + "also what get_sweep_sensitivity aggregates unless told otherwise."),
                "sampler", prop("string",
                    "How the grid becomes the vectors actually run: grid (full cross product, the "
                        + "default), random, or lhs (Latin hypercube — better coverage than random "
                        + "for the same budget). random and lhs need samples."),
                "samples", prop("integer",
                    "How many vectors to draw for sampler=random or sampler=lhs. Ignored by grid."),
                "seed", prop("integer",
                    "Reproducibility seed for a sampled sweep. Omit to let the platform pick one; "
                        + "it is reported back, and resubmitting it replays the same draw."),
                "walkForward", Map.of(
                    "type", "object",
                    "description", "Opt into walk-forward validation. {\"folds\":5} splits the window "
                        + "into 5 chained folds, picks the winner in-sample on each and scores it on "
                        + "the fold's unseen tail; optional \"inSamplePct\" (10..90) sets the split. "
                        + "folds must be at least 2. The answer is then one row per fold rather than "
                        + "a ranked grid."),
                "storeSignals", prop("boolean", "Compatibility field. The sweep does not retain emitted signals"),
                "offset", prop("string", "Attach after this duration or at this ISO-8601 date-time"),
                "attachDelay", prop("string", "Additional attach delay, such as 5s"),
                "offsets", Map.of("type", "array", "items", Map.of("type", "string"),
                    "description", "Compare 2–16 attach points. Mutually exclusive with offset and walkForward"),
                "attachContext", attachContextProp("the sweep"),
                "cadence", cadenceProp("the sweep"),
                "baseConfig", simulationConfigProp(),
                "equityCurve", prop("object", "Optional {mode,n,maxPct,resample,differential,outMode}; "
                    + "controls retained sweep-run curves.")),
            List.of("strategyCode", "from", "to", "params")))
        .build();
    return new SyncToolSpecification(tool,
        (exchange, request) -> {
          try {
            Map<String, Object> args = request.arguments();
            SweepRequest.Builder builder = SweepRequest.builder()
                .strategy(required(args, "strategyCode"))
                .from(required(args, "from"))
                .to(required(args, "to"))
                .params(parseParams(args.get("params")));
            configureSweepSource(builder, args);
            SweepBaseConfig base = simulationConfig(args);
            if (base != null) builder.baseConfig(base);
            String offset = optional(args, "offset");
            if (offset != null) builder.offset(offset);
            String attachDelay = optional(args, "attachDelay");
            if (attachDelay != null) builder.attachDelay(attachDelay);
            if (args.get("offsets") instanceof List<?> values) {
              List<String> offsets = new ArrayList<>();
              for (Object value : values) {
                if (!(value instanceof String text)) throw new IllegalArgumentException("offsets must contain strings");
                offsets.add(text);
              }
              builder.offsets(offsets);
            }
            Map<String, Object> attachContext = objectMap(args.get("attachContext"), "attachContext");
            if (attachContext != null) builder.attachContext(attachContext);
            String cadence = optionalCadence(args);
            if (cadence != null) builder.cadence(cadence);
            builder.type(parseDataType(args));
            String objective = optional(args, "objective");
            if (objective != null) builder.objective(parseObjective(objective));
            String sampler = optional(args, "sampler");
            if (sampler != null) builder.sampler(parseSampler(sampler));
            Integer samples = asInteger(args.get("samples"));
            if (samples != null) builder.samples(samples);
            Integer seed = asInteger(args.get("seed"));
            if (seed != null) builder.seed(seed.longValue());
            WalkForwardSpec walkForward = parseWalkForward(args.get("walkForward"));
            if (walkForward != null) builder.walkForward(walkForward);
            if (args.containsKey("storeSignals")) builder.storeSignals(optionalBoolean(args, "storeSignals", false));
            EquityCurveRequest equityCurve = parseSweepCurve(args.get("equityCurve"));
            if (equityCurve != null) builder.equityCurve(equityCurve);

            SweepRequest parsed = builder.build();
            if (validationOnly) {
              var validation = service.validateSweep(parsed);
              return text("Sweep validated. Runs: " + validation.getTotalRuns()
                  + "\nGrid size: " + validation.getGridSize() + "\nShards: " + validation.getShards()
                  + "\nOut-of-range offsets: " + validation.getOutOfRange().stream()
                      .map(offsetIssue -> offsetIssue.getOffset() + ": " + offsetIssue.getReason()).toList());
            }
            ExecuteSweepAccepted accepted = service.submitSweep(parsed);
            String effectiveCadence = service.getSweepCadence(accepted.getSweepId()).orElse(null);
            return text(formatAccepted(accepted, effectiveCadence));
          } catch (IllegalArgumentException | NullPointerException e) {
            return error(e.getMessage());
          } catch (Exception e) {
            return error("Backend error: " + e.getMessage());
          }
        });
  }

  private static String formatAccepted(ExecuteSweepAccepted accepted, String cadence) {
    StringBuilder sb = new StringBuilder("Sweep submitted. Sweep ID: ")
        .append(accepted.getSweepId()).append('\n');
    if (cadence != null) sb.append("Cadence: ").append(cadence).append('\n');
    if (accepted.getTotalRuns() != null) {
      sb.append("Runs: ").append(accepted.getTotalRuns());
      if (accepted.getShards() != null) sb.append(" across ").append(accepted.getShards()).append(" shard(s)");
      sb.append('\n');
    }
    if (accepted.getOffsets() != null && !accepted.getOffsets().isEmpty()) {
      sb.append("Grid size: ").append(accepted.getGridSize()).append(" | Offsets: ")
          .append(accepted.getOffsets()).append('\n');
    }
    if (accepted.getSeed() != null) {
      sb.append("Seed: ").append(accepted.getSeed())
          .append(" (resubmit this seed to replay the same draw)\n");
    }
    if (Boolean.FALSE.equals(accepted.getQueued())) {
      sb.append("Queued: no — an identical sweep already existed, so nothing new was started. "
          + "The id above reads that sweep.\n");
    }
    if (accepted.getWalkForward() != null) {
      var wf = accepted.getWalkForward();
      sb.append("Walk-forward: ").append(wf.getFolds()).append(" folds");
      if (wf.getInSamplePct() != null) sb.append(", ").append(wf.getInSamplePct()).append("% in-sample");
      sb.append(" — the leaderboard will be one row per fold, not a ranked grid.\n");
    }
    sb.append("Poll with get_sweep_status using sweepId=\"").append(accepted.getSweepId()).append("\".");
    return sb.toString();
  }

  // ---- get_sweep_status ---------------------------------------------------

  private static SyncToolSpecification getSweepStatus(BacktestingService service) {
    Tool tool = Tool.builder()
        .name("get_sweep_status")
        .description("Progress and leaderboard of a sweep submitted in this session. "
            + "There is no lookup for a sweep id from anywhere else. "
            + "The leaderboard's default order is plateau, not raw objective: a point's plateau "
            + "score is the worst run in its neighbourhood, so a spike that does not survive small "
            + "parameter moves ranks low, which is the point. Read plateauScore together with "
            + "neighbourCount — neighbourCount 0 means the point had no neighbours in the grid to "
            + "compare against, so its plateau score is unevidenced rather than confirmed, and on "
            + "its own it is indistinguishable from a genuinely robust one. "
            + "Only the top " + DEFAULT_TOP_N + " rows come back by default (raise topN, max "
            + MAX_TOP_N + "); the response always states how many rows it is showing, how many the "
            + "platform sent, and how many it says exist, so rows are never dropped silently. "
            + "On a walk-forward sweep the answer has a different shape: one row per completed "
            + "fold, that fold's winner as it scored out-of-sample, with runIx carrying the fold "
            + "index rather than a grid position, and no plateau score, deflated Sharpe or "
            + "overfitting probability — the out-of-sample numbers are already the honest "
            + "measurement. "
            + "For a multi-offset sweep, robust rows rank each vector at its weakest offset. "
            + "byOffset shows the constituent trials. Pass offset to inspect a single attach point. "
            + "An empty leaderboard is not always an empty answer: when failReason is present the "
            + "sweep finished having scored nothing, usually something the whole grid would have "
            + "hit such as a strategy that could not be loaded. That is a different outcome from a "
            + "sweep that genuinely found nothing, and the leaderboard alone cannot tell them apart.")
        .inputSchema(schema(
            Map.of(
                "sweepId", prop("string", "Sweep ID returned by submit_sweep"),
                "offset", prop("string", "Read one attach point of a sweep submitted with offsets"),
                "rank", prop("string", "Comma-separated robust-view metrics ordered by priority, e.g. winRate,totalPnlPct"),
                "topN", prop("integer", "Leaderboard rows to return (default " + DEFAULT_TOP_N
                    + ", max " + MAX_TOP_N + ")")),
            List.of("sweepId")))
        .build();
    return new SyncToolSpecification(tool,
        (exchange, request) -> {
          Map<String, Object> args = request.arguments();
          String sweepId = required(args, "sweepId");
          int topN = clamp(asInt(args.get("topN"), DEFAULT_TOP_N), 1, MAX_TOP_N);
          try {
            String offset = optional(args, "offset");
            String rank = parseRank(optional(args, "rank"));
            var resultAtOffset = service.getSweepStatus(sweepId, offset, rank);
            return resultAtOffset
                .map(result -> text(formatSweepStatus(sweepId, result, topN)))
                .orElseGet(() -> text(sweepNotFound(sweepId)));
          } catch (Exception e) {
            return error("Failed to read sweep " + sweepId + ": " + e.getMessage());
          }
        });
  }

  private static String sweepNotFound(String sweepId) {
    return "Sweep " + sweepId + " was not submitted in this session. Sweeps are only readable "
        + "through the handle their submission returned, so a sweep id from another session or "
        + "another client cannot be polled, cancelled or analysed here.";
  }

  // ---- get_sweep_run_equity_curve -----------------------------------------

  private static SyncToolSpecification getSweepRunEquityCurve(BacktestingService service) {
    Tool tool = Tool.builder()
        .name("get_sweep_run_equity_curve")
        .description("Return one retained sweep trial's equity curve as compact JSON. The server "
            + "always receives its compact differential format request; MCP returns normalized "
            + "absolute epoch-millis timestamps and equity values. maxResample defaults to "
            + BoundedEquityCurve.DEFAULT_MAX_RESAMPLE + " and cannot exceed "
            + BoundedEquityCurve.MAX_MAX_RESAMPLE + ". The platform may enforce a lower limit "
            + "for the authenticated plan. Only sweeps submitted in this MCP session are "
            + "readable because their request and exchange provenance stay in the session handle.")
        .inputSchema(schema(
            Map.of(
                "sweepId", prop("string", "Sweep ID returned by submit_sweep"),
                "runIx", prop("integer", "Trial index from get_sweep_status"),
                "maxResample", prop("integer", "Maximum points to request (default "
                    + BoundedEquityCurve.DEFAULT_MAX_RESAMPLE + ", max "
                    + BoundedEquityCurve.MAX_MAX_RESAMPLE + ")")),
            List.of("sweepId", "runIx")))
        .build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      Map<String, Object> args = request.arguments();
      String sweepId = required(args, "sweepId");
      int runIx = asInt(args.get("runIx"), -1);
      if (runIx < 0) return error("runIx must be zero or greater");
      Integer maxResample = asInteger(args.get("maxResample"));
      try {
        return service.getSweepRunEquityCurve(sweepId, runIx, maxResample)
            .map(curve -> text(sweepEquityCurveJson(sweepId, runIx, curve)))
            .orElseGet(() -> text(sweepNotFound(sweepId)));
      } catch (IllegalArgumentException e) {
        return error(e.getMessage());
      } catch (Exception e) {
        return error("Failed to read sweep curve for " + sweepId + ": " + e.getMessage());
      }
    });
  }

  private static String formatSweepStatus(String sweepId, ExecuteSweepResult r, int topN) {
    StringBuilder sb = new StringBuilder();
    sb.append("Sweep ").append(sweepId).append(": ")
        .append(r.getStatus() == null ? "unknown" : r.getStatus().getValue()).append('\n');
    sb.append("Objective: ").append(r.getObjective() == null ? "default" : r.getObjective().getValue());
    sb.append(" | Order: ").append(r.getOrder() == null ? "default" : r.getOrder().getValue());
    sb.append(" | Ranking applied: ")
        .append(r.getRanking() == null ? "default" : r.getRanking().getValue());
    sb.append('\n');

    if (r.getRank() != null) sb.append("Composite rank: ").append(r.getRank()).append('\n');
    if (r.getView() != null) sb.append("View: ").append(r.getView().getValue()).append('\n');
    if (r.getOffset() != null) sb.append("Offset: ").append(r.getOffset()).append('\n');
    SweepProgress p = r.getProgress();
    if (p != null) {
      sb.append("Progress: ").append(p.getDone()).append('/').append(p.getTotal()).append(" runs");
      if (p.getAborted() != null && p.getAborted() > 0) sb.append(", aborted ").append(p.getAborted());
      if (p.getFailedShards() != null && p.getFailedShards() > 0) {
        sb.append(", failed shards ").append(p.getFailedShards());
      }
      if (p.getCompleted() != null) sb.append(", completed ").append(p.getCompleted());
      if (p.getFailed() != null) sb.append(", failed ").append(p.getFailed());
      if (p.getCancelled() != null) sb.append(", cancelled ").append(p.getCancelled());
      if (p.getEtaSeconds() != null) sb.append(", eta ").append(p.getEtaSeconds()).append("s");
      sb.append('\n');
    }
    if (r.getPbo() != null) {
      sb.append(String.format(Locale.ROOT, "PBO: %.3f", r.getPbo()));
      if (r.getPboSplits() != null) sb.append(" over ").append(r.getPboSplits()).append(" splits");
      sb.append(" — probability the in-sample winner lands below median out-of-sample; above ~0.5 "
          + "the search is selecting noise and the top row is discredited however good it looks.\n");
    }
    if (r.getFailReason() != null && !r.getFailReason().isBlank()) {
      sb.append("Fail reason (first shard to fail): ").append(r.getFailReason()).append('\n');
    }

    WalkForwardResult wf = r.getWalkForward();
    if (wf != null) {
      sb.append("\nWalk-forward: ").append(wf.getFolds()).append(" folds");
      if (wf.getInSamplePct() != null) sb.append(", ").append(wf.getInSamplePct()).append("% in-sample");
      if (wf.getCompletedFolds() != null) sb.append(", ").append(wf.getCompletedFolds()).append(" completed");
      sb.append('\n');
      sb.append(wf.getParamDrift() != null
          ? String.format(Locale.ROOT, "Param drift: %.3f%n", wf.getParamDrift())
          : "Param drift: not reported — it could not be computed (fewer than two folds finished, "
              + "or no stored grid to place the winners on). Absent is not zero; zero would mean "
              + "winners that never moved.\n");
      sb.append("Rows below are one per completed fold; runIx is the fold index.\n");
    }

    List<SweepRunRow> board = r.getLeaderboard() == null ? List.of() : r.getLeaderboard();
    sb.append('\n').append(leaderboardHeader(board.size(), r.getLeaderboardSize(),
        Boolean.TRUE.equals(r.getTruncated()), topN));
    if (board.isEmpty()) {
      sb.append(r.getFailReason() != null && !r.getFailReason().isBlank()
          ? "\nNo rows: the sweep finished having scored nothing — see the fail reason above."
          : "\nNo rows yet.");
      return sb.toString();
    }
    for (SweepRunRow row : board.subList(0, Math.min(topN, board.size()))) {
      sb.append('\n').append(formatRow(row));
    }
    return sb.toString();
  }

  /**
   * States the three numbers that a capped leaderboard has to keep apart: how many rows this
   * answer shows, how many the platform's response carried, and how many it says exist. Two of
   * them can differ for different reasons — this tool's cap and the platform's own — and
   * collapsing them would make either one look like the other.
   */
  private static String leaderboardHeader(int carried, Integer available, boolean truncated, int topN) {
    int shown = Math.min(topN, carried);
    StringBuilder sb = new StringBuilder("Leaderboard: showing ").append(shown)
        .append(" of ").append(carried).append(" rows carried by the platform's response");
    if (available != null) {
      sb.append("; it reports ").append(available).append(" row(s) available");
    }
    if (truncated) {
      sb.append(" and flags its own leaderboard as truncated");
    }
    sb.append('.');
    if (shown < carried) {
      sb.append(" ").append(carried - shown).append(" carried row(s) not shown — raise topN (max ")
          .append(MAX_TOP_N).append(").");
    }
    if (truncated || (available != null && available > carried)) {
      sb.append(" Rows beyond what the platform sent are not reachable from this tool.");
    }
    return sb.toString();
  }

  private static String formatRow(SweepRunRow row) {
    StringBuilder sb = new StringBuilder();
    if (row.getRank() != null) sb.append('#').append(row.getRank()).append(' ');
    sb.append("runIx=").append(row.getRunIx());
    if (row.getVectorIx() != null) sb.append("  vectorIx=").append(row.getVectorIx());
    if (row.getOffset() != null) sb.append("  offset=").append(row.getOffset());
    if (row.getAttachedAt() != null) sb.append("  attachedAt=").append(row.getAttachedAt());
    if (row.getOffsetsDone() != null) sb.append("  offsetsDone=").append(row.getOffsetsDone());
    if (row.getComplete() != null) sb.append("  complete=").append(row.getComplete());
    if (row.getPlateauScore() != null) {
      sb.append(String.format(Locale.ROOT, "  plateau=%.4f", row.getPlateauScore()));
      sb.append(" (neighbours=").append(row.getNeighbourCount());
      if (row.getNeighbourCount() != null && row.getNeighbourCount() == 0) sb.append(", unevidenced");
      sb.append(')');
    }
    appendMetric(sb, "sharpe", row.getSharpe());
    appendMetric(sb, "dSharpe", row.getDeflatedSharpe());
    appendMetric(sb, "sortino", row.getSortino());
    appendMetric(sb, "pnl", row.getPnl());
    appendMetric(sb, "maxDD%", row.getMaxDdPct());
    if (row.getTrades() != null) sb.append("  trades=").append(row.getTrades());
    appendMetric(sb, "win%", row.getWinRate() == null ? null : row.getWinRate() * 100);
    if (Boolean.TRUE.equals(row.getAborted())) sb.append("  ABORTED");
    if (Boolean.TRUE.equals(row.getBelowTradeFloor())) sb.append("  below-trade-floor");
    if (row.getParams() != null) sb.append("  params=").append(row.getParams());
    var across = row.getAcrossOffsets();
    if (across != null) {
      sb.append("\n  acrossOffsets: entries=").append(across.getEntries()).append(" wins=").append(across.getWins());
      appendMetric(sb, "winRate", across.getWinRate());
      appendMetric(sb, "profitRatio", across.getProfitRatio());
      appendMetric(sb, "totalPnlPct", across.getTotalPnlPct());
    }
    if (row.getByOffset() != null && !row.getByOffset().isEmpty()) {
      sb.append("\n  byOffset:");
      for (SweepOffsetRow trial : row.getByOffset()) {
        sb.append("\n    ").append(trial.getOffset()).append(" runIx=").append(trial.getRunIx());
        if (trial.getAttachedAt() != null) sb.append("  attachedAt=").append(trial.getAttachedAt());
        appendMetric(sb, "sharpe", trial.getSharpe());
        appendMetric(sb, "sortino", trial.getSortino());
        appendMetric(sb, "pnl", trial.getPnl());
        appendMetric(sb, "maxDD%", trial.getMaxDdPct());
        if (Boolean.TRUE.equals(trial.getAborted())) sb.append("  ABORTED");
      }
    }
    return sb.toString();
  }

  private static void appendMetric(StringBuilder sb, String label, Double value) {
    if (value != null) sb.append(String.format(Locale.ROOT, "  %s=%.4f", label, value));
  }

  // ---- cancel_sweep -------------------------------------------------------

  private static SyncToolSpecification cancelSweep(BacktestingService service) {
    Tool tool = Tool.builder()
        .name("cancel_sweep")
        .description("Ask the platform to stop a sweep submitted in this session, between "
            + "parameter vectors. The rows already finished stay readable, so get_sweep_status and "
            + "get_sweep_sensitivity keep working afterwards and answer from the partial "
            + "leaderboard — cancelling late is not the same as throwing the work away. A cancel "
            + "that arrives after the last vector has run changes nothing and the sweep simply "
            + "completes. Only sweeps submitted in this session can be cancelled.")
        .inputSchema(schema(
            Map.of("sweepId", prop("string", "Sweep ID returned by submit_sweep")),
            List.of("sweepId")))
        .build();
    return new SyncToolSpecification(tool,
        (exchange, request) -> {
          String sweepId = required(request.arguments(), "sweepId");
          try {
            if (service.cancelSweep(sweepId)) {
              return text("Cancellation requested for sweep " + sweepId
                  + ". It stops between parameter vectors; poll get_sweep_status for the partial "
                  + "leaderboard and the platform's confirmation.");
            }
            return service.getSweepStatus(sweepId).isPresent()
                ? text("Sweep " + sweepId + " was not running, so nothing was cancelled. "
                    + "It had already finished or been cancelled.")
                : text(sweepNotFound(sweepId));
          } catch (Exception e) {
            return error("Failed to cancel sweep " + sweepId + ": " + e.getMessage());
          }
        });
  }

  // ---- get_sweep_sensitivity ----------------------------------------------

  private static SyncToolSpecification getSweepSensitivity(BacktestingService service) {
    Tool tool = Tool.builder()
        .name("get_sweep_sensitivity")
        .description("Which parameter actually mattered — the question a leaderboard cannot "
            + "answer. A leaderboard says which point won; a sweep can spend its whole budget on "
            + "an axis that never moved the objective at all, and the top rows hide that. "
            + "Returns marginals by default: one axis at a time with every other axis collapsed, "
            + "reporting best, mean and worst for each value. Them disagreeing is the signal — a "
            + "value with a high best and a poor mean only works in specific company, which is an "
            + "interaction, and one number would hide it. A flat marginal means the axis did not "
            + "matter over the range swept. Marginals are complete and cost one line per value. "
            + "Pass paramA and paramB together to get the interaction surface for that one pair "
            + "instead. Pair surfaces are quadratic in the axis count, which is why they are not "
            + "returned by default; the platform caps them, and when heatmapsTruncated is set at "
            + "least one pair was left out — a pair you ask for and do not get may be one of those "
            + "rather than one that was never computed. "
            + "Readable while the sweep is still running, where the aggregates describe the runs "
            + "finished so far. Aborted runs are excluded throughout: a run that threw measured "
            + "nothing, and counting it as a bad outcome would invent evidence against a parameter "
            + "value that was never really tested. Only sweeps submitted in this session.")
        .inputSchema(schema(
            Map.of(
                "sweepId", prop("string", "Sweep ID returned by submit_sweep"),
                "objective", prop("string",
                    "Metric to aggregate: sharpe, sortino, pnl or maxdd. Omit to use the objective "
                        + "the sweep was submitted with."),
                "offset", prop("string", "Read sensitivity at one attach point"),
                "paramA", prop("string",
                    "First axis of an interaction surface. Must be given together with paramB; "
                        + "omit both to get marginals."),
                "paramB", prop("string", "Second axis of an interaction surface.")),
            List.of("sweepId")))
        .build();
    return new SyncToolSpecification(tool,
        (exchange, request) -> {
          Map<String, Object> args = request.arguments();
          String sweepId = required(args, "sweepId");
          String paramA = optional(args, "paramA");
          String paramB = optional(args, "paramB");
          if ((paramA == null) != (paramB == null)) {
            return error("paramA and paramB must be given together — one names an axis pair, and "
                + "a pair needs both. Omit both for marginals.");
          }
          SweepObjective objective;
          try {
            String raw = optional(args, "objective");
            objective = raw == null ? null : parseObjective(raw);
          } catch (IllegalArgumentException e) {
            return error(e.getMessage());
          }
          try {
            String offset = optional(args, "offset");
            var resultAtOffset = offset == null ? service.getSweepSensitivity(sweepId, objective)
                : service.getSweepSensitivity(sweepId, objective, offset);
            return resultAtOffset
                .map(s -> text(formatSensitivity(sweepId, s, paramA, paramB)))
                .orElseGet(() -> text(sweepNotFound(sweepId)));
          } catch (Exception e) {
            return error("Failed to read sensitivity for sweep " + sweepId + ": " + e.getMessage());
          }
        });
  }

  private static String formatSensitivity(
      String sweepId, SweepSensitivity s, String paramA, String paramB) {
    StringBuilder sb = new StringBuilder("Sensitivity for sweep ").append(sweepId);
    sb.append(" (objective ").append(s.getObjective() == null ? "default" : s.getObjective().getValue());
    if (s.getStatus() != null) sb.append(", status ").append(s.getStatus().getValue());
    if (s.getRowsAnalysed() != null) sb.append(", ").append(s.getRowsAnalysed()).append(" rows analysed");
    sb.append(")\n");

    if (s.getView() != null) sb.append("View: ").append(s.getView().getValue()).append('\n');
    if (s.getOffset() != null) sb.append("Offset: ").append(s.getOffset()).append('\n');

    boolean heatmapsTruncated = Boolean.TRUE.equals(s.getHeatmapsTruncated());
    if (paramA != null) {
      SweepHeatmap surface = findHeatmap(s.getHeatmaps(), paramA, paramB);
      if (surface == null) {
        sb.append("\nNo interaction surface for ").append(paramA).append(" × ").append(paramB).append('.');
        sb.append(heatmapsTruncated
            ? " heatmapsTruncated is set, so the platform capped the pair surfaces and this pair "
                + "was probably dropped by the cap rather than never computed."
            : " heatmapsTruncated is not set, so the platform returned every pair it computed and "
                + "this one is not among them — check the axis names against the marginals.");
        sb.append("\nAxes swept: ").append(axisNames(s));
        return sb.toString();
      }
      sb.append("\nInteraction ").append(surface.getParamA()).append(" × ").append(surface.getParamB())
          .append(":\n");
      List<SweepHeatmapCell> cells = surface.getCells() == null ? List.of() : surface.getCells();
      for (SweepHeatmapCell cell : cells) {
        sb.append("  ").append(surface.getParamA()).append('=').append(cell.getValueA())
            .append(", ").append(surface.getParamB()).append('=').append(cell.getValueB())
            .append(" → ");
        appendAggregate(sb, cell.getBest(), cell.getMean(), null, cell.getCount());
        sb.append('\n');
      }
      if (heatmapsTruncated) sb.append(truncatedNote());
      return sb.toString().stripTrailing();
    }

    List<SweepMarginal> marginals = s.getMarginals() == null ? List.of() : s.getMarginals();
    if (marginals.isEmpty()) {
      sb.append("\nNo marginals: no completed run has been scored yet.");
      return sb.toString();
    }
    sb.append("\nMarginals (one axis at a time, every other axis collapsed):\n");
    for (SweepMarginal marginal : marginals) {
      sb.append(marginal.getParam()).append(":\n");
      List<SweepMarginalPoint> points = marginal.getPoints() == null ? List.of() : marginal.getPoints();
      for (SweepMarginalPoint point : points) {
        sb.append("  ").append(point.getValue()).append(" → ");
        appendAggregate(sb, point.getBest(), point.getMean(), point.getWorst(), point.getCount());
        sb.append('\n');
      }
    }
    if (heatmapsTruncated) sb.append(truncatedNote());
    return sb.toString().stripTrailing();
  }

  private static String truncatedNote() {
    return "\nheatmapsTruncated is set: the pair surfaces are quadratic in the axis count and the "
        + "platform capped them, so at least one interaction is missing from what it can return.";
  }

  private static String axisNames(SweepSensitivity s) {
    if (s.getMarginals() == null || s.getMarginals().isEmpty()) return "(none reported)";
    return String.join(", ", s.getMarginals().stream().map(SweepMarginal::getParam).toList());
  }

  private static SweepHeatmap findHeatmap(List<SweepHeatmap> heatmaps, String a, String b) {
    if (heatmaps == null) return null;
    for (SweepHeatmap h : heatmaps) {
      boolean straight = a.equals(h.getParamA()) && b.equals(h.getParamB());
      boolean swapped = b.equals(h.getParamA()) && a.equals(h.getParamB());
      if (straight || swapped) return h;
    }
    return null;
  }

  private static void appendAggregate(
      StringBuilder sb, Double best, Double mean, Double worst, Integer count) {
    if (best != null) sb.append(String.format(Locale.ROOT, "best %.4f", best));
    if (mean != null) sb.append(String.format(Locale.ROOT, "  mean %.4f", mean));
    if (worst != null) sb.append(String.format(Locale.ROOT, "  worst %.4f", worst));
    if (count != null) sb.append("  (n=").append(count).append(')');
  }

  // ---- submit_sweep_group -------------------------------------------------

  private static SyncToolSpecification listBacktests(BacktestingService service) {
    Tool tool = Tool.builder().name("list_backtests")
        .description("Read your retained backtests, sweeps and sweep groups, newest first. "
            + "Each item has a result link. Pass the cursor from _links.next for the next page.")
        .inputSchema(schema(Map.of(
            "kind", prop("string", "Optional job kind: backtest, sweep or group"),
            "strategyId", prop("string", "Optional compiled strategy identifier"),
            "limit", prop("integer", "Jobs per page (default 50, maximum 200)"),
            "cursor", prop("string", "Opaque continuation position")), List.of()))
        .build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        Map<String, Object> args = request.arguments();
        String kind = optional(args, "kind");
        var query = new BacktestHistoryQuery(kind == null ? null : BacktestKind.fromValue(kind),
            optional(args, "strategyId"), asInteger(args.get("limit")), optional(args, "cursor"));
        return text(new ApiClient().getObjectMapper().writeValueAsString(service.getBacktests(query)));
      } catch (Exception e) {
        return error("Failed to read backtest history: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification submitSweepGroup(BacktestingService service, boolean validationOnly) {
    Tool tool = Tool.builder()
        .name(validationOnly ? "validate_sweep_group" : "submit_sweep_group")
        .description(validationOnly
            ? "Check a sweep group's selection, grid size, total runs and out-of-range dataset/offset "
                + "pairs. Compiles the strategy without queuing a group. The inputs match submit_sweep_group."
            : "Run one strategy over a grid of parameter settings on several of your own "
            + "datasets at once, and rank each parameter vector by how it did across all of them "
            + "rather than on one. Each dataset gets an ordinary sweep with the same grid, the same "
            + "seed and the same objective, over the whole span of its current version. Use this to "
            + "ask whether a setting holds up beyond the dataset it was tuned on, which a sweep of "
            + "one dataset cannot answer. "
            + "Name the datasets in exactly one of two ways: collectionId, optionally with "
            + "excludeDatasetIds to leave some of its datasets out, or datasetIds with at least "
            + "two datasets. The selection is frozen when the group is accepted: a dataset added to "
            + "the collection later is not in a group already submitted, and the answer lists the "
            + "datasets it froze. "
            + "There is no exchangeId, instrument, from or to: the data is your datasets. A group "
            + "does not take walkForward, storeSignals, attachContext or cadence; for those, "
            + "use submit_sweep on one dataset. Set type=kline when the strategy reads candles: "
            + "every dataset must then hold candles, while a ticker group accepts either. "
            + "This call blocks until the platform accepts the group: it compiles the strategy and "
            + "submits, and the platform then prepares each dataset itself. A rejection names every "
            + "dataset that is refused and why, and nothing is created when any is refused. A "
            + "submit without a seed is given a new one, so it is a new group each time; send the "
            + "seed the answer reports to repeat a group, and an identical resubmission is reported "
            + "back with queued=false and starts nothing new. "
            + "Returns the group id: poll it with get_sweep_group_status and stop it with "
            + "cancel_sweep_group. Both only answer for groups submitted in this session, and "
            + "get_sweep_status cannot read the per-dataset sweeps of a group. A group counts as one "
            + "of your running executions until it ends or you cancel it. "
            + "If execution returns HTTP 409 because the compiled strategy is incompatible with the "
            + "current engine, register the same source again and resubmit with the new compilation.")
        .inputSchema(schema(
            mapOf(
                "strategyCode", prop("string",
                    "Complete Java source of the strategy class. Compiled once and reused by every "
                        + "trial of every dataset; the swept names must be settable properties on it."),
                "collectionId", prop("string",
                    "Run the datasets of this collection that have not been deleted. Mutually "
                        + "exclusive with datasetIds. A collection that does not exist or is not "
                        + "yours is refused."),
                "excludeDatasetIds", Map.of("type", "array", "items", Map.of("type", "string"),
                    "description", "Datasets of the collection to leave out. Only with collectionId. "
                        + "An id that is not in the collection is refused rather than ignored, so a "
                        + "typo is not taken for an exclusion."),
                "datasetIds", Map.of("type", "array", "items", Map.of("type", "string"),
                    "description", "The datasets to run, at least two. Mutually exclusive with "
                        + "collectionId."),
                "type", dataTypeProp(),
                "params", gridProp(),
                "objective", prop("string",
                    "Metric each dataset's own sweep optimizes and ranks by: sharpe (default), "
                        + "sortino, pnl or maxdd. It does not order the group's leaderboard; the "
                        + "rank of get_sweep_group_status does."),
                "sampler", prop("string",
                    "How the grid becomes the vectors actually run: grid (full cross product, the "
                        + "default), random, or lhs (Latin hypercube — better coverage than random "
                        + "for the same budget). random and lhs need samples."),
                "samples", prop("integer",
                    "How many vectors to draw for sampler=random or sampler=lhs. Ignored by grid."),
                "seed", prop("integer",
                    "Reproducibility seed shared by every dataset. Omit to let the platform pick one; "
                        + "it is reported back, and resubmitting it repeats the group."),
                "offset", prop("string",
                    "Attach every trial of every dataset late: a duration from the first data point "
                        + "of each dataset, or an ISO-8601 date-time, the same instant for all. An "
                        + "attach outside the data of any dataset is refused."),
                "offsets", Map.of("type", "array", "items", Map.of("type", "string"),
                    "description", "Two to sixteen attach points per dataset, mutually exclusive with offset."),
                "attachDelay", prop("string", "Additional attach delay, such as 5s"),
                "baseConfig", simulationConfigProp(),
                "equityCurve", prop("object", "Optional {mode,n,maxPct,resample,differential,outMode}; "
                    + "controls which trials retain curves in the sweep of each dataset.")),
            List.of("strategyCode", "params")))
        .build();
    return new SyncToolSpecification(tool,
        (exchange, request) -> {
          try {
            Map<String, Object> args = request.arguments();
            SweepGroupRequest.Builder builder = SweepGroupRequest.builder()
                .strategy(required(args, "strategyCode"));
            rejectGroupFields(args);
            builder.params(parseParams(args.get("params")));
            configureGroupDatasets(builder, args);
            SweepBaseConfig base = simulationConfig(args);
            if (base != null) builder.baseConfig(base);
            String offset = optional(args, "offset");
            if (offset != null) builder.offset(offset);
            List<String> offsets = stringList(args.get("offsets"), "offsets");
            if (offsets != null) builder.offsets(offsets);
            String attachDelay = optional(args, "attachDelay");
            if (attachDelay != null) builder.attachDelay(attachDelay);
            builder.type(parseDataType(args));
            String objective = optional(args, "objective");
            if (objective != null) builder.objective(parseObjective(objective));
            String sampler = optional(args, "sampler");
            if (sampler != null) builder.sampler(parseSampler(sampler));
            Integer samples = asInteger(args.get("samples"));
            if (samples != null) builder.samples(samples);
            Long seed = asLong(args.get("seed"));
            if (seed != null) builder.seed(seed);
            EquityCurveRequest equityCurve = parseSweepCurve(args.get("equityCurve"));
            if (equityCurve != null) builder.equityCurve(equityCurve);

            SweepGroupRequest group = builder.build();
            if (validationOnly) {
              var validation = service.validateSweepGroup(group);
              return text(new ApiClient().getObjectMapper().writeValueAsString(validation));
            }
            return text(formatGroupAccepted(service.submitSweepGroup(group)));
          } catch (IllegalArgumentException | NullPointerException e) {
            return error(e.getMessage());
          } catch (Exception e) {
            return error("Backend error: " + e.getMessage());
          }
        });
  }

  /** Refuse, by name, an argument the group would otherwise silently drop. */
  private static void rejectGroupFields(Map<String, Object> args) {
    for (String name : GROUP_DATA_FIELDS) {
      if (args.get(name) != null) {
        throw new IllegalArgumentException(name + " does not apply to a sweep group: its data is the "
            + "datasets named by collectionId or datasetIds, each over the whole span of its current version");
      }
    }
    for (String name : GROUP_UNSUPPORTED_FIELDS) {
      if (args.get(name) != null) {
        throw new IllegalArgumentException(name + " is not available on a sweep group; use submit_sweep "
            + "on one dataset for it");
      }
    }
  }

  private static void configureGroupDatasets(SweepGroupRequest.Builder builder, Map<String, Object> args) {
    String collectionId = optional(args, "collectionId");
    List<String> datasetIds = stringList(args.get("datasetIds"), "datasetIds");
    List<String> excluded = stringList(args.get("excludeDatasetIds"), "excludeDatasetIds");
    boolean listed = datasetIds != null && !datasetIds.isEmpty();
    if ((collectionId != null) == listed) {
      throw new IllegalArgumentException("Provide exactly one of collectionId or datasetIds");
    }
    if (collectionId != null) {
      builder.collectionId(collectionId);
      if (excluded != null) builder.excludeDatasetIds(excluded);
      return;
    }
    if (excluded != null && !excluded.isEmpty()) {
      throw new IllegalArgumentException("excludeDatasetIds only applies together with collectionId");
    }
    if (datasetIds.size() < 2) {
      throw new IllegalArgumentException(
          "datasetIds must name at least 2 datasets; use submit_sweep to run one dataset");
    }
    builder.datasetIds(datasetIds);
  }

  private static String formatGroupAccepted(ExecuteSweepGroupAccepted accepted) {
    List<SweepGroupDataset> frozen = accepted.getDatasets() == null ? List.of() : accepted.getDatasets();
    StringBuilder sb = new StringBuilder("Sweep group submitted. Group ID: ")
        .append(accepted.getGroupId()).append('\n');
    sb.append("Datasets: ").append(frozen.size())
        .append(" (frozen at submit; a dataset added to a collection later is not in this group)\n");
    for (SweepGroupDataset dataset : frozen) {
      sb.append("- ").append(describeGroupDataset(dataset)).append('\n');
    }
    if (accepted.getGridSize() != null || accepted.getTotalRuns() != null) {
      sb.append("Grid size: ").append(accepted.getGridSize()).append(" | Runs: ")
          .append(accepted.getTotalRuns()).append(" across ").append(frozen.size())
          .append(" datasets\n");
    }
    if (accepted.getSeed() != null) {
      sb.append("Seed: ").append(accepted.getSeed())
          .append(" (resubmit this seed to repeat the group)\n");
    }
    if (accepted.getOffset() != null) {
      sb.append("Offset: ").append(accepted.getOffset());
      if (accepted.getAttachDelay() != null) sb.append(" | Attach delay: ").append(accepted.getAttachDelay());
      sb.append('\n');
    }
    if (accepted.getOffsets() != null && !accepted.getOffsets().isEmpty()) {
      sb.append("Offsets: ").append(accepted.getOffsets()).append('\n');
    }
    if (Boolean.FALSE.equals(accepted.getQueued())) {
      sb.append("Queued: no — an identical group already existed, so nothing new was started. "
          + "The id above reads that group.\n");
    }
    sb.append("Poll with get_sweep_group_status using groupId=\"").append(accepted.getGroupId()).append("\".");
    return sb.toString();
  }

  private static String describeGroupDataset(SweepGroupDataset dataset) {
    StringBuilder sb = new StringBuilder(String.valueOf(dataset.getDatasetId()));
    if (dataset.getName() != null) sb.append("  ").append(dataset.getName());
    if (dataset.getInstrument() != null) sb.append(" (").append(dataset.getInstrument()).append(')');
    if (dataset.getVersionId() != null) sb.append("  version=").append(dataset.getVersionId());
    if (dataset.getFunding() != null) {
      sb.append("  funding=").append(dataset.getFunding());
      if (dataset.getCurrency() != null) sb.append(' ').append(dataset.getCurrency());
    }
    if (dataset.getFrom() != null && dataset.getTo() != null) {
      sb.append("  ").append(dataset.getFrom()).append(" → ").append(dataset.getTo());
    }
    return sb.toString();
  }

  // ---- get_sweep_group_status ---------------------------------------------

  private static SyncToolSpecification getSweepGroupStatus(BacktestingService service) {
    Tool tool = Tool.builder()
        .name("get_sweep_group_status")
        .description("Progress and leaderboard of a sweep group submitted in this session. "
            + "There is no lookup for a group id from anywhere else. "
            + "RUNNING means the sweep of at least one dataset has not ended: the leaderboard then "
            + "counts only the datasets whose sweep has, so it is partial and its order can change "
            + "as the rest arrive; keep polling. COMPLETED, PARTIAL and CANCELLED are final. "
            + "PARTIAL means every dataset's sweep has ended and at least one did not complete: "
            + "failed names each of them with its reason, and the leaderboard still counts what they "
            + "produced, so a vector a dataset did not reach has one dataset fewer. CANCELLED is "
            + "reported at once, with the leaderboard of the datasets that had already finished. "
            + "Each row is one parameter vector scored across the datasets. entries counts the "
            + "datasets where it entered: it closed at least one trade and its run did not abort. "
            + "wins counts the entries that gained, winRate is wins over entries (the share of "
            + "datasets where it gained, not the share of trades that won), profitRatio is the gains "
            + "over the losses across the entries, and totalPnlPct sums pnlPct over the entries, "
            + "not compounded. winRate is absent, not zero, when the vector has no entries; "
            + "profitRatio is absent when it has none and also when no entry lost, which ranks as "
            + "the best, so entries tells the two apart. Every byDataset cell carries entered: "
            + "with entered false its pnlPct and pnl are not a gain or a loss of the vector, because "
            + "it did not trade on that dataset or its run aborted. pnl is in the currency of each "
            + "dataset's instrument and cannot be added across datasets; pnlPct can. "
            + "rank re-reads the same group in another order without running anything again: "
            + "winRate (the default), profitRatio or totalPnlPct, with comma-separated metrics in priority order. "
            + "Pass offset to read one attach point. In a combined multi-offset view, each dataset "
            + "and offset pair counts separately for entries, wins and percentage sums. "
            + "The group is ranked by its own figures, "
            + "never by the sweep objective. "
            + "Only the top " + DEFAULT_TOP_N + " rows come back by default (raise topN, max "
            + MAX_TOP_N + "); the response always states how many rows it is showing, how many the "
            + "platform sent, and how many it says exist, so rows are never dropped silently.")
        .inputSchema(schema(
            Map.of(
                "groupId", prop("string", "Group ID returned by submit_sweep_group"),
                "rank", prop("string",
                    "Comma-separated ranking metrics, e.g. profitRatio,winRate,totalPnlPct"),
                "offset", prop("string", "Read one attach point of a group submitted with offsets"),
                "topN", prop("integer", "Leaderboard rows to return (default " + DEFAULT_TOP_N
                    + ", max " + MAX_TOP_N + ")")),
            List.of("groupId")))
        .build();
    return new SyncToolSpecification(tool,
        (exchange, request) -> {
          Map<String, Object> args = request.arguments();
          String groupId = required(args, "groupId");
          int topN = clamp(asInt(args.get("topN"), DEFAULT_TOP_N), 1, MAX_TOP_N);
          try {
            String rank = parseRank(optional(args, "rank"));
            String offset = optional(args, "offset");
            SweepGroupRank legacy = Arrays.stream(SweepGroupRank.values())
                .filter(value -> value.wire().equals(rank)).findFirst().orElse(null);
            var view = offset == null && (rank == null || legacy != null)
                ? service.getSweepGroupStatus(groupId, legacy)
                : service.getSweepGroupStatus(groupId, rank, offset);
            return view
                .map(result -> text(formatSweepGroupStatus(groupId, result, topN)))
                .orElseGet(() -> text(sweepGroupNotFound(groupId)));
          } catch (IllegalArgumentException e) {
            return error(e.getMessage());
          } catch (Exception e) {
            return error("Failed to read sweep group " + groupId + ": " + e.getMessage());
          }
        });
  }

  private static String sweepGroupNotFound(String groupId) {
    return "Sweep group " + groupId + " was not submitted in this session. Sweep groups are only "
        + "readable through the handle their submission returned, so a group id from another "
        + "session or another client cannot be polled or cancelled here.";
  }

  private static Map<String, Object> simulationConfigProp() {
    return prop("object", "Optional execution settings. initialFunding is a number "
        + "or an object keyed by quote currency. entryPct sizes each entry.");
  }

  private static SweepBaseConfig simulationConfig(Map<String, Object> args) {
    var config = objectMap(args.get("baseConfig"), "baseConfig");
    return config == null ? null : new ApiClient().getObjectMapper().convertValue(config, SweepBaseConfig.class);
  }

  private static String parseRank(String raw) {
    if (raw == null) return null;
    List<String> metrics = new ArrayList<>();
    Set<String> used = new HashSet<>();
    for (String part : raw.split(",", -1)) {
      String metric = switch (part.trim().toLowerCase(Locale.ROOT)) {
        case "winrate" -> "winRate";
        case "profitratio" -> "profitRatio";
        case "total" -> "total";
        case "totalpnlpct" -> "totalPnlPct";
        default -> throw new IllegalArgumentException(
            "Unknown rank '" + part + "'. Valid: winRate, profitRatio, total or totalPnlPct");
      };
      if (!used.add(metric.equals("total") ? "totalPnlPct" : metric)) {
        throw new IllegalArgumentException("Rank metric was named twice: " + metric);
      }
      metrics.add(metric);
    }
    return String.join(",", metrics);
  }

  private static String formatSweepGroupStatus(String groupId, ExecuteSweepGroupResult r, int topN) {
    StringBuilder sb = new StringBuilder();
    ExecuteSweepGroupResult.StatusEnum status = r.getStatus();
    sb.append("Sweep group ").append(groupId).append(": ")
        .append(status == null ? "unknown" : status.getValue()).append('\n');
    sb.append("Leaderboard order: ")
        .append(r.getRank() == null ? "default" : r.getRank()).append('\n');
    if (r.getOffset() != null) sb.append("Offset: ").append(r.getOffset()).append('\n');
    else if (r.getOffsets() != null && !r.getOffsets().isEmpty()) {
      sb.append("Offsets: ").append(r.getOffsets()).append('\n');
    }
    ExecuteSweepGroupResultProgress p = r.getProgress();
    if (p != null) {
      sb.append("Progress: ").append(p.getDatasetsDone()).append('/').append(p.getDatasets())
          .append(" datasets ended, ").append(p.getRunsDone()).append('/').append(p.getRuns())
          .append(" runs\n");
    }
    if (p != null && p.getRunsCompleted() != null) {
      sb.append("Run outcomes: completed ").append(p.getRunsCompleted())
          .append(", failed ").append(p.getRunsFailed())
          .append(", cancelled ").append(p.getRunsCancelled()).append('\n');
    }
    if (status == ExecuteSweepGroupResult.StatusEnum.RUNNING) {
      sb.append("Still running: the leaderboard counts only the datasets whose sweep has ended, so it "
          + "is partial and its order can change.\n");
    } else if (status == ExecuteSweepGroupResult.StatusEnum.PARTIAL) {
      sb.append("Partial: every dataset's sweep has ended and at least one did not complete. The "
          + "leaderboard still counts what they produced, so a vector a dataset did not reach has "
          + "one dataset fewer.\n");
    } else if (status == ExecuteSweepGroupResult.StatusEnum.CANCELLED) {
      sb.append("Cancelled: the datasets whose sweep had already finished stay in the leaderboard; "
          + "the ones cut short add nothing to it.\n");
    }

    List<SweepGroupDataset> datasets = r.getDatasets() == null ? List.of() : r.getDatasets();
    if (!datasets.isEmpty()) {
      sb.append("Datasets (").append(datasets.size()).append("):");
      for (SweepGroupDataset dataset : datasets) {
        sb.append("\n- ").append(describeGroupDataset(dataset));
        if (dataset.getStatus() != null) sb.append("  ").append(dataset.getStatus().getValue());
        if (dataset.getFailReason() != null && !dataset.getFailReason().isBlank()) {
          sb.append(" — ").append(dataset.getFailReason());
        }
      }
      sb.append('\n');
    }
    List<ExecuteSweepGroupResultFailedInner> failed = r.getFailed() == null ? List.of() : r.getFailed();
    if (!failed.isEmpty()) {
      sb.append("Failed datasets (").append(failed.size()).append("):");
      for (ExecuteSweepGroupResultFailedInner entry : failed) {
        sb.append("\n- ").append(entry.getDatasetId()).append(": ").append(entry.getReason());
      }
      sb.append('\n');
    }

    List<SweepGroupVector> board = r.getLeaderboard() == null ? List.of() : r.getLeaderboard();
    sb.append('\n').append(leaderboardHeader(board.size(), r.getLeaderboardSize(),
        Boolean.TRUE.equals(r.getTruncated()), topN));
    if (board.isEmpty()) {
      sb.append(failed.isEmpty() ? "\nNo rows yet."
          : "\nNo rows: the datasets that ended produced nothing to rank — see the failed datasets above.");
      return sb.toString();
    }
    if (r.getOffset() == null && r.getOffsets() != null && !r.getOffsets().isEmpty()) {
      sb.append("\nPer row: entries/runs counts the dataset and offset pairs where the vector entered; "
          + "winRate is the share of those entries that gained.");
    } else {
      sb.append("\nPer row: entries/datasets counts the datasets where the vector entered; winRate is "
        + "the share of those entries that gained (datasets, not trades); profitRatio is gains over "
        + "losses across the entries; totalPnlPct sums pnlPct over the entries.");
    }
    for (SweepGroupVector vector : board.subList(0, Math.min(topN, board.size()))) {
      sb.append('\n').append(formatGroupRow(vector));
    }
    return sb.toString();
  }

  private static String formatGroupRow(SweepGroupVector vector) {
    boolean noEntries = Integer.valueOf(0).equals(vector.getEntries());
    StringBuilder sb = new StringBuilder();
    if (vector.getRank() != null) sb.append('#').append(vector.getRank()).append(' ');
    sb.append("gridIx=").append(vector.getGridIx());
    sb.append("  entries=").append(vector.getEntries()).append('/')
        .append(vector.getRuns() == null ? vector.getDatasets() : vector.getRuns());
    sb.append("  wins=").append(vector.getWins());
    if (vector.getWinRate() != null) {
      sb.append(String.format(Locale.ROOT, "  winRate=%.1f%%", vector.getWinRate() * 100));
    } else {
      sb.append("  winRate=absent (no entries)");
    }
    if (vector.getProfitRatio() != null) {
      sb.append(String.format(Locale.ROOT, "  profitRatio=%.4f", vector.getProfitRatio()));
    } else {
      sb.append(noEntries ? "  profitRatio=absent (no entries)"
          : "  profitRatio=absent (no entry lost: ranks as the best)");
    }
    appendMetric(sb, "totalPnlPct", vector.getTotalPnlPct());
    if (Boolean.TRUE.equals(vector.getAborted())) sb.append("  ABORTED on at least one dataset");
    if (vector.getParams() != null) sb.append("  params=").append(vector.getParams());
    if (vector.getByDataset() != null && !vector.getByDataset().isEmpty()) {
      sb.append("\n  byDataset:");
      for (SweepGroupCell cell : vector.getByDataset()) {
        sb.append("\n    ").append(cell.getDatasetId());
        if (cell.getOffset() != null) sb.append("  offset=").append(cell.getOffset());
        sb.append("  entered=").append(cell.getEntered());
        if (cell.getTrades() != null) sb.append("  trades=").append(cell.getTrades());
        appendMetric(sb, "pnlPct", cell.getPnlPct());
        appendMetric(sb, "pnl", cell.getPnl());
        if (Boolean.TRUE.equals(cell.getAborted())) sb.append("  ABORTED");
        if (Boolean.FALSE.equals(cell.getEntered())) sb.append("  (does not count)");
      }
    }
    return sb.toString();
  }

  // ---- cancel_sweep_group -------------------------------------------------

  private static SyncToolSpecification cancelSweepGroup(BacktestingService service) {
    Tool tool = Tool.builder()
        .name("cancel_sweep_group")
        .description("Ask the platform to stop a sweep group submitted in this session, together with "
            + "the sweep of every dataset in it. The platform reports the group as CANCELLED at once, "
            + "with no wait for runs to drain: the datasets whose sweep had already finished stay in "
            + "the leaderboard, so get_sweep_group_status keeps working and answers from them. Runs "
            + "already in flight run on until they end but add nothing to it. A cancel that arrives "
            + "after the last dataset has finished changes nothing and the group simply completes. "
            + "Returns whether the call stopped a group that was still running. Only groups "
            + "submitted in this session can be cancelled.")
        .inputSchema(schema(
            Map.of("groupId", prop("string", "Group ID returned by submit_sweep_group")),
            List.of("groupId")))
        .build();
    return new SyncToolSpecification(tool,
        (exchange, request) -> {
          String groupId = required(request.arguments(), "groupId");
          try {
            if (service.cancelSweepGroup(groupId)) {
              return text("Cancellation requested for sweep group " + groupId
                  + ". The platform reports the group as CANCELLED at once; poll "
                  + "get_sweep_group_status for the leaderboard of the datasets that had already "
                  + "finished. Runs already in flight add nothing to it.");
            }
            return service.getSweepGroupStatus(groupId).isPresent()
                ? text("Sweep group " + groupId + " was not running, so nothing was cancelled. "
                    + "It had already finished or been cancelled.")
                : text(sweepGroupNotFound(groupId));
          } catch (Exception e) {
            return error("Failed to cancel sweep group " + groupId + ": " + e.getMessage());
          }
        });
  }

  // ---- list_strategies ------------------------------------------------------

  private static SyncToolSpecification listStrategies(BacktestingService service) {
    Tool tool = Tool.builder()
        .name("list_strategies")
        .description("List every strategy registered under this account, most recently compiled "
            + "first. Account-scoped, not session-scoped — unlike list_jobs, this answers for "
            + "strategies compiled through any client, not just this session's submit_backtest "
            + "calls. Omits validation state to stay cheap regardless of how many are registered. "
            + "Use the returned strategyId with delete_strategy or get_strategy_code. "
            + "An empty list means the account has none registered — not an error. Set includeDeleted=true "
            + "to include deleted entries marked with deletedAt for local catalogue reconciliation.")
        .inputSchema(schema(Map.of("includeDeleted",
            prop("boolean", "Also include deleted strategies; defaults to false")), List.of()))
        .build();
    return new SyncToolSpecification(tool,
        (exchange, request) -> {
          try {
            boolean includeDeleted = optionalBoolean(request.arguments(), "includeDeleted", false);
            List<StrategySummary> strategies = service.listStrategies(includeDeleted);
            if (strategies.isEmpty()) return text("No registered strategies.");
            StringBuilder sb = new StringBuilder(
                "Registered strategies (" + strategies.size() + "):\n");
            strategies.forEach(s -> {
              sb.append("- ").append(s.getStrategyId());
              if (s.getName() != null) sb.append("  name=").append(s.getName());
              if (s.getLanguage() != null) sb.append("  language=").append(s.getLanguage().getValue());
              if (s.getDeletedAt() != null) sb.append("  deleted ").append(s.getDeletedAt());
              if (s.getCompiledAt() != null) {
                sb.append("  compiled ").append(s.getCompiledAt());
              }
              if (s.getRequiredSources() != null && !s.getRequiredSources().isEmpty()) {
                sb.append("  needs ").append(String.join(", ", s.getRequiredSources()));
              }
              sb.append('\n');
            });
            return text(sb.toString().stripTrailing());
          } catch (Exception e) {
            return error("Failed to list strategies: " + e.getMessage());
          }
        });
  }

  // ---- delete_strategy --------------------------------------------------------

  private static SyncToolSpecification validateStrategy(BacktestingService service) {
    Tool tool = Tool.builder()
        .name("validate_strategy")
        .description("Request the platform's lightweight validation of a registered strategy. "
            + "Queued means this call started a check; otherwise the returned current state may "
            + "still be pending. Poll get_strategy until validation leaves pending. A passed "
            + "result only means the class loaded and survived its first synthetic event, not that "
            + "the strategy is profitable or production-safe.")
        .inputSchema(schema(Map.of("strategyId", prop("string", "Strategy ID to validate")),
            List.of("strategyId"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      String strategyId = required(request.arguments(), "strategyId");
      try {
        ValidationOutcome outcome = service.validateStrategy(strategyId);
        if (outcome instanceof ValidationOutcome.Queued) {
          return text("Validation queued for strategy " + outcome.strategyId()
              + ". Poll get_strategy for the verdict.");
        }
        ValidationOutcome.NotQueued notQueued = (ValidationOutcome.NotQueued) outcome;
        return text("No validation was queued for strategy " + outcome.strategyId()
            + "; current state:\n" + formatStrategyState(notQueued.state()));
      } catch (IllegalArgumentException e) {
        return error(e.getMessage());
      } catch (Exception e) {
        return error("Failed to validate strategy: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification getStrategy(BacktestingService service) {
    Tool tool = Tool.builder().name("get_strategy")
        .description("Read the detailed current state of a registered strategy, including its "
            + "validation verdict or pending status. A passed validation is only a short "
            + "synthetic-load check, not a profitability guarantee. Obtain strategyId from "
            + "compile_strategy, submit_backtest, submit_sweep, or list_strategies; use "
            + "get_strategy_code to inspect its source or delete_strategy to release it.")
        .inputSchema(schema(Map.of("strategyId", prop("string", "Strategy ID to read")),
            List.of("strategyId"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      String strategyId = required(request.arguments(), "strategyId");
      try {
        return service.getStrategy(strategyId).map(state -> text(formatStrategyState(state)))
            .orElseGet(() -> text("Strategy " + strategyId + " was not found."));
      } catch (Exception e) {
        return error("Failed to read strategy: " + e.getMessage());
      }
    });
  }

  private static String formatStrategyState(com.qtsurfer.api.client.model.StrategyState state) {
    StringBuilder text = new StringBuilder("Strategy ").append(state.getStrategyId())
        .append("\nValidation: ").append(state.getValidation());
    if (state.getName() != null) text.append("\nName: ").append(state.getName());
    if (state.getLanguage() != null) text.append("\nLanguage: ").append(state.getLanguage().getValue());
    if (state.getDeclaredProperties() != null && !state.getDeclaredProperties().isEmpty()) {
      text.append("\nDeclared properties:");
      for (var property : state.getDeclaredProperties()) {
        text.append("\n- ").append(formatProperty(StrategyProperty.from(property)));
      }
    }
    if (state.getCompiledAt() != null) text.append("\nCompiled: ").append(state.getCompiledAt());
    if (state.getValidatedAt() != null) text.append("\nValidated: ").append(state.getValidatedAt());
    if (state.getRequiredSources() != null && !state.getRequiredSources().isEmpty()) {
      text.append("\nRequired sources: ").append(state.getRequiredSources());
    }
    if (state.getDetail() != null && !state.getDetail().isBlank()) {
      text.append("\nDetail: ").append(state.getDetail());
    }
    if (Boolean.TRUE.equals(state.getDryRunIncomplete())) text.append("\nDry run: incomplete");
    if (Boolean.TRUE.equals(state.getValidationStalled())) text.append("\nValidation: stalled");
    if (state.getNotices() != null && !state.getNotices().isEmpty()) {
      text.append("\nNotices: ").append(state.getNotices().size());
      if (state.getNoticesTruncated() != null && state.getNoticesTruncated() > 0) {
        text.append(" (+").append(state.getNoticesTruncated()).append(" truncated)");
      }
    }
    return text.toString();
  }

  private static SyncToolSpecification deleteStrategy(BacktestingService service) {
    Tool tool = Tool.builder()
        .name("delete_strategy")
        .description("Release a registered strategy. Backtests already run against it are "
            + "completely unaffected — deletion only stops the strategy counting against the "
            + "account and stops future validation or re-run under this id. Recompiling identical "
            + "source afterward registers a brand-new strategy under a new id; it does not "
            + "\"undelete\" this one. Use list_strategies to choose an id, get_strategy to inspect its "
            + "state, or get_strategy_code to inspect its source before releasing it.")
        .inputSchema(schema(
            Map.of("strategyId", prop("string",
                "Strategy ID, e.g. from list_strategies")),
            List.of("strategyId")))
        .build();
    return new SyncToolSpecification(tool,
        (exchange, request) -> {
          try {
            String strategyId = required(request.arguments(), "strategyId");
            service.deleteStrategy(strategyId);
            return text("Strategy " + strategyId + " deleted.");
          } catch (IllegalArgumentException e) {
            return error(e.getMessage());
          } catch (Exception e) {
            return error("Failed to delete strategy: " + e.getMessage());
          }
        });
  }

  // ---- get_strategy_code -------------------------------------------------------

  private static SyncToolSpecification getStrategyCode(BacktestingService service) {
    Tool tool = Tool.builder()
        .name("get_strategy_code")
        .description("Fetch the exact source last registered for a strategy id — the same text "
            + "originally compiled, whitespace and comments included. Use get_strategy for its current "
            + "validation state; obtain an id from compile_strategy or list_strategies.")
        .inputSchema(schema(
            Map.of("strategyId", prop("string",
                "Strategy ID, e.g. from list_strategies")),
            List.of("strategyId")))
        .build();
    return new SyncToolSpecification(tool,
        (exchange, request) -> {
          try {
            String strategyId = required(request.arguments(), "strategyId");
            return text(service.getStrategyCode(strategyId));
          } catch (IllegalArgumentException e) {
            return error(e.getMessage());
          } catch (Exception e) {
            return error("Failed to fetch strategy code: " + e.getMessage());
          }
        });
  }

  private static SyncToolSpecification getAccount(BacktestingService service) {
    Tool tool = Tool.builder().name("get_account")
        .description("Read your account tier and hard limits, including dataset count, per-dataset "
            + "size, Cartesian sweep combinations, and total shared storage. Check get_account_usage for current consumption "
            + "before retaining live signals or creating datasets.")
        .inputSchema(emptySchema()).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        Account account = service.getAccount();
        return text("Account tier: " + account.getTier() + "\n"
            + "Key scopes (enforced per protected operation): " + account.getScopes() + "\n"
            + "API key expires at: " + (account.getApiKeyExpiresAt() == null
                ? "not set" : account.getApiKeyExpiresAt()) + " (the current token keeps its own expiry)\n"
            + "Datasets max: " + account.getMaxDatasets() + "\n"
            + "Collections max: " + valueOrUnknown(account.getMaxCollections()) + "\n"
            + "Dataset max bytes: " + account.getMaxDatasetBytes() + "\n"
            + "Maximum Cartesian sweep combinations: " + account.getMaxSweepCartesian() + "\n"
            + "Maximum DEX import range hours: " + valueOrUnknown(account.getMaxImportRangeHours()) + "\n"
            + "Maximum CEX import range hours: " + valueOrUnknown(account.getMaxCexImportRangeHours()) + "\n"
            + "Maximum concurrent imports: " + valueOrUnknown(account.getMaxConcurrentImports()) + "\n"
            + "Maximum CEX history days: " + valueOrUnknown(account.getMaxCexHistoryDays()) + "\n"
            + "Maximum CEX import instruments per market per month: "
            + valueOrUnknown(account.getMaxCexImportInstrumentsPerMonth()) + "\n"
            + "Shared storage max bytes: " + account.getMaxTotalStorageBytes() + "\n"
            + "Live runs max: " + valueOrUnknown(account.getMaxLiveRuns()) + "\n"
            + "Detached runs max: " + valueOrUnknown(account.getMaxDetachedRuns()) + "\n"
            + "Sandbox minimum minutes: " + valueOrUnknown(account.getSandboxMinMinutes()) + "\n"
            + "DEX pools max: " + valueOrUnknown(account.getMaxDexPools()) + "\n"
            + "Live instrument wildcard: " + valueOrUnknown(account.getLiveInstrumentWildcard()));
      } catch (Exception e) {
        return error("Failed to read account limits: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification getPlans(BacktestingService service) {
    Tool tool = Tool.builder().name("get_plans")
        .description("Read the platform's public plan catalogue and compare hard limits.")
        .inputSchema(emptySchema()).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        return text(service.getPlans().getPlans().stream().map(Object::toString)
            .collect(Collectors.joining("\n")));
      } catch (Exception e) {
        return error("Failed to read plans: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification getAccountUsage(BacktestingService service) {
    Tool tool = Tool.builder().name("get_account_usage")
        .description("Read current dataset, strategy, signal and shared-storage usage. "
            + "Datasets, registered strategies and retained signals count toward shared storage; "
            + "check this before enabling relay or retaining large signal histories.")
        .inputSchema(emptySchema()).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        AccountUsage usage = service.getAccountUsage();
        return text("Current account usage:\n"
            + "Datasets: " + usage.getDatasetsUsed() + " (" + usage.getDatasetBytesUsed() + " bytes)\n"
            + "Strategies: " + usage.getStrategiesUsed() + " (" + usage.getStrategyBytesUsed() + " bytes)\n"
            + "Signals: " + usage.getSignalsUsed() + " (" + usage.getSignalBytesUsed() + " bytes)\n"
            + "Shared storage: " + usage.getStorageBytesUsed() + " bytes"
            + (usage.getCexImportMonth() == null ? "" : "\nCEX instruments imported in "
                + usage.getCexImportMonth() + ": " + (usage.getCexImportInstruments() == null
                    ? List.<CexImportInstrumentUsage>of() : usage.getCexImportInstruments()).stream()
                    .map(item -> item.getExchange() + "/" + item.getSegment() + "=" + item.getUsed())
                    .collect(Collectors.joining(", "))));
      } catch (Exception e) {
        return error("Failed to read account usage: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification startLive(BacktestingService service) {
    Tool tool = Tool.builder().name("start_live")
        .description("Start a registered strategy on a CEX feed or one DEX pool, or start it with no source so it waits in WAITING. "
            + "exchange and segment must be supplied together to attach one initial source; venueType defaults to cex. "
            + "DEX requires type=kline and one pool address (EVM) or a base58 mint (Solana); omission and wildcards are invalid. "
            + "Pick exchange/segment from list_exchanges liveSegments. A first run "
            + "begins in SANDBOX; a compilation starts directly in LIVE after an earlier run was "
            + "promoted and none were stopped for exceeding resource limits, unless sandbox=true "
            + "requests another trial. Recompiled strategies start in SANDBOX. The default trial "
            + "uses the plan's shortest duration; sandboxMinutes can request a longer trial (5–1440 minutes). "
            + "Required: strategyId. When a source is supplied, instruments is optional: omission uses the strategy's declared "
            + "instrument selection, or all instruments if it declares none; an explicit array selects "
            + "instruments (for example [\"*\"], [\"*/USDT\"], or [\"BTC/*\"]; wildcard patterns "
            + "require a plan that permits all instruments, and pair matching is case-insensitive). "
            + "type defaults to ticker; optional params must match the strategy's declared properties. "
            + "visibility defaults to private. relay defaults to false; enable only when signals are "
            + "needed because retained signal data consumes shared account storage. Check "
            + "get_account_usage first. HTTP 409 can mean another run is already active, or that the "
            + "compiled strategy is incompatible with the current engine; use the server message to "
            + "distinguish them. For an incompatible strategy, register its source again and retry "
            + "with the new strategy id. This MCP exposes request/response tools, not WebSocket subscriptions.")
        .inputSchema(schema(mapOf(
            "strategyId", prop("string", "Previously compiled strategy id"),
            "venueType", prop("string", "cex (default) or dex"),
            "exchange", prop("string", "Optional initial source exchange id, e.g. binance; provide with segment"),
            "segment", prop("string", "Optional initial source market segment, e.g. spot; provide with exchange"),
            "instruments", Map.of("type", "array", "items", Map.of("type", "string"),
                "description", "Optional symbols; omit to use the strategy's declared selection, or all if none; pair matching is case-insensitive; wildcard patterns like [\"*/USDT\"] require account limits"),
            "type", prop("string", "ticker or kline; defaults to ticker"),
            "params", prop("object", "Optional initial strategy parameter values"),
            "visibility", prop("string", "private (default) or public"),
            "sandbox", prop("boolean", "Repeat the sandbox trial for an already-promoted compiled strategy; false by default. Useful for debugging with sandbox WebSocket history."),
            "sandboxMinutes", prop("integer", "Optional minimum sandbox duration in minutes (5–1440); omitted uses the plan's shortest duration"),
            "paper", prop("object", "Optional simulated trading settings. initialFunding is a number "
                + "or an object keyed by quote currency; entryPct controls entry sizing."),
            "relay", prop("boolean", "Request signal relay; false by default and uses storage"),
            "stream", prop("boolean", "Return a secret plain-WebSocket signal URL; also enables relay"),
            "warmFrom", prop("integer", "Optional seconds of market replay before start; 0 disables warmup, maximum 3600"),
            "name", prop("string", "Optional display name"),
            "description", prop("string", "Optional run description")),
            List.of("strategyId"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        Map<String, Object> args = request.arguments();
        String exchangeId = optional(args, "exchange");
        String segment = optional(args, "segment");
        LiveSourceRequest source = null;
        if (exchangeId != null || segment != null) {
          if (exchangeId == null || segment == null) {
            throw new IllegalArgumentException("exchange and segment must be provided together for an initial source");
          }
          source = liveSource(args, "start_live");
        } else if (args.containsKey("venueType") || args.containsKey("instruments")
            || args.containsKey("type")) {
          throw new IllegalArgumentException("venueType, type, and instruments require an initial exchange and segment");
        }
        StartLiveRequest body = new StartLiveRequest().relay(optionalBoolean(args, "relay", false))
            // The generated request defaults this list to []; null omits it for a WAITING run.
            .sources(source == null ? null : List.of(source));
        var paper = objectMap(args.get("paper"), "paper");
        if (paper != null) {
          body.paper(new ApiClient().getObjectMapper().convertValue(paper, LivePaperConfig.class));
        }
        if (args.containsKey("sandbox")) body.sandbox(optionalBoolean(args, "sandbox", false));
        if (args.containsKey("stream")) body.stream(optionalBoolean(args, "stream", false));
        Integer sandboxMinutes = parseOptionalInteger(args.get("sandboxMinutes"), "sandboxMinutes");
        if (sandboxMinutes != null) {
          if (sandboxMinutes < 5 || sandboxMinutes > 1440) {
            throw new IllegalArgumentException("sandboxMinutes must be between 5 and 1440 minutes");
          }
          body.sandboxMinutes(sandboxMinutes);
        }
        Integer warmFrom = parseOptionalInteger(args.get("warmFrom"), "warmFrom");
        if (warmFrom != null) {
          if (warmFrom < 0 || warmFrom > 3600) {
            throw new IllegalArgumentException("warmFrom must be between 0 and 3600 seconds");
          }
          body.warmFrom(warmFrom);
        }
        String visibility = optional(args, "visibility");
        if (visibility != null) body.visibility(StartLiveRequest.VisibilityEnum.fromValue(visibility));
        String name = optional(args, "name");
        if (name != null) body.name(name);
        String description = optional(args, "description");
        if (description != null) body.description(description);
        Map<String, Object> params = objectMap(args.get("params"), "params");
        if (params != null) body.params(params);
        LiveRunWithStream run = service.startLive(required(args, "strategyId"), body);
        return text(formatLiveRun(run));
      } catch (IllegalArgumentException e) {
        return error(e.getMessage());
      } catch (Exception e) {
        return error("Failed to start live strategy: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification attachLiveSource(BacktestingService service) {
    Map<String, Object> sourceSchema = mapOf(
        "type", "object",
        "description", "One CEX instrument selection or one DEX pool source",
        "properties", mapOf(
            "venueType", prop("string", "cex (default) or dex"),
            "exchange", prop("string", "Exchange id; must match the run's market feed"),
            "segment", prop("string", "Market segment or DEX protocol"),
            "type", prop("string", "ticker or kline; defaults to ticker"),
            "instruments", Map.of("type", "array", "items", Map.of("type", "string"),
                "description", "Optional CEX symbols; DEX requires exactly one EVM pool address or Solana mint")),
        "required", List.of("exchange", "segment"));
    Tool tool = Tool.builder().name("attach_live_source")
        .description("Attach one source to an owned live run without stopping it. Sources on one run must use the same CEX exchange or DEX chain. The 202 response is acceptance only: poll get_live_run before using the source. For a second DEX source, omit warmFrom or set it to 0. A ref makes a retry idempotent.")
        .inputSchema(schema(mapOf(
            "runId", prop("string", "Owned live run id"),
            "source", sourceSchema,
            "warmFrom", prop("integer", "Optional replay seconds for this source, 0–3600"),
            "resolveInstrument", prop("boolean", "DEX only; wait for first candle to resolve the pair (default true), or use a stand-in immediately"),
            "ref", prop("string", "Optional idempotency reference, up to 64 characters")),
            List.of("runId", "source"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        Map<String, Object> args = request.arguments();
        Map<String, Object> sourceArgs = objectMap(args.get("source"), "source");
        LiveSourceRequest source = liveSource(sourceArgs, "source");
        Integer warmFrom = parseOptionalInteger(args.get("warmFrom"), "warmFrom");
        if (warmFrom != null && (warmFrom < 0 || warmFrom > 3600)) {
          throw new IllegalArgumentException("warmFrom must be between 0 and 3600 seconds");
        }
        String ref = optional(args, "ref");
        if (ref != null && ref.length() > 64) {
          throw new IllegalArgumentException("ref must be at most 64 characters");
        }
        LiveAttachmentAccepted accepted = service.attachLiveSource(required(args, "runId"),
            new AttachLiveSourceRequest().source(source).warmFrom(warmFrom).ref(ref)
                .resolveInstrument(optionalBoolean(args, "resolveInstrument", true)));
        return text(formatAttachmentAcceptance(accepted, "Attachment"));
      } catch (IllegalArgumentException e) {
        return error(e.getMessage());
      } catch (Exception e) {
        return error("Failed to attach live source: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification detachLiveSource(BacktestingService service) {
    Tool tool = Tool.builder().name("detach_live_source")
        .description("Detach one source from an owned live run without stopping it. The 202 response is acceptance only: poll get_live_run until it is DETACHED. Detaching the last source returns the run to WAITING; open paper positions from that source are reported as gaps.")
        .inputSchema(schema(mapOf(
            "runId", prop("string", "Owned live run id"),
            "attachmentId", prop("string", "Attachment id from attach_live_source or get_live_run")),
            List.of("runId", "attachmentId"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        Map<String, Object> args = request.arguments();
        LiveAttachmentAccepted accepted = service.detachLiveSource(required(args, "runId"),
            required(args, "attachmentId"));
        return text(formatAttachmentAcceptance(accepted, "Detach"));
      } catch (IllegalArgumentException e) {
        return error(e.getMessage());
      } catch (Exception e) {
        return error("Failed to detach live source: " + e.getMessage());
      }
    });
  }

  private static LiveSourceRequest liveSource(Map<String, Object> args, String context) {
    String venueType = optional(args, "venueType") == null ? "cex"
        : required(args, "venueType").trim().toLowerCase(Locale.ROOT);
    LiveSourceRequest source = new LiveSourceRequest()
        .venueType(LiveSourceRequest.VenueTypeEnum.fromValue(venueType))
        .exchange(required(args, "exchange")).segment(required(args, "segment"))
        .type(LiveSourceRequest.TypeEnum.fromValue(optional(args, "type") == null
            ? "ticker" : required(args, "type")))
        // The generated model defaults optional arrays to []; null is required for omission.
        .instruments(null);
    if (args.containsKey("instruments")) {
      Object rawInstruments = args.get("instruments");
      if (!(rawInstruments instanceof List<?> values) || values.isEmpty()
          || values.stream().anyMatch(value -> !(value instanceof String))) {
        throw new IllegalArgumentException(context + ".instruments must be a non-empty array of strings when provided");
      }
      source.instruments(values.stream().map(String.class::cast).toList());
    }
    if ("dex".equals(venueType)) {
      boolean solana = "solana".equalsIgnoreCase(source.getExchange());
      String pattern = solana ? "[1-9A-HJ-NP-Za-km-z]{32,44}" : "(?i)0x[0-9a-f]{40}";
      if (source.getType() != LiveSourceRequest.TypeEnum.KLINE
          || source.getInstruments() == null || source.getInstruments().size() != 1
          || !source.getInstruments().get(0).matches(pattern)) {
        throw new IllegalArgumentException("DEX sources require type=kline and exactly one "
            + (solana ? "case-sensitive Solana base58 mint" : "0x pool address (40 hexadecimal digits)"));
      }
    }
    return source;
  }

  private static String formatAttachmentAcceptance(LiveAttachmentAccepted accepted, String action) {
    return action + " " + accepted.getAttachmentId() + " is " + accepted.getState()
        + (accepted.getEffectiveAtMs() == null ? "" : " effective at " + accepted.getEffectiveAtMs())
        + ". Poll get_live_run before assuming the source change has taken effect.";
  }

  private static SyncToolSpecification getLive(BacktestingService service) {
    Tool tool = Tool.builder().name("get_live")
        .description("Read a strategy's current or most recent live run by strategyId. Poll this "
            + "tool to observe sandbox/live/stopping state transitions.")
        .inputSchema(schema(Map.of("strategyId", prop("string", "Registered strategy id")),
            List.of("strategyId"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        return text(formatLiveRun(service.getLive(required(request.arguments(), "strategyId"))));
      } catch (Exception e) {
        return error("Failed to read live run: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification stopLive(BacktestingService service) {
    Tool tool = Tool.builder().name("stop_live")
        .description("Request that a strategy's live run stop. The returned desired state may "
            + "be STOPPED while actual state is still transitioning; poll get_live to confirm.")
        .inputSchema(schema(Map.of("strategyId", prop("string", "Registered strategy id")),
            List.of("strategyId"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        return text(formatLiveRun(service.stopLive(required(request.arguments(), "strategyId"))));
      } catch (Exception e) {
        return error("Failed to stop live run: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification getLiveRun(BacktestingService service) {
    Tool tool = Tool.builder().name("get_live_run")
        .description("Read one owned live run, including attachment transitions. Reuse its etag as "
            + "ifNoneMatch when checking for changes; an unchanged run returns no body.")
        .inputSchema(schema(Map.of("runId", prop("string", "Owned live run id"),
            "ifNoneMatch", prop("string", "ETag from an earlier read of this run")), List.of("runId"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        Map<String, Object> args = request.arguments();
        LiveRunSnapshot snapshot = service.getLiveRun(required(args, "runId"), optional(args, "ifNoneMatch"));
        String etag = snapshot.etag() == null ? "" : "\netag=" + snapshot.etag();
        return snapshot.notModified() ? text("Live run unchanged." + etag)
            : text(formatLiveRun(snapshot.run()) + etag);
      } catch (Exception e) {
        return error("Failed to read live run: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification getLiveRunDeliveries(BacktestingService service) {
    Tool tool = Tool.builder().name("get_live_run_deliveries")
        .description("List subscription deliveries for an owned run. Filter by comma-separated status values. "
            + "For another page, reuse the previous filters and pass nextCursor as cursor.")
        .inputSchema(schema(mapOf("runId", prop("string", "Live run id"),
            "status", prop("string", "Comma-separated PENDING, ATTACHED, REFUSED, EXPIRED or SKIPPED"),
            "cursor", prop("string", "Opaque cursor from nextCursor"),
            "limit", prop("integer", "Page size; maximum 100")), List.of("runId"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        Map<String, Object> args = request.arguments();
        SignalDeliveryPage page = service.getLiveRunDeliveries(required(args, "runId"),
            optional(args, "status"), optional(args, "cursor"), parseOptionalInteger(args.get("limit"), "limit"));
        StringBuilder result = new StringBuilder("Subscription deliveries:\n");
        if (page.getDeliveries().isEmpty()) result.append("None.\n");
        for (var item : page.getDeliveries()) {
          result.append("- noticeId=").append(item.getNoticeId()).append(" status=").append(item.getStatus())
              .append(" subscriptionId=").append(item.getSubscriptionId()).append(" channelId=")
              .append(item.getChannelId()).append(" channelName=").append(item.getChannelName())
              .append(" source=").append(item.getSource()).append(" attachmentId=").append(item.getAttachmentId())
              .append(" dueAtMs=").append(item.getDueAtMs()).append(" deliveredAtMs=").append(item.getDeliveredAtMs())
              .append(" data=").append(item.getData()).append('\n');
        }
        appendNextCursor(result, page.getLinks() == null || page.getLinks().getNext() == null
            ? null : page.getLinks().getNext().getHref());
        return text(result.toString().stripTrailing());
      } catch (Exception e) {
        return error("Failed to read subscription deliveries: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification getLiveRunInstruments(BacktestingService service) {
    Tool tool = Tool.builder().name("get_live_run_instruments")
        .description("List instruments an owned run is or has been reading, active instruments first. "
            + "For another page, reuse the previous filters and pass nextCursor as cursor.")
        .inputSchema(schema(mapOf("runId", prop("string", "Live run id"),
            "cursor", prop("string", "Opaque cursor from nextCursor"),
            "limit", prop("integer", "Page size; maximum 200")), List.of("runId"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        Map<String, Object> args = request.arguments();
        LiveInstrumentPage page = service.getLiveRunInstruments(required(args, "runId"),
            optional(args, "cursor"), parseOptionalInteger(args.get("limit"), "limit"));
        StringBuilder result = new StringBuilder("Live instruments:\n");
        if (page.getInstruments().isEmpty()) result.append("None.\n");
        for (var item : page.getInstruments()) {
          result.append("- id=").append(item.getId()).append(" symbol=").append(item.getSymbol())
              .append(" name=").append(item.getName()).append(" source=").append(item.getSource())
              .append(" attachment=").append(item.getAttachment())
              .append(" firstSignalAtMs=").append(item.getFirstSignalAtMs())
              .append(" lastSignalAtMs=").append(item.getLastSignalAtMs()).append(" paper=").append(item.getPaper())
              .append('\n');
        }
        appendNextCursor(result, page.getLinks() == null || page.getLinks().getNext() == null
            ? null : page.getLinks().getNext().getHref());
        return text(result.toString().stripTrailing());
      } catch (Exception e) {
        return error("Failed to read live instruments: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification getLiveRunTrades(BacktestingService service) {
    Tool tool = Tool.builder().name("get_live_run_trades")
        .description("List closed paper trades, newest first. Optionally filter by symbols or instrument IDs. "
            + "For another page, reuse the previous filters and pass nextCursor as cursor.")
        .inputSchema(schema(mapOf("runId", prop("string", "Live run id"),
            "instrument", prop("string", "Comma-separated symbols, excluding instrumentId"),
            "instrumentId", prop("string", "Comma-separated IDs, excluding instrument"),
            "cursor", prop("string", "Opaque cursor from nextCursor"),
            "limit", prop("integer", "Page size; maximum 500")), List.of("runId"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        Map<String, Object> args = request.arguments();
        LiveTradePage page = service.getLiveRunTrades(required(args, "runId"),
            optional(args, "instrument"), optional(args, "instrumentId"), optional(args, "cursor"), parseOptionalInteger(args.get("limit"), "limit"));
        StringBuilder result = new StringBuilder("Closed paper trades:\n");
        if (page.getTrades().isEmpty()) result.append("None.\n");
        for (var item : page.getTrades()) {
          result.append("- tradeId=").append(item.getTradeId()).append(" account=").append(item.getAccount())
              .append(" instrument=").append(item.getInstrument()).append(" side=").append(item.getSide())
              .append(" openedAtMs=").append(item.getOpenedAtMs()).append(" closedAtMs=").append(item.getClosedAtMs())
              .append(" heldMs=").append(item.getHeldMs()).append(" enterAmount=").append(item.getEnterAmount())
              .append(" exitAmount=").append(item.getExitAmount()).append(" pnl=").append(item.getPnl())
              .append(" gainPct=").append(item.getGainPct()).append('\n');
        }
        appendNextCursor(result, page.getLinks() == null || page.getLinks().getNext() == null
            ? null : page.getLinks().getNext().getHref());
        return text(result.toString().stripTrailing());
      } catch (Exception e) {
        return error("Failed to read closed paper trades: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification rotateLiveStream(BacktestingService service) {
    Tool tool = Tool.builder().name("rotate_live_stream")
        .description("Replace a live run's secret plain-WebSocket URL. Treat the returned URL as a credential.")
        .inputSchema(schema(Map.of("runId", prop("string", "Owned live run id")), List.of("runId"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        LiveStreamUrl result = service.rotateLiveStream(required(request.arguments(), "runId"));
        return text("streamUrl=" + result.getStreamUrl());
      } catch (Exception e) {
        return error("Failed to rotate live stream: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification revokeLiveStream(BacktestingService service) {
    Tool tool = Tool.builder().name("revoke_live_stream")
        .description("Permanently revoke a live run's plain-WebSocket URL.")
        .inputSchema(schema(Map.of("runId", prop("string", "Owned live run id")), List.of("runId"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        LiveStreamRevoked result = service.revokeLiveStream(required(request.arguments(), "runId"));
        return text("Live stream revoked for run " + result.getRunId());
      } catch (Exception e) {
        return error("Failed to revoke live stream: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification listLive(BacktestingService service) {
    Tool tool = Tool.builder().name("list_live")
        .description("List all live runs owned by your account, including sandbox and stopped runs. "
            + "cursor is an opaque continuation value from the previous result; limit defaults to "
            + "20 and the API caps it at 100. This is distinct from list_public_live.")
        .inputSchema(schema(mapOf("cursor", prop("string", "Opaque cursor from nextCursor"),
            "limit", prop("integer", "Page size; default 20, maximum 100")), List.of())).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        Map<String, Object> args = request.arguments();
        int limit = Math.min(100, Math.max(1, asInt(args.get("limit"), 20)));
        LiveListResponse page = service.listLive(optional(args, "cursor"), limit);
        StringBuilder result = new StringBuilder("Owned live runs:\n");
        if (page.getRuns().isEmpty()) result.append("None.\n");
        for (LiveRunSummary run : page.getRuns()) {
          result.append("- runId=").append(run.getRunId()).append(" strategyId=")
              .append(run.getStrategyId()).append(" stage=").append(run.getStage())
              .append(" state=").append(run.getState()).append(" desired=")
              .append(run.getDesired());
          if (run.getNames() != null && !run.getNames().isEmpty()) result.append(" names=").append(run.getNames());
          result.append('\n');
        }
        appendNextCursor(result, page.getLinks() == null || page.getLinks().getNext() == null
            ? null : page.getLinks().getNext().getHref());
        return text(result.toString().stripTrailing());
      } catch (Exception e) {
        return error("Failed to list owned live runs: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification listPublicLive(BacktestingService service) {
    Tool tool = Tool.builder().name("list_public_live")
        .description("Browse public runs that are currently live and running. Public results omit "
            + "owner and strategy identity. cursor is opaque; limit defaults to 20 and is capped at "
            + "100. This is distinct from list_live, which lists every run you own.")
        .inputSchema(schema(mapOf("cursor", prop("string", "Opaque cursor from nextCursor"),
            "limit", prop("integer", "Page size; default 20, maximum 100")), List.of())).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        Map<String, Object> args = request.arguments();
        int limit = Math.min(100, Math.max(1, asInt(args.get("limit"), 20)));
        PublicLiveListResponse page = service.listPublicLive(optional(args, "cursor"), limit);
        StringBuilder result = new StringBuilder("Public live runs:\n");
        if (page.getRuns().isEmpty()) result.append("None.\n");
        for (PublicLiveRun run : page.getRuns()) {
          result.append("- runId=").append(run.getRunId()).append(" name=")
              .append(run.getName()).append(" state=").append(run.getState()).append('\n');
        }
        appendNextCursor(result, page.getLinks() == null || page.getLinks().getNext() == null
            ? null : page.getLinks().getNext().getHref());
        return text(result.toString().stripTrailing());
      } catch (Exception e) {
        return error("Failed to list public live runs: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification updateLive(BacktestingService service) {
    Tool tool = Tool.builder().name("update_live")
        .description("Update a live run's public/private visibility, display name, or description. "
            + "Supply at least one field. Making a run public allows others to see it in "
            + "list_public_live and subscribe to its signal channel.")
        .inputSchema(schema(mapOf("runId", prop("string", "Live run id"),
            "visibility", prop("string", "private or public"), "name", prop("string", "New display name"),
            "description", prop("string", "New description")), List.of("runId"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        Map<String, Object> args = request.arguments();
        UpdateLiveRequest body = new UpdateLiveRequest();
        boolean changed = false;
        String visibility = optional(args, "visibility");
        if (visibility != null) { body.visibility(UpdateLiveRequest.VisibilityEnum.fromValue(visibility)); changed = true; }
        String name = optional(args, "name");
        if (name != null) { body.name(name); changed = true; }
        String description = optional(args, "description");
        if (description != null) { body.description(description); changed = true; }
        if (!changed) throw new IllegalArgumentException("supply visibility, name, or description");
        LiveRunCompact run = service.updateLive(required(args, "runId"), body);
        return text("Updated live run " + run.getRunId() + " visibility=" + run.getVisibility()
            + " name=" + run.getName());
      } catch (Exception e) {
        return error("Failed to update live run: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification updateLiveParams(BacktestingService service) {
    Tool tool = Tool.builder().name("update_live_params")
        .description("Update active strategy parameters for a live run. params must be a non-empty "
            + "object containing only properties declared by the strategy; the update takes effect "
            + "at the next event boundary or is stored until the first source is attached to a WAITING run.")
        .inputSchema(schema(Map.of("runId", prop("string", "Live run id"),
            "params", prop("object", "Non-empty map of declared strategy property names to values")),
            List.of("runId", "params"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        Map<String, Object> params = objectMap(request.arguments().get("params"), "params");
        if (params == null || params.isEmpty()) throw new IllegalArgumentException("params must not be empty");
        LiveParamsUpdateResult update = service.updateLiveParams(
            required(request.arguments(), "runId"), params);
        return text("Parameters updated for run " + update.getRunId() + "; paramsVersion="
            + update.getParamsVersion() + (update.getEffectiveAtMs() == null
                ? " (stored until the first source is attached)"
                : ", effectiveAtMs=" + update.getEffectiveAtMs()));
      } catch (Exception e) {
        return error("Failed to update live parameters: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification sendLiveCommand(BacktestingService service) {
    Tool tool = Tool.builder().name("send_live_command")
        .description("Send a transient command to a running strategy without restarting it. The caller "
            + "must own the run and the compiled strategy must implement CommandRequestHandler. "
            + "Commands are not persisted or replayed to later replicas; use update_live_params for "
            + "state that must survive restarts. A 503 means the command was not sent and may be retried. "
            + "There is no idempotency key, so do not blindly retry an ambiguous network failure. "
            + "The accepted response is not confirmation that the strategy finished handling it.")
        .inputSchema(schema(Map.of(
            "runId", prop("string", "Owned live run id"),
            "command", prop("string", "Non-blank command text handled by the strategy"),
            "properties", prop("object", "Optional arbitrary JSON object delivered alongside the command")),
            List.of("runId", "command"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        Map<String, Object> args = request.arguments();
        Map<String, Object> properties = objectMap(args.get("properties"), "properties");
        LiveCommandRequestBuilder builder = LiveCommandRequestBuilder.builder()
            .command(required(args, "command"));
        if (properties != null) builder.properties(properties);
        LiveCommandResult accepted = service.sendLiveCommand(required(args, "runId"), builder.build());
        return text("Command accepted for run " + accepted.getRunId() + "; commandId="
            + accepted.getCommandId() + ", effectiveAtMs=" + accepted.getEffectiveAtMs());
      } catch (Exception e) {
        return error("Failed to send live command: " + e.getMessage());
      }
    });
  }

  private static SyncToolSpecification getLiveSignals(BacktestingService service) {
    Tool tool = Tool.builder().name("get_live_signals")
        .description("Read retained signals oldest first, or set order=desc for newest first without waiting. "
            + "Use either instrument or instrumentId, and optionally filter by type and kind. "
            + "Reuse your filters and order with nextCursor, even when a filtered page is empty. "
            + "A cursor takes precedence over sinceMs. On 410 restart from availableSinceMs when supplied. "
            + "Pause between empty polling reads. Signal relay is optional.")
        .inputSchema(schema(mapOf("runId", prop("string", "Live run id"),
            "sinceMs", prop("integer", "Initial inclusive event timestamp in epoch milliseconds"),
            "instrument", prop("string", "Symbol filter, exclusive with instrumentId"),
            "instrumentId", prop("string", "Comma-separated case-sensitive instrument IDs"),
            "type", prop("string", "Comma-separated signal types, including system for strategy detach"),
            "kind", prop("string", "Comma-separated exact kinds, such as BUY or SELL"),
            "order", prop("string", "asc (default) or desc"),
            "cursor", prop("string", "Opaque nextCursor; takes precedence over sinceMs"),
            "limit", prop("integer", "Page size, up to 500; default 20")), List.of("runId"))).build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        Map<String, Object> args = request.arguments();
        Integer limit = parseOptionalInteger(args.get("limit"), "limit");
        LiveSignalsQuery query = LiveSignalsQuery.builder().sinceMs(asLong(args.get("sinceMs")))
            .instrument(optional(args, "instrument")).instrumentId(optional(args, "instrumentId"))
            .type(optional(args, "type")).kind(optional(args, "kind")).order(optional(args, "order"))
            .cursor(optional(args, "cursor")).limit(limit).build();
        LiveSignalPage page = service.getLiveSignals(required(args, "runId"), query);
        StringBuilder result = new StringBuilder("Retained signals (")
            .append("desc".equals(query.order()) ? "newest first" : "oldest first").append("):\n");
        if (page.getSignals().isEmpty()) result.append("None.\n");
        for (LiveSignal signal : page.getSignals()) {
          result.append("- signalId=").append(signal.getSignalId()).append(" eventTsMs=")
              .append(signal.getEventTsMs()).append(" type=").append(signal.getType())
              .append(" kind=").append(signal.getKind()).append(" instrument=")
              .append(signal.getInstrument() == null ? "unknown" : signal.getInstrument().getSymbol());
          if (signal.getInstrument() != null && signal.getInstrument().getId() != null) {
            result.append(" instrumentId=").append(signal.getInstrument().getId());
          }
          result.append(" data=").append(signal.getData()).append('\n');
        }
        if (page.getAvailableSinceMs() != null) {
          result.append("availableSinceMs=").append(page.getAvailableSinceMs()).append('\n');
        }
        appendNextCursor(result, page.getLinks() == null || page.getLinks().getNext() == null
            ? null : page.getLinks().getNext().getHref());
        return text(result.toString().stripTrailing());
      } catch (QTSLiveSignalCursorExpiredError expired) {
        String restart = expired.getAvailableSinceMs().isPresent()
            ? " Use sinceMs=" + expired.getAvailableSinceMs().getAsLong() + " to restart."
            : " Restart without cursor to read the available window.";
        return error("Retained-signal cursor expired." + restart);
      } catch (Exception e) {
        return error("Failed to read retained signals: " + e.getMessage());
      }
    });
  }

  private static String formatLiveRun(LiveRun run) {
    String result = "Live run " + run.getRunId() + "\nStrategy: " + run.getStrategyId()
        + "\nStage: " + run.getStage() + "\nState: " + run.getState()
        + "\nDesired: " + run.getDesired() + "\nVisibility: " + run.getVisibility()
        + "\nRelay: " + run.getRelay() + "\nParams version: " + run.getParamsVersion();
    return result + (run.getReason() == null ? "" : "\nReason: " + run.getReason());
  }

  private static String formatLiveRun(LiveRunWithStream run) {
    String result = "Live run " + run.getRunId() + "\nStrategy: " + run.getStrategyId()
        + "\nStage: " + run.getStage() + "\nState: " + run.getState()
        + "\nDesired: " + run.getDesired() + "\nVisibility: " + run.getVisibility()
        + "\nRelay: " + run.getRelay() + "\nParams version: " + run.getParamsVersion();
    if (run.getWarmFrom() != null) result += "\nWarm from: " + run.getWarmFrom() + " seconds";
    if (run.getSandboxMinutes() != null) result += "\nSandbox minutes: " + run.getSandboxMinutes();
    if (run.getFeed() != null) result += "\nFeed: " + run.getFeed();
    if (run.getStreamUrl() != null) result += "\nstreamUrl=" + run.getStreamUrl();
    return result + (run.getReason() == null ? "" : "\nReason: " + run.getReason());
  }

  private static SyncToolSpecification getLiveRunPaper(BacktestingService service) {
    Tool tool = Tool.builder().name("get_live_run_paper")
        .description("Read a live run's paper accounts, including open positions, lost positions "
            + "and instruments without quote funding.")
        .inputSchema(schema(Map.of("runId", prop("string", "The owned live run's ID")), List.of("runId")))
        .build();
    return new SyncToolSpecification(tool, (exchange, request) -> {
      try {
        String runId = required(request.arguments(), "runId");
        return text(new ApiClient().getObjectMapper().writeValueAsString(service.getLiveRunPaper(runId)));
      } catch (Exception e) {
        return error("Failed to read paper snapshot: " + e.getMessage());
      }
    });
  }

  private static String formatLiveRun(LiveRunDetail run) {
    String result = "Live run " + run.getRunId() + "\nStrategy: " + run.getStrategyId()
        + "\nStage: " + run.getStage() + "\nState: " + run.getState()
        + "\nDesired: " + run.getDesired() + "\nVisibility: " + run.getVisibility()
        + "\nRelay: " + run.getRelay() + "\nParams version: " + run.getParamsVersion()
        + "\nupdatedAtMs=" + run.getUpdatedAtMs();
    if (run.getWarmFrom() != null) result += "\nWarm from: " + run.getWarmFrom() + " seconds";
    if (run.getSandboxMinutes() != null) result += "\nSandbox minutes: " + run.getSandboxMinutes();
    if (run.getFeed() != null) result += "\nFeed: " + run.getFeed();
    if (run.getAttachments() != null && !run.getAttachments().isEmpty()) {
      result += "\nAttachments:";
      for (LiveAttachment attachment : run.getAttachments()) {
        result += "\n- " + attachment.getAttachmentId() + " " + attachment.getState();
        if (attachment.getReason() != null) result += " reason=" + attachment.getReason();
        if (attachment.getMessage() != null) result += " — " + attachment.getMessage();
        if (attachment.getData() != null && !attachment.getData().isEmpty()) result += " data=" + attachment.getData();
        if (attachment.getTransitions() != null) {
          for (var transition : attachment.getTransitions()) {
            result += "\n  " + transition.getState() + " atMs=" + transition.getAtMs();
            if (transition.getReason() != null) result += " reason=" + transition.getReason();
            if (transition.getMessage() != null) result += " — " + transition.getMessage();
          }
        }
      }
    }
    if (run.getStats() != null) result += "\nStats: " + run.getStats();
    return result + (run.getReason() == null ? "" : "\nReason: " + run.getReason());
  }

  private static void appendNextCursor(StringBuilder result, String href) {
    if (href != null) {
      String cursor = Arrays.stream(href.split("[?&]"))
          .filter(part -> part.startsWith("cursor="))
          .map(part -> URLDecoder.decode(part.substring("cursor=".length()), StandardCharsets.UTF_8))
          .findFirst().orElse(null);
      if (cursor != null) result.append("nextCursor=").append(cursor).append('\n');
    }
  }

  // ---- sweep argument parsing ---------------------------------------------

  private static Map<String, ParamAxis> parseParams(Object raw) {
    if (!(raw instanceof Map<?, ?> grid) || grid.isEmpty()) {
      throw new IllegalArgumentException(
          "Argument 'params' must be a non-empty object mapping each swept property to an axis, "
              + "e.g. {\"rsiPeriod\":{\"from\":7,\"to\":28,\"step\":1}}");
    }
    Map<String, ParamAxis> axes = new LinkedHashMap<>();
    grid.forEach((name, axis) -> axes.put(String.valueOf(name), parseAxis(String.valueOf(name), axis)));
    return axes;
  }

  private static ParamAxis parseAxis(String name, Object raw) {
    if (raw instanceof List<?> list) return axisValues(name, list);
    if (raw instanceof Map<?, ?> axis) {
      if (axis.get("values") instanceof List<?> list) return axisValues(name, list);
      if (axis.containsKey("from") && axis.containsKey("to") && axis.containsKey("step")) {
        return ParamAxis.range(
            axisNumber(name, "from", axis.get("from")),
            axisNumber(name, "to", axis.get("to")),
            axisNumber(name, "step", axis.get("step")));
      }
    }
    throw new IllegalArgumentException("Axis '" + name + "' must be either a range "
        + "{\"from\":…,\"to\":…,\"step\":…} or an explicit list {\"values\":[…]}");
  }

  private static ParamAxis axisValues(String name, List<?> raw) {
    List<Object> values = new ArrayList<>(raw.size());
    for (Object value : raw) {
      if (value instanceof Boolean || value instanceof Number) {
        values.add(value);
      } else if (value instanceof String s && "true".equalsIgnoreCase(s.trim())) {
        values.add(Boolean.TRUE);
      } else if (value instanceof String s && "false".equalsIgnoreCase(s.trim())) {
        values.add(Boolean.FALSE);
      } else {
        values.add(axisNumber(name, "values", value));
      }
    }
    return new ParamAxis.Values(values);
  }

  private static double axisNumber(String name, String field, Object value) {
    if (value instanceof Number n) return n.doubleValue();
    try {
      return Double.parseDouble(String.valueOf(value).trim());
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException("Axis '" + name + "': '" + field
          + "' must be a number (or a boolean, for a flag), got " + value);
    }
  }

  private static SweepObjective parseObjective(String raw) {
    try {
      return SweepObjective.valueOf(raw.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException e) {
      throw new IllegalArgumentException(
          "Unknown objective '" + raw + "'. Valid: sharpe, sortino, pnl, maxdd");
    }
  }

  private static SweepSampler parseSampler(String raw) {
    try {
      return SweepSampler.valueOf(raw.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException e) {
      throw new IllegalArgumentException(
          "Unknown sampler '" + raw + "'. Valid: grid, random, lhs");
    }
  }

  /** The schema entry for a sweep grid, shared by the tools that take one. */
  private static Map<String, Object> gridProp() {
    return Map.of(
        "type", "object",
        "description", "The grid: one axis per strategy property to vary, at least one. "
            + "An axis is either a numeric range {\"from\":7,\"to\":28,\"step\":1} or an "
            + "explicit list {\"values\":[10,20,50]}; values may be numbers or booleans, "
            + "and the axis of a flag is [true,false] rather than a range. Example: "
            + "{\"rsiPeriod\":{\"from\":7,\"to\":28,\"step\":1},"
            + "\"useTrendFilter\":{\"values\":[true,false]}}. "
            + "A full grid is the cross product of every axis, so adding an axis "
            + "multiplies the cost — use sampler to draw a subset instead.");
  }

  /**
   * The schema entry for the notice data a run gives its strategy.
   *
   * @param scope what the one map belongs to, worded for the description: the run, or the sweep
   */
  private static Map<String, Object> attachContextProp(String scope) {
    return Map.of("type", "object", "maxProperties", 32,
        "additionalProperties", Map.of("type", List.of("string", "number", "boolean")),
        "description", "Optional flat notice data. Keys retain their case (risk.score, delaySec). "
            + "The strategy reads the values as text through onAttach. These values are part of "
            + scope + "'s identity. Unavailable for sweep groups.");
  }

  /**
   * The schema entry for the bar width a run reads.
   *
   * @param scope what the cadence belongs to, worded for the description: the run, or the sweep
   */
  private static Map<String, Object> cadenceProp(String scope) {
    return prop("string",
        "Optional bar width " + scope + " reads, such as 1m, 15m or 1h. Omit it for the default: the "
            + "plan's default for an exchange instrument, or the dataset's own cadence for a "
            + "datasetId. A cadence outside your plan is refused (402), not replaced by another "
            + "one. A dataset takes its own cadence or any coarser one that is an exact multiple of "
            + "it, whatever the plan. Not valid on a sweep group.");
  }

  /** The cadence a tool call names, or {@code null} when it names none. The platform judges the label. */
  private static String optionalCadence(Map<String, Object> args) {
    String cadence = optional(args, "cadence");
    return cadence == null ? null : cadence.trim();
  }

  /** An optional array of non-blank strings; {@code null} when the argument is absent. */
  private static List<String> stringList(Object raw, String argument) {
    if (raw == null) return null;
    if (!(raw instanceof List<?> values)) {
      throw new IllegalArgumentException(argument + " must be an array of strings");
    }
    List<String> items = new ArrayList<>(values.size());
    for (Object value : values) {
      if (!(value instanceof String text) || text.isBlank()) {
        throw new IllegalArgumentException(argument + " must contain only non-blank strings");
      }
      items.add(text);
    }
    return items;
  }

  private static WalkForwardSpec parseWalkForward(Object raw) {
    if (raw == null) return null;
    if (!(raw instanceof Map<?, ?> spec)) {
      throw new IllegalArgumentException(
          "Argument 'walkForward' must be an object, e.g. {\"folds\":5,\"inSamplePct\":70}");
    }
    Integer folds = asInteger(spec.get("folds"));
    if (folds == null) {
      throw new IllegalArgumentException("'walkForward' needs a 'folds' count of at least 2");
    }
    Integer inSamplePct = asInteger(spec.get("inSamplePct"));
    return inSamplePct == null
        ? WalkForwardSpec.of(folds)
        : WalkForwardSpec.of(folds, inSamplePct);
  }

  // ---- formatting ---------------------------------------------------------

  private static String formatJobStatus(String jobId, String instrument, String exchangeId,
                                        JobStatus status, String submittedAt, JobResult result,
                                        Boolean retryable, String statusDetail) {
    StringBuilder sb = new StringBuilder();
    sb.append("Job ").append(jobId).append(": ").append(status).append('\n');
    sb.append("Exchange: ").append(exchangeId).append(" | Instrument: ").append(instrument).append('\n');
    sb.append("Submitted: ").append(submittedAt);
    if (retryable != null) sb.append("\nRetryable: ").append(retryable);
    if (statusDetail != null && !statusDetail.isBlank()) sb.append("\nDetail: ").append(statusDetail);

    if (result != null) {
      sb.append("\n\n=== Results ===\n");
      if (result.pnlTotal() != null) {
        sb.append(String.format(Locale.ROOT, "P&L:          %+.4f\n", result.pnlTotal()));
      }
      if (result.totalTrades() != null) {
        sb.append("Trades:       ").append(result.totalTrades());
        if (result.winRate() != null) {
          sb.append(String.format(Locale.ROOT, " (win rate: %.1f%%)", result.winRate() * 100));
        }
        sb.append('\n');
      }
      if (result.sharpeRatio() != null) {
        sb.append(String.format(Locale.ROOT, "Sharpe:       %.3f", result.sharpeRatio()));
        if (result.sortinoRatio() != null) {
          sb.append(String.format(Locale.ROOT, " | Sortino: %.3f", result.sortinoRatio()));
        }
        sb.append('\n');
      }
      if (result.cagr() != null) {
        sb.append(String.format(Locale.ROOT, "CAGR:         %.2f%%\n", result.cagr() * 100));
      }
      if (result.maxDrawdownPercent() != null) {
        sb.append(String.format(Locale.ROOT, "Max Drawdown: %.2f%%\n", result.maxDrawdownPercent()));
      }
      if (result.signalCount() != null) {
        sb.append("Signals:      ").append(result.signalCount()).append('\n');
      }
      if (result.iops() != null) {
        sb.append(String.format(Locale.ROOT, "Throughput:   %.0f iops", result.iops()));
        if (result.hostName() != null) {
          sb.append(" (").append(result.hostName()).append(')');
        }
        sb.append('\n');
      }
      if (result.params() != null && !result.params().isEmpty()) {
        sb.append("Parameters: ").append(result.params()).append('\n');
      }
    }
    return sb.toString().stripTrailing();
  }

  // ---- equity curve -------------------------------------------------------

  /**
   * Render an equity curve as compact JSON with parallel arrays (smaller than an array of
   * objects). Curves longer than {@code maxPoints} are downsampled.
   */
  private static String equityCurveJson(String jobId, List<EquityPoint> curve, int maxPoints) {
    List<EquityPoint> sampled = downsample(curve, maxPoints);
    StringBuilder t = new StringBuilder();
    StringBuilder eq = new StringBuilder();
    for (int i = 0; i < sampled.size(); i++) {
      if (i > 0) {
        t.append(',');
        eq.append(',');
      }
      t.append(sampled.get(i).timestamp());
      eq.append(sampled.get(i).equity());
    }
    return "{\"jobId\":\"" + jobId + "\",\"unit\":\"epoch_ms\""
        + ",\"points\":" + sampled.size()
        + ",\"totalPoints\":" + curve.size()
        + ",\"downsampled\":" + (sampled.size() < curve.size())
        + ",\"t\":[" + t + "]"
        + ",\"equity\":[" + eq + "]}";
  }

  /** Render an SDK-bounded sweep curve without applying a second transform in MCP. */
  private static String sweepEquityCurveJson(String sweepId, int runIx, BoundedEquityCurve curve) {
    StringBuilder timestamps = new StringBuilder();
    StringBuilder equities = new StringBuilder();
    for (int index = 0; index < curve.points().size(); index++) {
      if (index > 0) {
        timestamps.append(',');
        equities.append(',');
      }
      EquityCurvePoint point = curve.points().get(index);
      timestamps.append(point.timestamp());
      equities.append(point.equity());
    }
    return "{\"sweepId\":\"" + sweepId + "\",\"runIx\":" + runIx
        + ",\"unit\":\"epoch_ms\",\"points\":" + curve.points().size()
        + ",\"inputPointCount\":" + curve.inputPointCount()
        + ",\"resampled\":" + curve.resampled()
        + ",\"t\":[" + timestamps + "]"
        + ",\"equity\":[" + equities + "]}";
  }

  /**
   * Downsample to ~{@code maxPoints} via uniform striding, always keeping the first and last
   * points and the global min/max so the worst drawdown and the peak survive the reduction.
   */
  private static List<EquityPoint> downsample(List<EquityPoint> curve, int maxPoints) {
    int n = curve.size();
    if (maxPoints <= 0 || n <= maxPoints) return curve;
    int minI = 0, maxI = 0;
    for (int i = 1; i < n; i++) {
      double e = curve.get(i).equity();
      if (e < curve.get(minI).equity()) minI = i;
      if (e > curve.get(maxI).equity()) maxI = i;
    }
    TreeSet<Integer> idx = new TreeSet<>();
    idx.add(0);
    idx.add(n - 1);
    idx.add(minI);
    idx.add(maxI);
    double stride = (double) (n - 1) / (maxPoints - 1);
    for (int k = 0; k < maxPoints; k++) {
      idx.add((int) Math.round(k * stride));
    }
    List<EquityPoint> out = new ArrayList<>(idx.size());
    for (int i : idx) {
      out.add(curve.get(i));
    }
    return out;
  }

  // ---- helpers ------------------------------------------------------------

  private static void configureBacktestSource(BacktestRequest.Builder builder, Map<String, Object> args) {
    String datasetId = optional(args, "datasetId");
    String instrument = optional(args, "instrument");
    if ((datasetId == null) == (instrument == null)) {
      throw new IllegalArgumentException("Provide exactly one of instrument or datasetId");
    }
    if (datasetId != null) {
      builder.exchangeId("user").datasetId(datasetId);
      String versionId = optional(args, "datasetVersionId");
      if (versionId != null) builder.datasetVersionId(versionId);
    } else {
      builder.exchangeId(required(args, "exchangeId")).instrument(instrument);
    }
  }

  private static Map<String, Object> parseBacktestParams(Object raw) {
    Map<String, Object> values = objectMap(raw, "params");
    if (values == null) return Map.of();
    if (values.size() > 64) {
      throw new IllegalArgumentException("params may hold at most 64 properties");
    }
    for (Map.Entry<String, Object> entry : values.entrySet()) {
      Object value = entry.getValue();
      if (!(value instanceof Number) && !(value instanceof String) && !(value instanceof Boolean)) {
        throw new IllegalArgumentException("params values must be numbers, strings, or booleans");
      }
    }
    return Map.copyOf(values);
  }

  private static void configureSweepSource(SweepRequest.Builder builder, Map<String, Object> args) {
    String datasetId = optional(args, "datasetId");
    String instrument = optional(args, "instrument");
    if ((datasetId == null) == (instrument == null)) {
      throw new IllegalArgumentException("Provide exactly one of instrument or datasetId");
    }
    if (datasetId != null) {
      builder.exchangeId("user").datasetId(datasetId);
      String versionId = optional(args, "datasetVersionId");
      if (versionId != null) builder.datasetVersionId(versionId);
    } else {
      builder.exchangeId(required(args, "exchangeId")).instrument(instrument);
    }
  }

  /** The schema entry for the kind of data a submitted run reads. */
  private static Map<String, Object> dataTypeProp() {
    return prop("string",
        "ticker (the default) for a strategy that reads trades, kline for one that reads candles. "
            + "A kline run over a datasetId needs a ready dataset version of type=klines; a ticker run "
            + "accepts either.");
  }

  /** The data type a tool call names; ticker when it names none. */
  private static DataSourceType parseDataType(Map<String, Object> args) {
    String raw = optional(args, "type");
    if (raw == null) return DataSourceType.TICKER;
    return switch (raw.toLowerCase(Locale.ROOT)) {
      case "ticker" -> DataSourceType.TICKER;
      case "kline" -> DataSourceType.KLINE;
      default -> throw new IllegalArgumentException("type must be ticker or kline, got '" + raw + "'");
    };
  }

  private static EquityCurveOptions parseBacktestCurve(Object raw) {
    Map<String, Object> values = objectMap(raw, "equityCurve");
    if (values == null) return null;
    EquityCurveOptions options = new EquityCurveOptions();
    Integer resample = asInteger(values.get("resample"));
    if (resample != null) options.resample(resample);
    if (values.containsKey("differential")) options.differential(asBool(values.get("differential")));
    String outMode = optional(values, "outMode");
    if (outMode != null) options.outMode(parseOutMode(outMode));
    return options;
  }

  private static EquityCurveRequest parseSweepCurve(Object raw) {
    Map<String, Object> values = objectMap(raw, "equityCurve");
    if (values == null) return null;
    EquityCurveRequest options = new EquityCurveRequest();
    Integer resample = asInteger(values.get("resample"));
    if (resample != null) options.resample(resample);
    if (values.containsKey("differential")) options.differential(asBool(values.get("differential")));
    String outMode = optional(values, "outMode");
    if (outMode != null) options.outMode(parseOutMode(outMode));
    String mode = optional(values, "mode");
    if (mode != null) options.mode(EquityCurveRequest.ModeEnum.fromValue(mode));
    Integer n = asInteger(values.get("n"));
    if (n != null) options.n(n);
    if (values.get("maxPct") instanceof Number pct) options.maxPct(pct.doubleValue());
    return options;
  }

  private static EquityCurveOutMode parseOutMode(String value) {
    try {
      return EquityCurveOutMode.fromValue(value);
    } catch (IllegalArgumentException e) {
      throw new IllegalArgumentException("Unknown equityCurve.outMode '" + value + "': array or short");
    }
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> objectMap(Object raw, String argument) {
    if (raw == null) return null;
    if (!(raw instanceof Map<?, ?> map)) {
      throw new IllegalArgumentException(argument + " must be an object");
    }
    Map<String, Object> typed = new LinkedHashMap<>();
    map.forEach((key, value) -> typed.put(String.valueOf(key), value));
    return typed;
  }

  private static boolean asBool(Object v) {
    if (v instanceof Boolean b) return b;
    return v != null && "true".equalsIgnoreCase(v.toString().trim());
  }

  private static int asInt(Object v, int defaultValue) {
    Integer parsed = asInteger(v);
    return parsed == null ? defaultValue : parsed;
  }

  private static Long asLong(Object v) {
    if (v == null) return null;
    if (v instanceof Number n) return n.longValue();
    try {
      return Long.valueOf(v.toString().trim());
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException("Expected an integer value, got: " + v);
    }
  }

  private static Integer parseOptionalInteger(Object value, String argument) {
    if (value == null) return null;
    if (value instanceof Number number) return number.intValue();
    try {
      return Integer.valueOf(value.toString().trim());
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException("Argument '" + argument + "' must be an integer");
    }
  }

  /** Parse an optional integer argument; {@code null} when absent or unparseable. */
  private static Integer asInteger(Object v) {
    if (v instanceof Number n) return n.intValue();
    if (v != null) {
      try {
        return Integer.valueOf(v.toString().trim());
      } catch (NumberFormatException ignored) {
        return null;
      }
    }
    return null;
  }

  private static int clamp(int v, int lo, int hi) {
    return Math.max(lo, Math.min(hi, v));
  }

  private static CallToolResult text(String content) {
    return CallToolResult.builder().addTextContent(content).build();
  }

  private static CallToolResult error(String message) {
    return CallToolResult.builder().isError(true).addTextContent("Error: " + message).build();
  }

  private static String required(Map<String, Object> args, String key) {
    if (args == null || !args.containsKey(key)) {
      throw new IllegalArgumentException("Missing required argument: " + key);
    }
    Object value = args.get(key);
    if (value == null || value.toString().isBlank()) {
      throw new IllegalArgumentException("Argument '" + key + "' must not be blank");
    }
    return value.toString();
  }

  /** An optional string argument; {@code null} when absent or blank. */
  private static String optional(Map<String, Object> args, String key) {
    if (args == null) return null;
    Object value = args.get(key);
    if (value == null || value.toString().isBlank()) return null;
    return value.toString();
  }

  private static boolean optionalBoolean(Map<String, Object> args, String key, boolean defaultValue) {
    if (args == null || !args.containsKey(key) || args.get(key) == null) return defaultValue;
    Object value = args.get(key);
    if (value instanceof Boolean bool) return bool;
    if ("true".equalsIgnoreCase(value.toString())) return true;
    if ("false".equalsIgnoreCase(value.toString())) return false;
    throw new IllegalArgumentException("Argument '" + key + "' must be a boolean");
  }

  private static JsonSchema emptySchema() {
    return new JsonSchema("object", Map.of(), List.of(), null, null, null);
  }

  private static JsonSchema schema(Map<String, Object> properties, List<String> required) {
    return new JsonSchema("object", properties, required, null, null, null);
  }

  private static Map<String, Object> prop(String type, String description) {
    return Map.of("type", type, "description", description);
  }

  /** {@code Map.of} tops out at ten pairs; the sweep schema needs more. */
  private static Map<String, Object> mapOf(Object... keyValuePairs) {
    Map<String, Object> map = new LinkedHashMap<>();
    for (int i = 0; i < keyValuePairs.length; i += 2) {
      map.put((String) keyValuePairs[i], keyValuePairs[i + 1]);
    }
    return map;
  }
}
