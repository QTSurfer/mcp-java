package com.qtsurfer.mcp.service;

import com.qtsurfer.api.client.model.BacktestList;
import com.qtsurfer.api.client.model.SweepGroupValidation;
import com.qtsurfer.api.client.model.SweepGroupValidationDatasetsInner;
import com.qtsurfer.api.client.model.LivePaper;
import com.qtsurfer.api.sdk.BacktestHistoryQuery;
import com.qtsurfer.api.client.model.Collection;
import com.qtsurfer.api.client.model.CollectionCreateRequest;
import com.qtsurfer.api.client.model.CollectionUpdateRequest;
import com.qtsurfer.api.client.model.DatasetImportRequest;
import com.qtsurfer.api.client.model.PoolDetail;

import com.qtsurfer.api.client.model.Exchange;
import com.qtsurfer.api.client.model.ExecuteSweepAccepted;
import com.qtsurfer.api.client.model.ExecuteSweepGroupAccepted;
import com.qtsurfer.api.client.model.ExecuteSweepGroupResult;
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
import com.qtsurfer.api.client.model.StrategyState;
import com.qtsurfer.api.client.model.Account;
import com.qtsurfer.api.client.model.Plan;
import com.qtsurfer.api.client.model.PlanList;
import com.qtsurfer.api.client.model.SweepValidation;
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
import com.qtsurfer.api.client.model.LiveSource;
import com.qtsurfer.api.client.model.SignalDeliveryPage;
import com.qtsurfer.api.client.model.LiveInstrumentPage;
import com.qtsurfer.api.client.model.LiveTradePage;
import com.qtsurfer.api.client.model.LiveSignalPage;
import com.qtsurfer.api.client.model.LiveStreamRevoked;
import com.qtsurfer.api.client.model.LiveStreamUrl;
import com.qtsurfer.api.client.model.PublicLiveListResponse;
import com.qtsurfer.api.client.model.StartLiveRequest;
import com.qtsurfer.api.client.model.UpdateLiveRequest;
import com.qtsurfer.api.client.model.SendLiveCommandRequest;
import com.qtsurfer.api.client.model.SweepSensitivity;
import com.qtsurfer.api.client.model.WalkForwardFold;
import com.qtsurfer.api.client.model.WalkForwardResult;
import com.qtsurfer.api.sdk.ParamAxis;
import com.qtsurfer.api.sdk.BoundedEquityCurve;
import com.qtsurfer.api.sdk.EquityCurvePoint;
import com.qtsurfer.api.sdk.SweepGroupRank;
import com.qtsurfer.api.sdk.SweepGroupRequest;
import com.qtsurfer.api.sdk.SweepObjective;
import com.qtsurfer.api.sdk.SweepRequest;
import com.qtsurfer.api.sdk.ValidationOutcome;
import com.qtsurfer.api.sdk.WalkForwardSpec;
import com.qtsurfer.mcp.model.JobStatus;
import com.qtsurfer.mcp.model.JobSummary;
import com.qtsurfer.mcp.model.DatasetSummary;
import com.qtsurfer.mcp.model.DatasetUploadResult;
import com.qtsurfer.mcp.model.DatasetUploadStatus;
import com.qtsurfer.mcp.model.DatasetImportResult;
import com.qtsurfer.mcp.model.DatasetImportStatus;
import com.qtsurfer.mcp.model.StrategyCompilation;
import com.qtsurfer.mcp.model.MarketDataDownload;

import java.time.Instant;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory stub for local development and unit / integration testing.
 * No network calls — state is in the JVM heap for the lifetime of the instance.
 *
 * <p>The sweep side answers with synthetic but structurally faithful payloads: a leaderboard
 * longer than any sane display cap, a {@code truncated} flag, plateau scores with neighbour
 * counts, and — when the request asks for it — a walk-forward block with one row per fold.
 * That is what lets the offline tests exercise the capping and the walk-forward shape without
 * a backend. A sweep group answers the same way: a capped leaderboard whose first vector never
 * lost, whose last one entered no dataset, and whose cells say whether each one entered.
 */
public class BacktestingServiceStub implements BacktestingService {

  /** How many leaderboard rows the stub's synthetic sweep carries, at most. */
  private static final int STUB_LEADERBOARD_ROWS = 25;
  /** How many pair surfaces the stub's synthetic sensitivity carries, at most. */
  private static final int STUB_HEATMAP_CAP = 3;
  /** The span every dataset of a synthetic sweep group claims. */
  private static final OffsetDateTime STUB_GROUP_FROM = OffsetDateTime.parse("2026-01-01T00:00:00Z");
  private static final OffsetDateTime STUB_GROUP_TO = OffsetDateTime.parse("2026-02-01T00:00:00Z");

  private final Map<String, JobSummary> jobs = new ConcurrentHashMap<>();
  private final Map<String, ExecuteSweepResult> sweeps = new ConcurrentHashMap<>();
  /** Cadence each submitted run or sweep named; the stub has no plan, so it has no default to report. */
  private final Map<String, String> cadences = new ConcurrentHashMap<>();
  private final Map<String, SweepSensitivity> sensitivities = new ConcurrentHashMap<>();
  private final Map<String, ExecuteSweepGroupResult> sweepGroups = new ConcurrentHashMap<>();
  private final Map<String, Collection> collections = new ConcurrentHashMap<>();
  private final Map<String, StrategySummary> strategies = new ConcurrentHashMap<>();
  private final Map<String, String> strategySource = new ConcurrentHashMap<>();
  private final Map<String, DatasetSummary> datasets = new ConcurrentHashMap<>();
  private final Map<String, DatasetUploadStatus> uploads = new ConcurrentHashMap<>();
  private final Map<String, DatasetImportStatus> imports = new ConcurrentHashMap<>();
  private final Map<String, LiveRunWithStream> liveRuns = new ConcurrentHashMap<>();
  private volatile StartLiveRequest lastStartLiveRequest;
  private volatile DatasetImportRequest lastDatasetImportRequest;

  /** @return the last typed import submitted to this stub */
  public DatasetImportRequest getLastDatasetImportRequest() { return lastDatasetImportRequest; }

  @Override
  public SweepValidation validateSweep(SweepRequest request) {
    var grid = enumerate(request.params());
    int gridSize = grid.values().stream().mapToInt(List::size).reduce(1, (a, b) -> a * b);
    int offsets = request.offsets() == null ? 1 : request.offsets().size();
    return new SweepValidation().gridSize(gridSize).shards(1).totalRuns(gridSize * offsets)
        .offsets(request.offsets());
  }

  @Override
  public PlanList getPlans() {
    return new PlanList().plans(List.of(new Plan().id("free").maxSweepCartesian(100)));
  }

  @Override
  public Account getAccount() {
    return new Account().userId("stub-user").tier("free")
        .scopes(Map.of("exchanges", List.of("read"), "backtests", List.of("read", "execute")))
        .apiKeyExpiresAt(OffsetDateTime.parse("2030-01-01T00:00:00Z"))
        .maxDatasets(10).maxCollections(3).maxDatasetBytes(1_000_000L).maxTotalStorageBytes(10_000_000L)
        .maxSweepCartesian(10_000).maxImportRangeHours(168);
  }

  @Override
  public AccountUsage getAccountUsage() {
    return new AccountUsage().datasetsUsed(datasets.size()).datasetBytesUsed(0L)
        .signalsUsed(0).signalBytesUsed(0L).strategiesUsed(strategies.size())
        .strategyBytesUsed(0L).storageBytesUsed(0L);
  }

  @Override
  public LiveRunWithStream startLive(String strategyId, StartLiveRequest request) {
    if (!strategies.containsKey(strategyId)) throw new IllegalArgumentException("No such strategy: " + strategyId);
    lastStartLiveRequest = request;
    String runId = "live-" + UUID.randomUUID().toString().substring(0, 8);
    LiveRunWithStream run = new LiveRunWithStream().strategyId(strategyId).runId(runId)
        .visibility(LiveRunWithStream.VisibilityEnum.PRIVATE).stage(LiveRunWithStream.StageEnum.SANDBOX)
        .state(request.getSources() == null || request.getSources().isEmpty() ? "WAITING" : "STARTING")
        .desired(LiveRunWithStream.DesiredEnum.RUNNING)
        .sources(request.getSources() == null ? List.of() : request.getSources().stream().map(source -> new LiveSource()
            .venueType(LiveSource.VenueTypeEnum.fromValue(source.getVenueType().getValue()))
            .exchange(source.getExchange()).segment(source.getSegment())
            .type(LiveSource.TypeEnum.fromValue(source.getType().getValue()))
            .instruments(source.getInstruments() == null ? List.of() : source.getInstruments())).toList())
        .params(request.getParams() == null ? Map.of() : request.getParams())
        .paramsVersion(1).relay(Boolean.TRUE.equals(request.getRelay())).startedAtMs(System.currentTimeMillis());
    run.warmFrom(request.getWarmFrom() == null ? 300 : request.getWarmFrom());
    run.sandboxMinutes(request.getSandboxMinutes());
    if (Boolean.TRUE.equals(request.getStream())) {
      run.streamUrl(URI.create("wss://stream.invalid/live/" + runId));
    }
    liveRuns.put(strategyId, run);
    return run;
  }

  public StartLiveRequest getLastStartLiveRequest() {
    return lastStartLiveRequest;
  }

  @Override
  public LiveRunWithStream getLive(String strategyId) {
    LiveRunWithStream run = liveRuns.get(strategyId);
    if (run == null) throw new IllegalArgumentException("No live run for strategy: " + strategyId);
    return run;
  }

  @Override
  public LiveRunDetail getLiveRun(String runId) {
    LiveRunWithStream run = liveRuns.values().stream().filter(candidate -> runId.equals(candidate.getRunId()))
        .findFirst().orElseThrow(() -> new IllegalArgumentException("No live run: " + runId));
    return new LiveRunDetail().strategyId(run.getStrategyId()).runId(run.getRunId()).name(run.getName())
        .description(run.getDescription()).visibility(LiveRunDetail.VisibilityEnum.valueOf(run.getVisibility().name()))
        .stage(LiveRunDetail.StageEnum.valueOf(run.getStage().name())).state(run.getState())
        .desired(LiveRunDetail.DesiredEnum.valueOf(run.getDesired().name())).reason(run.getReason())
        .sources(run.getSources()).params(run.getParams()).paramsVersion(run.getParamsVersion())
        .relay(run.getRelay()).startedAtMs(run.getStartedAtMs()).stats(run.getStats()).warmFrom(run.getWarmFrom())
        .updatedAtMs(System.currentTimeMillis()).attachments(run.getAttachments());
  }

  @Override
  public LiveAttachmentAccepted attachLiveSource(String runId, AttachLiveSourceRequest request) {
    LiveRunWithStream run = liveRuns.values().stream().filter(candidate -> runId.equals(candidate.getRunId()))
        .findFirst().orElseThrow(() -> new IllegalArgumentException("No live run: " + runId));
    long now = System.currentTimeMillis();
    String attachmentId = "attachment-" + UUID.randomUUID().toString().substring(0, 8);
    var requestedSource = request.getSource();
    LiveSource source = new LiveSource()
        .venueType(LiveSource.VenueTypeEnum.fromValue(requestedSource.getVenueType().getValue()))
        .exchange(requestedSource.getExchange()).segment(requestedSource.getSegment())
        .type(LiveSource.TypeEnum.fromValue(requestedSource.getType().getValue()))
        .instruments(requestedSource.getInstruments() == null ? List.of() : requestedSource.getInstruments());
    LiveAttachment attachment = new LiveAttachment().attachmentId(attachmentId).source(source)
        .warmFrom(request.getWarmFrom()).ref(request.getRef()).state("ATTACHING")
        .createdAtMs(now).effectiveAtMs(now + 5_000);
    List<LiveAttachment> attachments = new ArrayList<>(run.getAttachments());
    attachments.add(attachment);
    run.attachments(attachments);
    return new LiveAttachmentAccepted().attachmentId(attachmentId)
        .state(LiveAttachmentAccepted.StateEnum.ATTACHING).effectiveAtMs(attachment.getEffectiveAtMs());
  }

  @Override
  public LiveAttachmentAccepted detachLiveSource(String runId, String attachmentId) {
    LiveRunWithStream run = liveRuns.values().stream().filter(candidate -> runId.equals(candidate.getRunId()))
        .findFirst().orElseThrow(() -> new IllegalArgumentException("No live run: " + runId));
    LiveAttachment attachment = run.getAttachments().stream()
        .filter(candidate -> attachmentId.equals(candidate.getAttachmentId())).findFirst()
        .orElseThrow(() -> new IllegalArgumentException("No attachment: " + attachmentId));
    long effectiveAtMs = System.currentTimeMillis() + 5_000;
    attachment.state("DETACHING").reason("OWNER").effectiveAtMs(effectiveAtMs);
    return new LiveAttachmentAccepted().attachmentId(attachmentId)
        .state(LiveAttachmentAccepted.StateEnum.DETACHING).effectiveAtMs(effectiveAtMs);
  }

  @Override
  public SignalDeliveryPage getLiveRunDeliveries(String runId, String status, String cursor, Integer limit) {
    getLiveRun(runId);
    return new SignalDeliveryPage().deliveries(List.of());
  }

  @Override
  public LiveInstrumentPage getLiveRunInstruments(String runId, String cursor, Integer limit) {
    getLiveRun(runId);
    return new LiveInstrumentPage().instruments(List.of());
  }

  @Override
  public LiveTradePage getLiveRunTrades(String runId, String instrument, String instrumentId, String cursor, Integer limit) {
    getLiveRun(runId);
    return new LiveTradePage().trades(List.of());
  }

  @Override
  public LiveRun stopLive(String strategyId) {
    LiveRunWithStream run = getLive(strategyId).desired(LiveRunWithStream.DesiredEnum.STOPPED).state("STOPPING");
    return new LiveRun().strategyId(run.getStrategyId()).runId(run.getRunId()).name(run.getName())
        .description(run.getDescription()).visibility(LiveRun.VisibilityEnum.valueOf(run.getVisibility().name()))
        .stage(LiveRun.StageEnum.valueOf(run.getStage().name())).state(run.getState())
        .desired(LiveRun.DesiredEnum.valueOf(run.getDesired().name())).reason(run.getReason())
        .sources(run.getSources()).params(run.getParams()).paramsVersion(run.getParamsVersion())
        .relay(run.getRelay()).startedAtMs(run.getStartedAtMs()).stats(run.getStats());
  }

  @Override
  public LiveStreamUrl rotateLiveStream(String runId) {
    LiveRunWithStream run = liveRuns.values().stream().filter(candidate -> runId.equals(candidate.getRunId()))
        .findFirst().orElseThrow(() -> new IllegalArgumentException("No live run: " + runId));
    URI streamUrl = URI.create("wss://stream.invalid/live/" + runId + "/rotated");
    run.streamUrl(streamUrl);
    return new LiveStreamUrl().streamUrl(streamUrl);
  }

  @Override
  public LiveStreamRevoked revokeLiveStream(String runId) {
    LiveRunWithStream run = liveRuns.values().stream().filter(candidate -> runId.equals(candidate.getRunId()))
        .findFirst().orElseThrow(() -> new IllegalArgumentException("No live run: " + runId));
    run.streamUrl(null);
    return new LiveStreamRevoked().runId(runId).revoked(true);
  }

  @Override
  public LiveListResponse listLive(String cursor, Integer limit) {
    return new LiveListResponse().runs(List.of());
  }

  @Override
  public PublicLiveListResponse listPublicLive(String cursor, Integer limit) {
    return new PublicLiveListResponse().runs(List.of());
  }

  @Override
  public LiveRunCompact updateLive(String runId, UpdateLiveRequest request) {
    LiveRunWithStream run = liveRuns.values().stream().filter(candidate -> runId.equals(candidate.getRunId()))
        .findFirst().orElseThrow(() -> new IllegalArgumentException("No live run: " + runId));
    if (request.getName() != null) run.name(request.getName());
    if (request.getDescription() != null) run.description(request.getDescription());
    if (request.getVisibility() != null) run.visibility(LiveRunWithStream.VisibilityEnum.valueOf(request.getVisibility().name()));
    return new LiveRunCompact().runId(runId).name(run.getName()).description(run.getDescription())
        .visibility(LiveRunCompact.VisibilityEnum.valueOf(run.getVisibility().name()))
        .stage(LiveRunCompact.StageEnum.valueOf(run.getStage().name())).state(run.getState())
        .sources(run.getSources());
  }

  @Override
  public LiveParamsUpdateResult updateLiveParams(String runId, Map<String, Object> params) {
    LiveRunWithStream run = liveRuns.values().stream().filter(candidate -> runId.equals(candidate.getRunId()))
        .findFirst().orElseThrow(() -> new IllegalArgumentException("No live run: " + runId));
    run.params(params).paramsVersion(run.getParamsVersion() + 1);
    return new LiveParamsUpdateResult().runId(runId).paramsVersion(run.getParamsVersion())
        .effectiveAtMs("WAITING".equals(run.getState()) ? null : System.currentTimeMillis());
  }

  @Override
  public LiveCommandResult sendLiveCommand(String runId, SendLiveCommandRequest request) {
    if (liveRuns.values().stream().noneMatch(candidate -> runId.equals(candidate.getRunId()))) {
      throw new IllegalArgumentException("No live run: " + runId);
    }
    return new LiveCommandResult().runId(runId).commandId("cmd-stub")
        .effectiveAtMs(System.currentTimeMillis());
  }

  @Override
  public LiveSignalPage getLiveSignals(
      String runId, Long sinceMs, String instrument, String cursor, Integer limit) {
    return new LiveSignalPage().signals(List.of());
  }

  // ---- datasets -------------------------------------------------------------

  @Override
  public StrategyCompilation compileStrategy(String strategyCode) {
    if (strategyCode == null || strategyCode.isBlank()) {
      throw new IllegalArgumentException("strategyCode is required");
    }
    String strategyId = "st-" + UUID.randomUUID().toString().substring(0, 8);
    strategies.put(strategyId, new StrategySummary().strategyId(strategyId)
        .compiledAt(OffsetDateTime.now()).requiredSources(List.of()));
    strategySource.put(strategyId, strategyCode);
    return new StrategyCompilation(strategyId, List.of());
  }

  @Override
  public List<DatasetSummary> listDatasets(boolean includeDeleted) {
    return listDatasets(includeDeleted, null);
  }

  @Override
  public List<DatasetSummary> listDatasets(boolean includeDeleted, String collectionId) {
    return datasets.values().stream().filter(dataset -> collectionId == null
        || ("none".equals(collectionId) ? dataset.collectionId() == null
            : collectionId.equals(dataset.collectionId()))).toList();
  }

  @Override
  public Collection createCollection(CollectionCreateRequest request) {
    OffsetDateTime now = OffsetDateTime.now();
    String id = "dc-" + UUID.randomUUID();
    var collection = new Collection().collectionId(id).name(request.getName())
        .description(request.getDescription()).datasetCount(0).createdAt(now).updatedAt(now);
    collections.put(id, collection);
    return collection;
  }

  @Override
  public List<Collection> listCollections() {
    return collections.keySet().stream().map(this::getCollection)
        .sorted(Comparator.comparing(Collection::getName)).toList();
  }

  @Override
  public Collection getCollection(String collectionId) {
    Collection collection = collections.get(collectionId);
    if (collection == null) throw new IllegalArgumentException("No such collection: " + collectionId);
    return collection.datasetCount(listDatasets(false, collectionId).size());
  }

  @Override
  public Collection updateCollection(String collectionId, CollectionUpdateRequest request) {
    Collection collection = getCollection(collectionId);
    if (request.getName() != null) collection.name(request.getName());
    if (request.getDescription() != null) {
      collection.description(request.getDescription().isBlank() ? null : request.getDescription());
    }
    return collection.updatedAt(OffsetDateTime.now());
  }

  @Override
  public void deleteCollection(String collectionId) {
    getCollection(collectionId);
    collections.remove(collectionId);
    for (DatasetSummary dataset : listDatasets(false, collectionId)) moveDataset(dataset.datasetId(), null);
  }

  @Override
  public DatasetSummary moveDataset(String datasetId, String collectionId) {
    if (collectionId != null) getCollection(collectionId);
    DatasetSummary current = datasets.get(datasetId);
    if (current == null) throw new IllegalArgumentException("No such dataset: " + datasetId);
    var moved = new DatasetSummary(current.datasetId(), current.name(), current.instrument(),
        current.type(), current.currentVersionId(), current.from(), current.to(), current.cadence(),
        current.dataFormat(), current.deletedAt(), collectionId, current.meta());
    datasets.put(datasetId, moved);
    return moved;
  }

  @Override
  public Optional<DatasetSummary> getDataset(String datasetId) {
    return Optional.ofNullable(datasets.get(datasetId));
  }

  @Override
  public void deleteDataset(String datasetId) {
    if (datasets.remove(datasetId) == null) {
      throw new IllegalArgumentException("No such dataset: " + datasetId);
    }
  }

  @Override
  public DatasetUploadResult uploadDataset(
      String datasetId, String name, String instrument, String filePath) {
    String targetDatasetId = datasetId;
    if (targetDatasetId == null || targetDatasetId.isBlank()) {
      if (name == null || name.isBlank() || instrument == null || instrument.isBlank()) {
        throw new IllegalArgumentException("name and instrument are required when datasetId is absent");
      }
      targetDatasetId = "ds-" + UUID.randomUUID().toString().substring(0, 8);
      datasets.put(targetDatasetId, new DatasetSummary(
          targetDatasetId, name, instrument, null, null, null, null, null, null));
    } else if (!datasets.containsKey(targetDatasetId)) {
      throw new IllegalArgumentException("No such dataset: " + targetDatasetId);
    }
    String uploadId = "up-" + UUID.randomUUID().toString().substring(0, 8);
    String jobId = "ing-" + UUID.randomUUID().toString().substring(0, 8);
    uploads.put(uploadKey(targetDatasetId, uploadId), new DatasetUploadStatus(
        targetDatasetId, uploadId, "INGESTING", jobId, null, null, null, null, null, null));
    return new DatasetUploadResult(targetDatasetId, uploadId, jobId, 0L);
  }

  @Override
  public Optional<DatasetUploadStatus> getDatasetUpload(String datasetId, String uploadId) {
    return Optional.ofNullable(uploads.get(uploadKey(datasetId, uploadId)));
  }

  @Override
  public String finalizeDatasetUpload(String datasetId, String uploadId) {
    DatasetUploadStatus status = uploads.get(uploadKey(datasetId, uploadId));
    if (status == null) throw new IllegalArgumentException("No such dataset upload");
    return status.ingestJobId();
  }

  @Override
  public DatasetImportResult importDataset(String name, String instrument, String from, String to,
      String network, String protocol, String version, String contract) {
    String datasetId = "ds-" + UUID.randomUUID().toString().substring(0, 8);
    String importId = "imp-" + UUID.randomUUID().toString().substring(0, 8);
    String jobId = "ing-" + UUID.randomUUID().toString().substring(0, 8);
    datasets.put(datasetId, new DatasetSummary(datasetId, name, instrument, null, from, to, null, null, null));
    imports.put(uploadKey(datasetId, importId), new DatasetImportStatus(
        datasetId, importId, "FETCHING", jobId, null, null));
    return new DatasetImportResult(datasetId, importId, jobId, "FETCHING", null);
  }

  @Override
  public Optional<DatasetImportStatus> getDatasetImport(String datasetId, String importId) {
    return Optional.ofNullable(imports.get(uploadKey(datasetId, importId)));
  }

  @Override
  public DatasetImportResult importDataset(DatasetImportRequest request) {
    lastDatasetImportRequest = request;
    DatasetImportResult result = importDataset(request.getName(), request.getInstrument(), request.getFrom().toString(),
        request.getTo().toString(), null, null, null, null);
    return new DatasetImportResult(result.datasetId(), result.importId(), result.jobId(), result.status(),
        request.getCadence() == null ? null : request.getCadence().getValue());
  }

  @Override
  public List<PoolDetail> listPools(String exchangeId, String segment) {
    return List.of(new PoolDetail().id("0x0000000000000000000000000000000000000001")
        .symbol("WETH/USDC").base("WETH").quote("USDC")
        .baseAddress("0x0000000000000000000000000000000000000002")
        .quoteAddress("0x0000000000000000000000000000000000000003")
        .feePercent(new BigDecimal("0.3"))
        .tvlUsd(new BigDecimal("20000"))
        .volume24hUsd(new BigDecimal("1000")));
  }

  private static String uploadKey(String datasetId, String uploadId) {
    return datasetId + ":" + uploadId;
  }

  @Override
  public List<Exchange> listExchanges() {
    return List.of(
        new Exchange().id("binance").name("Binance").description("Binance spot exchange")
            .venueType(Exchange.VenueTypeEnum.CEX).segments(Set.of("spot", "futures"))
            .liveSegments(Set.of("spot")),
        new Exchange().id("binancefutures").name("Binance Futures")
            .description("Binance perpetual futures exchange").venueType(Exchange.VenueTypeEnum.CEX)
            .segments(Set.of("futures")).liveSegments(Set.of()),
        new Exchange().id("robinhood").name("Robinhood Chain").venueType(Exchange.VenueTypeEnum.DEX)
            .segments(Set.of("uniswap-v3")).liveSegments(Set.of("uniswap-v3")));
  }

  @Override
  public List<InstrumentDetail> listInstruments(String exchangeId, String segment) {
    if ("binancefutures".equals(exchangeId)) {
      return List.of(
          new InstrumentDetail().id("BTC/USDT:USDT").base("BTC").quote("USDT"),
          new InstrumentDetail().id("ETH/USDT:USDT").base("ETH").quote("USDT"));
    }
    return List.of(
        new InstrumentDetail().id("BTC/USDT").base("BTC").quote("USDT"),
        new InstrumentDetail().id("ETH/USDT").base("ETH").quote("USDT"),
        new InstrumentDetail().id("BNB/USDT").base("BNB").quote("USDT"),
        new InstrumentDetail().id("SOL/USDT").base("SOL").quote("USDT"));
  }

  @Override
  public MarketDataDownload downloadTickers(
      String exchangeId, String base, String quote, String hour, String format,
      String outputPath, boolean overwrite) {
    return stubDownload(format, outputPath);
  }

  @Override
  public MarketDataDownload downloadKlines(
      String exchangeId, String base, String quote, String hour, String format,
      String outputPath, boolean overwrite) {
    return stubDownload(format, outputPath);
  }

  private static MarketDataDownload stubDownload(String format, String outputPath) {
    if (outputPath == null || outputPath.isBlank()) {
      throw new IllegalArgumentException("outputPath is required");
    }
    String normalizedFormat = format == null || format.isBlank() ? "lastra" : format.toLowerCase();
    if (!"lastra".equals(normalizedFormat) && !"parquet".equals(normalizedFormat)) {
      throw new IllegalArgumentException("format must be lastra or parquet");
    }
    return new MarketDataDownload(outputPath, 0L, normalizedFormat);
  }

  @Override
  public String submitBacktest(com.qtsurfer.api.sdk.BacktestRequest request) {
    if (request.strategy() == null || request.strategy().isBlank()) {
      throw new IllegalArgumentException("strategyCode is required");
    }
    if (request.exchangeId() == null || request.exchangeId().isBlank()) {
      throw new IllegalArgumentException("exchangeId is required");
    }
    String strategyId = "st-" + UUID.randomUUID().toString().substring(0, 8);
    strategies.put(strategyId, new StrategySummary()
        .strategyId(strategyId)
        .compiledAt(OffsetDateTime.now())
        .requiredSources(List.of()));
    strategySource.put(strategyId, request.strategy());

    String jobId = "bt-" + UUID.randomUUID().toString().substring(0, 8);
    jobs.put(
        jobId,
        new JobSummary(jobId, request.datasetId() == null ? request.instrument() : "dataset:" + request.datasetId(),
            request.exchangeId(), JobStatus.EXECUTING, Instant.now().toString()));
    if (request.cadence() != null) cadences.put(jobId, request.cadence());
    return jobId;
  }

  /** {@inheritDoc} The stub reports only a cadence the request named: it has no plan default. */
  @Override
  public Optional<String> getBacktestCadence(String jobId) {
    return Optional.ofNullable(cadences.get(jobId));
  }

  /**
   * {@inheritDoc}
   *
   * <p>There is no platform behind the stub, so a job it never issued stays unknown whatever
   * {@code exchangeId} says.
   */
  @Override
  public Optional<JobSummary> getJobStatus(String jobId, String exchangeId) {
    return Optional.ofNullable(jobs.get(jobId));
  }

  @Override
  public boolean cancelBacktest(String jobId) {
    JobSummary job = jobs.get(jobId);
    if (job == null || job.status() != JobStatus.EXECUTING) return false;
    jobs.put(jobId, new JobSummary(
        jobId, job.instrument(), job.exchangeId(), JobStatus.CANCELED, job.submittedAt()));
    return true;
  }

  @Override
  public List<JobSummary> listJobs(JobStatus status) {
    List<JobSummary> all = new ArrayList<>(jobs.values());
    if (status != null) all.removeIf(j -> j.status() != status);
    return all;
  }

  // ---- strategies ------------------------------------------------------------

  @Override
  public ValidationOutcome validateStrategy(String strategyId) {
    StrategyState state = strategyState(strategyId);
    return new ValidationOutcome.NotQueued(state);
  }

  @Override
  public Optional<StrategyState> getStrategy(String strategyId) {
    return strategies.containsKey(strategyId)
        ? Optional.of(strategyState(strategyId)) : Optional.empty();
  }

  private StrategyState strategyState(String strategyId) {
    if (!strategies.containsKey(strategyId)) {
      throw new IllegalArgumentException("No such strategy: " + strategyId);
    }
    return new StrategyState().strategyId(strategyId)
        .validation(StrategyState.ValidationEnum.PASSED);
  }

  @Override
  public List<StrategySummary> listStrategies(boolean includeDeleted) {
    return new ArrayList<>(strategies.values());
  }

  @Override
  public void deleteStrategy(String strategyId) {
    if (strategies.remove(strategyId) == null) {
      throw new IllegalArgumentException("No such strategy: " + strategyId);
    }
    strategySource.remove(strategyId);
  }

  @Override
  public String getStrategyCode(String strategyId) {
    String code = strategySource.get(strategyId);
    if (code == null) {
      throw new IllegalArgumentException("No such strategy: " + strategyId);
    }
    return code;
  }

  // ---- sweeps ---------------------------------------------------------------

  @Override
  public ExecuteSweepAccepted submitSweep(SweepRequest request) {
    if (request.strategy().isBlank()) {
      throw new IllegalArgumentException("strategyCode is required");
    }
    if (request.exchangeId() == null || request.exchangeId().isBlank()) {
      throw new IllegalArgumentException("exchangeId is required");
    }
    if (request.instrument() == null && request.datasetId() == null) {
      throw new IllegalArgumentException("instrument or datasetId is required");
    }
    String sweepId = "sw-" + UUID.randomUUID().toString().substring(0, 8);
    Map<String, List<Object>> grid = enumerate(request.params());
    int gridSize = grid.values().stream().mapToInt(List::size).reduce(1, (a, b) -> a * b);
    WalkForwardSpec wf = request.walkForward();

    sweeps.put(sweepId, syntheticResult(sweepId, gridSize, wf));
    sensitivities.put(sweepId, syntheticSensitivity(sweepId, grid));
    if (request.cadence() != null) cadences.put(sweepId, request.cadence());

    ExecuteSweepAccepted accepted = new ExecuteSweepAccepted()
        .sweepId(sweepId)
        .requestId("prep-" + sweepId)
        .totalRuns(wf == null ? gridSize : gridSize * wf.folds())
        .shards(1)
        .seed(request.seed() != null ? request.seed() : 42L)
        .queued(true);
    if (wf != null) {
      accepted.walkForward(new com.qtsurfer.api.client.model.WalkForwardAccepted()
          .folds(wf.folds())
          .inSamplePct(wf.inSamplePct() != null ? wf.inSamplePct() : 70)
          .totalRuns(gridSize * wf.folds()));
    }
    return accepted;
  }

  /** {@inheritDoc} The stub reports only a cadence the request named: it has no plan default. */
  @Override
  public Optional<String> getSweepCadence(String sweepId) {
    return Optional.ofNullable(cadences.get(sweepId));
  }

  @Override
  public Optional<ExecuteSweepResult> getSweepStatus(String sweepId) {
    return Optional.ofNullable(sweeps.get(sweepId));
  }

  @Override
  public Optional<BoundedEquityCurve> getSweepRunEquityCurve(
      String sweepId, int runIx, Integer maxResample) {
    if (!sweeps.containsKey(sweepId)) return Optional.empty();
    int limit = maxResample == null ? BoundedEquityCurve.DEFAULT_MAX_RESAMPLE : maxResample;
    BoundedEquityCurve.validateMaxResample(limit);
    long start = 1_700_000_000_000L + runIx * 1_000L;
    return Optional.of(new BoundedEquityCurve(List.of(
        new EquityCurvePoint(start, 100.0),
        new EquityCurvePoint(start + 60_000L, 101.5),
        new EquityCurvePoint(start + 120_000L, 99.75)), 12, true));
  }

  @Override
  public boolean cancelSweep(String sweepId) {
    ExecuteSweepResult result = sweeps.get(sweepId);
    if (result == null || result.getStatus() == ExecuteSweepResult.StatusEnum.CANCELLED) {
      return false;
    }
    result.setStatus(ExecuteSweepResult.StatusEnum.CANCELLED);
    return true;
  }

  @Override
  public Optional<SweepSensitivity> getSweepSensitivity(String sweepId, SweepObjective objective) {
    SweepSensitivity sensitivity = sensitivities.get(sweepId);
    if (sensitivity == null) return Optional.empty();
    if (objective != null) {
      sensitivity.setObjective(
          SweepSensitivity.ObjectiveEnum.fromValue(objective.wire()));
    }
    return Optional.of(sensitivity);
  }

  // ---- sweep groups ---------------------------------------------------------

  @Override
  public BacktestList getBacktests(BacktestHistoryQuery query) {
    return new BacktestList().backtests(List.of());
  }

  @Override
  public LivePaper getLiveRunPaper(String runId) {
    return new LivePaper();
  }

  @Override
  public SweepGroupValidation validateSweepGroup(SweepGroupRequest request) {
    var offsets = request.offsets() == null ? List.<String>of() : request.offsets();
    var datasets = groupDatasets(request).stream().map(dataset ->
        new SweepGroupValidationDatasetsInner().datasetId(dataset.getDatasetId())
            .name(dataset.getName()).versionId(dataset.getVersionId()).instrument(dataset.getInstrument())
            .from(dataset.getFrom()).to(dataset.getTo())).toList();
    int gridSize = enumerate(request.params()).values().stream().mapToInt(List::size)
        .reduce(1, (a, b) -> a * b);
    return new SweepGroupValidation().gridSize(gridSize)
        .totalRuns((long) gridSize * datasets.size() * Math.max(1, offsets.size()))
        .datasets(datasets).offsets(offsets).outOfRange(List.of());
  }

  @Override
  public ExecuteSweepGroupAccepted submitSweepGroup(SweepGroupRequest request) {
    if (request.strategy().isBlank()) {
      throw new IllegalArgumentException("strategyCode is required");
    }
    List<SweepGroupDataset> frozen = groupDatasets(request);
    if (frozen.size() < 2) {
      throw new IllegalArgumentException(
          "A sweep group needs at least two datasets, this one holds " + frozen.size());
    }
    String groupId = "sg-" + UUID.randomUUID().toString().substring(0, 8);
    Map<String, List<Object>> grid = enumerate(request.params());
    int gridSize = grid.values().stream().mapToInt(List::size).reduce(1, (a, b) -> a * b);
    var offsets = request.offsets() == null ? List.<String>of() : request.offsets();
    int totalRuns = gridSize * frozen.size() * Math.max(1, offsets.size());

    sweepGroups.put(groupId, syntheticGroupResult(groupId, frozen, grid, gridSize, totalRuns).offsets(offsets));
    return new ExecuteSweepGroupAccepted()
        .groupId(groupId)
        .queued(true)
        .datasets(frozen)
        .gridSize(gridSize)
        .totalRuns(totalRuns)
        .seed(request.seed() != null ? request.seed() : 42L)
        .offset(request.offset())
        .offsets(offsets)
        .attachDelay(request.attachDelay());
  }

  @Override
  public Optional<ExecuteSweepGroupResult> getSweepGroupStatus(String groupId, SweepGroupRank rank) {
    return getSweepGroupStatus(groupId, rank == null ? null : rank.wire(), null);
  }

  @Override
  public Optional<ExecuteSweepGroupResult> getSweepGroupStatus(String groupId, String rank, String offset) {
    ExecuteSweepGroupResult result = sweepGroups.get(groupId);
    if (result != null && offset != null) result.setOffset(offset);
    if (result != null && rank != null) {
      // The stub labels the order but does not reorder its synthetic rows.
      result.setRank(rank);
    }
    return Optional.ofNullable(result);
  }

  @Override
  public boolean cancelSweepGroup(String groupId) {
    ExecuteSweepGroupResult result = sweepGroups.get(groupId);
    if (result == null || result.getStatus() == ExecuteSweepGroupResult.StatusEnum.CANCELLED) {
      return false;
    }
    result.setStatus(ExecuteSweepGroupResult.StatusEnum.CANCELLED);
    return true;
  }

  /**
   * The datasets a group freezes at submit, in ascending order of id. A collection must exist and
   * contributes its datasets less the excluded ones; an explicit list is taken as given.
   */
  private List<SweepGroupDataset> groupDatasets(SweepGroupRequest request) {
    List<DatasetSummary> known = new ArrayList<>();
    if (request.collectionId() != null) {
      getCollection(request.collectionId());
      for (DatasetSummary dataset : listDatasets(false, request.collectionId())) {
        if (!request.excludeDatasetIds().contains(dataset.datasetId())) known.add(dataset);
      }
    } else {
      for (String datasetId : request.datasetIds()) {
        known.add(datasets.getOrDefault(datasetId, new DatasetSummary(
            datasetId, datasetId, "BTC/USDT", null, "v-" + datasetId, null, null, null, null, null)));
      }
    }
    known.sort(Comparator.comparing(DatasetSummary::datasetId));
    List<SweepGroupDataset> frozen = new ArrayList<>(known.size());
    for (DatasetSummary dataset : known) {
      frozen.add(new SweepGroupDataset()
          .datasetId(dataset.datasetId())
          .versionId(dataset.currentVersionId() != null ? dataset.currentVersionId() : "v-" + dataset.datasetId())
          .name(dataset.name())
          .instrument(dataset.instrument())
          .from(STUB_GROUP_FROM).to(STUB_GROUP_TO)
          .requestId("prep-" + dataset.datasetId())
          .sweepId("sw-" + dataset.datasetId())
          .status(SweepGroupDataset.StatusEnum.COMPLETED));
    }
    return frozen;
  }

  /**
   * A finished group over {@code frozen}. The first vector gained on every dataset, so it has no
   * {@code profitRatio}; the last one, when there is more than one, entered none, so it has neither
   * a {@code winRate} nor a {@code profitRatio}; every other vector lost on the first dataset.
   */
  private static ExecuteSweepGroupResult syntheticGroupResult(String groupId,
      List<SweepGroupDataset> frozen, Map<String, List<Object>> grid, int gridSize, int totalRuns) {
    int carried = Math.min(gridSize, STUB_LEADERBOARD_ROWS);
    int datasetCount = frozen.size();
    List<SweepGroupVector> rows = new ArrayList<>(carried);
    for (int i = 0; i < carried; i++) {
      boolean neverLost = i == 0;
      boolean noEntries = carried > 1 && i == carried - 1;
      SweepGroupVector vector = new SweepGroupVector()
          .rank(i + 1).gridIx(i)
          .datasets(datasetCount)
          .aborted(false);
      vectorAt(grid, i).forEach(vector::putParamsItem);
      int entries = noEntries ? 0 : datasetCount;
      int wins = noEntries ? 0 : (neverLost ? datasetCount : datasetCount - 1);
      double total = 0.0;
      for (int d = 0; d < datasetCount; d++) {
        double pnlPct = noEntries ? 0.0 : (!neverLost && d == 0 ? -1.5 : 3.2 - i * 0.1);
        total += pnlPct;
        vector.addByDatasetItem(new SweepGroupCell()
            .datasetId(frozen.get(d).getDatasetId())
            .trades(noEntries ? 0 : 10 + d)
            .entered(!noEntries)
            .pnlPct(pnlPct).pnl(pnlPct * 10)
            .aborted(false));
      }
      vector.entries(entries).wins(wins).totalPnlPct(total);
      if (!noEntries) vector.winRate((double) wins / entries);
      if (!noEntries && !neverLost) vector.profitRatio(2.0 - i * 0.05);
      rows.add(vector);
    }
    return new ExecuteSweepGroupResult()
        .groupId(groupId)
        .status(ExecuteSweepGroupResult.StatusEnum.COMPLETED)
        .rank("winRate")
        .datasets(frozen)
        .progress(new ExecuteSweepGroupResultProgress()
            .datasetsDone(datasetCount).datasets(datasetCount)
            .runsDone((long) totalRuns).runs((long) totalRuns))
        .leaderboardSize(gridSize)
        .truncated(gridSize > carried)
        .leaderboard(rows);
  }

  /** The parameter vector at {@code index} of the grid, axes taken in the order of {@code enumerate}. */
  private static Map<String, Object> vectorAt(Map<String, List<Object>> grid, int index) {
    Map<String, Object> vector = new LinkedHashMap<>();
    int remaining = index;
    for (Map.Entry<String, List<Object>> axis : grid.entrySet()) {
      int size = axis.getValue().size();
      vector.put(axis.getKey(), axis.getValue().get(remaining % size));
      remaining /= size;
    }
    return vector;
  }

  // ---- synthetic sweep payloads ---------------------------------------------

  /**
   * Expand each axis into the values a sweep of this grid would actually try.
   *
   * <p>Sorted by axis name. {@code SweepRequest} holds its grid in an immutable map whose
   * iteration order is not the submission order, so anything downstream that depends on axis
   * order — which pair surfaces survive a cap, most visibly — has to impose one of its own or
   * it is not reproducible from one run to the next.
   */
  private static Map<String, List<Object>> enumerate(Map<String, ParamAxis> params) {
    Map<String, List<Object>> out = new LinkedHashMap<>();
    new TreeMap<>(params).forEach((name, axis) -> {
      List<Object> values = new ArrayList<>();
      if (axis instanceof ParamAxis.Range r) {
        for (double v = r.from(); v <= r.to() + 1e-9; v += r.step()) {
          values.add(v);
        }
      } else if (axis instanceof ParamAxis.Values v) {
        values.addAll(v.values());
      }
      out.put(name, values);
    });
    return out;
  }

  private static ExecuteSweepResult syntheticResult(
      String sweepId, int gridSize, WalkForwardSpec wf) {
    ExecuteSweepResult result = new ExecuteSweepResult()
        .sweepId(sweepId)
        .status(ExecuteSweepResult.StatusEnum.COMPLETED)
        .objective(ExecuteSweepResult.ObjectiveEnum.SHARPE)
        .order(ExecuteSweepResult.OrderEnum.RANKED)
        .ranking(ExecuteSweepResult.RankingEnum.PLATEAU)
        .progress(new SweepProgress()
            .done((long) gridSize).total(gridSize)
            .aborted(0L).shardCount(1).pendingShards(0).failedShards(0L));

    if (wf != null) {
      int folds = wf.folds();
      List<SweepRunRow> rows = new ArrayList<>(folds);
      List<WalkForwardFold> foldRows = new ArrayList<>(folds);
      for (int i = 0; i < folds; i++) {
        // runIx carries the fold index on a walk-forward sweep, not a grid position.
        SweepRunRow row = new SweepRunRow()
            .runIx(i).rank(i + 1)
            .sharpe(1.5 - i * 0.1).sortino(1.9 - i * 0.1)
            .pnl(120.0 - i * 10).pnlPct(12.0 - i).maxDdPct(-6.5 - i)
            .trades(80L - i).winRate(0.55 - i * 0.01).aborted(false);
        rows.add(row);
        foldRows.add(new WalkForwardFold()
            .foldIx(i).vectorsRun(gridSize)
            .inSampleSharpe(1.9 - i * 0.1).outOfSample(row));
      }
      result.leaderboard(rows).leaderboardSize(folds).truncated(false);
      result.walkForward(new WalkForwardResult()
          .folds(folds)
          .inSamplePct(wf.inSamplePct() != null ? wf.inSamplePct() : 70)
          .completedFolds(folds)
          .paramDrift(0.25)
          .results(foldRows));
      return result;
    }

    int carried = Math.min(gridSize, STUB_LEADERBOARD_ROWS);
    List<SweepRunRow> rows = new ArrayList<>(carried);
    for (int i = 0; i < carried; i++) {
      rows.add(new SweepRunRow()
          .runIx(i).rank(i + 1)
          .plateauScore(1.4 - i * 0.03)
          .neighbourCount(i == 0 ? 0 : Math.min(4, i))
          .deflatedSharpe(0.97 - i * 0.02)
          .sharpe(1.6 - i * 0.03).sortino(2.0 - i * 0.03)
          .pnl(150.0 - i * 4).pnlPct(15.0 - i * 0.4).cagr(0.21 - i * 0.005)
          .maxDdPct(-7.0 - i * 0.2).trades(90L - i).winRate(0.57 - i * 0.003)
          .belowTradeFloor(false).aborted(false).runtimeMs(1200L + i));
    }
    return result
        .leaderboard(rows)
        .leaderboardSize(gridSize)
        .truncated(gridSize > carried)
        .pbo(0.32)
        .pboSplits(8);
  }

  private static SweepSensitivity syntheticSensitivity(
      String sweepId, Map<String, List<Object>> grid) {
    List<SweepMarginal> marginals = new ArrayList<>();
    grid.forEach((name, values) -> {
      SweepMarginal marginal = new SweepMarginal().param(name);
      for (int i = 0; i < values.size(); i++) {
        marginal.addPointsItem(new SweepMarginalPoint()
            .value(values.get(i)).count(4)
            .best(1.5 - i * 0.05).mean(0.9 - i * 0.04).worst(0.2 - i * 0.03));
      }
      marginals.add(marginal);
    });

    List<String> names = new ArrayList<>(grid.keySet());
    List<SweepHeatmap> heatmaps = new ArrayList<>();
    int pairs = 0;
    boolean dropped = false;
    for (int a = 0; a < names.size(); a++) {
      for (int b = a + 1; b < names.size(); b++) {
        if (pairs++ >= STUB_HEATMAP_CAP) { dropped = true; continue; }
        heatmaps.add(new SweepHeatmap()
            .paramA(names.get(a)).paramB(names.get(b))
            .addCellsItem(new SweepHeatmapCell()
                .valueA(grid.get(names.get(a)).get(0))
                .valueB(grid.get(names.get(b)).get(0))
                .count(2).best(1.4).mean(0.8)));
      }
    }
    return new SweepSensitivity()
        .sweepId(sweepId)
        .status(SweepSensitivity.StatusEnum.COMPLETED)
        .objective(SweepSensitivity.ObjectiveEnum.SHARPE)
        .rowsAnalysed(marginals.isEmpty() ? 0 : 24)
        .marginals(marginals)
        .heatmaps(heatmaps)
        .heatmapsTruncated(dropped);
  }
}
