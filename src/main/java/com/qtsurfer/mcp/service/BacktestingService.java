package com.qtsurfer.mcp.service;

import com.qtsurfer.api.client.model.BacktestList;
import com.qtsurfer.api.client.model.SweepGroupValidation;
import com.qtsurfer.api.client.model.LivePaper;
import com.qtsurfer.api.sdk.BacktestHistoryQuery;
import com.qtsurfer.api.client.model.ExchangeListingPage;
import com.qtsurfer.api.sdk.MarketListingsQuery;
import com.qtsurfer.api.client.model.Collection;
import com.qtsurfer.api.client.model.CollectionCreateRequest;
import com.qtsurfer.api.client.model.CollectionUpdateRequest;
import com.qtsurfer.api.client.model.DatasetImportRequest;
import com.qtsurfer.api.client.model.PoolDetail;

import com.qtsurfer.api.client.model.Exchange;
import com.qtsurfer.api.client.model.ExecuteSweepAccepted;
import com.qtsurfer.api.client.model.ExecuteSweepGroupAccepted;
import com.qtsurfer.api.client.model.ExecuteSweepGroupResult;
import com.qtsurfer.api.client.model.ExecuteSweepResult;
import com.qtsurfer.api.client.model.InstrumentDetail;
import com.qtsurfer.api.client.model.StrategySummary;
import com.qtsurfer.api.client.model.StrategyState;
import com.qtsurfer.api.client.model.Account;
import com.qtsurfer.api.client.model.PlanList;
import com.qtsurfer.api.client.model.SweepValidation;
import com.qtsurfer.api.client.model.AccountUsage;
import com.qtsurfer.api.client.model.LiveListResponse;
import com.qtsurfer.api.client.model.AttachLiveSourceRequest;
import com.qtsurfer.api.client.model.LiveAttachmentAccepted;
import com.qtsurfer.api.client.model.LiveParamsUpdateResult;
import com.qtsurfer.api.client.model.LiveCommandResult;
import com.qtsurfer.api.client.model.LiveRun;
import com.qtsurfer.api.client.model.LiveRunCompact;
import com.qtsurfer.api.client.model.LiveRunDetail;
import com.qtsurfer.api.client.model.LiveRunWithStream;
import com.qtsurfer.api.client.model.SignalDeliveryPage;
import com.qtsurfer.api.client.model.LiveInstrumentPage;
import com.qtsurfer.api.client.model.LiveTradePage;
import com.qtsurfer.api.client.model.LiveSignalPage;
import com.qtsurfer.api.sdk.LiveSignalsQuery;
import com.qtsurfer.api.sdk.LiveRunSnapshot;
import com.qtsurfer.api.client.model.LiveStreamRevoked;
import com.qtsurfer.api.client.model.LiveStreamUrl;
import com.qtsurfer.api.client.model.DataSourceType;
import com.qtsurfer.api.client.model.PublicLiveListResponse;
import com.qtsurfer.api.client.model.StartLiveRequest;
import com.qtsurfer.api.client.model.UpdateLiveRequest;
import com.qtsurfer.api.client.model.SendLiveCommandRequest;
import com.qtsurfer.api.client.model.SweepSensitivity;
import com.qtsurfer.api.sdk.SweepGroupRank;
import com.qtsurfer.api.sdk.SweepGroupRequest;
import com.qtsurfer.api.sdk.SweepObjective;
import com.qtsurfer.api.sdk.ValidationOutcome;
import com.qtsurfer.api.sdk.SweepRequest;
import com.qtsurfer.api.sdk.BacktestRequest;
import com.qtsurfer.api.sdk.BoundedEquityCurve;
import com.qtsurfer.mcp.model.JobStatus;
import com.qtsurfer.mcp.model.JobSummary;
import com.qtsurfer.mcp.model.DatasetSummary;
import com.qtsurfer.mcp.model.DatasetUploadResult;
import com.qtsurfer.mcp.model.DatasetUploadStatus;
import com.qtsurfer.mcp.model.DatasetImportResult;
import com.qtsurfer.mcp.model.DatasetImportStatus;
import com.qtsurfer.mcp.model.StrategyCompilation;
import com.qtsurfer.mcp.model.MarketDataDownload;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Domain interface for the QTSurfer capabilities exposed as MCP tools.
 *
 * <p>Implementations:
 * <ul>
 *   <li>{@link SdkBacktestingService} — delegates to {@code qtsurfer-sdk-java}.
 *   <li>{@link BacktestingServiceStub} — in-memory stub for local dev and tests.
 * </ul>
 *
 * <p>Backtests and sweeps differ in how far they can be followed from a fresh process.
 * A backtest result is addressable on the platform by exchange plus job id, so
 * {@link #getJobStatus} can answer for a run this process did not start. A sweep is only
 * reachable through the handle its submission returned, so the sweep read, cancel and
 * sensitivity calls answer for this session's sweeps and nothing else. A sweep group is read
 * the same way: through the handle its submission returned.
 */
public interface BacktestingService {

  /** Compile source and return the registered strategy plus its declared tuning properties. */
  StrategyCompilation compileStrategy(String strategyCode);

  /** List datasets owned by the authenticated caller. */
  List<DatasetSummary> listDatasets(boolean includeDeleted);

  default List<DatasetSummary> listDatasets() { return listDatasets(false); }

  /** List caller-owned datasets for one collection, the root, or all collections. */
  List<DatasetSummary> listDatasets(boolean includeDeleted, String collectionId);

  /** Create an empty collection. */
  Collection createCollection(CollectionCreateRequest request);

  /** List dataset collections. */
  List<Collection> listCollections();

  /** Get one dataset collection. */
  Collection getCollection(String collectionId);

  /** Rename a collection or update its description. */
  Collection updateCollection(String collectionId, CollectionUpdateRequest request);

  /** Delete the folder and keep its datasets at the root. */
  void deleteCollection(String collectionId);

  /** Move one dataset or return it to the root when the collection ID is null. */
  DatasetSummary moveDataset(String datasetId, String collectionId);

  /** Read one dataset owned by the authenticated caller. */
  Optional<DatasetSummary> getDataset(String datasetId);

  /** Delete one caller-owned dataset. */
  void deleteDataset(String datasetId);

  /** Create or version a dataset, upload a guarded file, and request asynchronous ingest. */
  DatasetUploadResult uploadDataset(String datasetId, String name, String instrument, String filePath);

  /** Read a dataset upload's ingest status. */
  Optional<DatasetUploadStatus> getDatasetUpload(String datasetId, String uploadId);

  /** Retry finalization after an upload that succeeded before the MCP call failed. */
  String finalizeDatasetUpload(String datasetId, String uploadId);

  /** Start an external DEX-history import. */
  DatasetImportResult importDataset(String name, String instrument, String from, String to,
      String network, String protocol, String version, String contract);

  /** Start a typed CEX or DEX history import with an optional plan-limited cadence. */
  DatasetImportResult importDataset(DatasetImportRequest request);

  /** Read one external import's fetch and ingest state. */
  Optional<DatasetImportStatus> getDatasetImport(String datasetId, String importId);

  /** List available exchanges on the platform. */
  List<Exchange> listExchanges();

  /** Read exchange listing events across one page. */
  default ExchangeListingPage getExchangeListings(String exchangeId, MarketListingsQuery query) {
    throw new UnsupportedOperationException("Exchange listings are unavailable");
  }

  /**
   * List instruments available on the given exchange, including data availability.
   *
   * @param exchangeId exchange identifier (e.g. {@code "binance"})
   */
  default List<InstrumentDetail> listInstruments(String exchangeId) {
    return listInstruments(exchangeId, null);
  }

  /** List instruments, optionally restricted to one platform market segment. */
  List<InstrumentDetail> listInstruments(String exchangeId, String segment);

  /** List ranked DEX pools, optionally selecting a protocol from the venue's segments. */
  List<PoolDetail> listPools(String exchangeId, String segment);

  /** Stream one hourly ticker segment to a guarded local output file. */
  MarketDataDownload downloadTickers(
      String exchangeId, String base, String quote, String hour, String format,
      String outputPath, boolean overwrite);

  /** Stream one hourly kline segment to a guarded local output file. */
  MarketDataDownload downloadKlines(
      String exchangeId, String base, String quote, String hour, String format,
      String outputPath, boolean overwrite);

  /**
   * Compile and submit a backtest job. Returns the server-assigned job ID.
   *
   * @param request complete SDK request, including exactly one instrument or dataset source
   * @throws IllegalArgumentException on invalid input
   * @throws RuntimeException on backend error
   */
  String submitBacktest(BacktestRequest request);

  /** Submit a normal exchange-instrument backtest for compatibility with existing callers. */
  default String submitBacktest(
      String strategyCode, String exchangeId, String instrument, String from, String to) {
    return submitBacktest(BacktestRequest.builder().strategy(strategyCode).exchangeId(exchangeId)
        .instrument(instrument).from(from).to(to).build());
  }

  /**
   * The cadence a backtest submitted in this session reads, as the platform reported it when it
   * prepared the data: the one the request named or, when it named none, the default of the
   * account's plan (the dataset's own cadence for a dataset). Session-scoped, like
   * {@link #cancelBacktest}: the cadence lives on the handle the submission returned.
   *
   * <p>The default reports none, so a library consumer's own implementation keeps compiling.
   *
   * @param jobId execution identifier returned by {@link #submitBacktest(BacktestRequest)}
   * @return empty when the job is unknown to this session or the platform reported no cadence
   */
  default Optional<String> getBacktestCadence(String jobId) {
    return Optional.empty();
  }

  /**
   * Current status of a backtest job.
   *
   * <p>Jobs submitted in this session are answered from local state. Any other job id is
   * looked up on the platform, which addresses a result by exchange as well as job — so only
   * those need {@code exchangeId}, and it is unused for the rest.
   *
   * @param jobId      execution identifier
   * @param exchangeId exchange the run was submitted against; may be {@code null} for a job
   *                   this session submitted, required for any other
   * @return empty when the job is unknown to this session and no {@code exchangeId} was given,
   *         or when the platform does not recognise the pair
   */
  Optional<JobSummary> getJobStatus(String jobId, String exchangeId);

  /**
   * {@link #getJobStatus(String, String)} for a run of the given data type. The platform
   * addresses a result by exchange, type and job, so a kline run read off the platform needs its
   * type; a job submitted in this session is answered from local state and the type is unused.
   * The default ignores the type, which is right for an implementation that holds no platform
   * state of its own.
   *
   * @param type {@link DataSourceType#TICKER} or {@link DataSourceType#KLINE}, as the run was submitted
   */
  default Optional<JobSummary> getJobStatus(String jobId, String exchangeId, DataSourceType type) {
    return getJobStatus(jobId, exchangeId);
  }

  /**
   * Ask the platform to stop a backtest submitted in this session.
   *
   * <p>Session-scoped, like {@link #cancelSweep}: the SDK's cancel hook lives on the
   * {@code Backtest} handle submission returned, so a job id from elsewhere has no handle to
   * cancel through, regardless of whether {@link #getJobStatus} can read it off the platform.
   *
   * @param jobId execution identifier
   * @return {@code true} if the call stopped a job that was still running, {@code false} if the
   *         job is unknown to this session or had already reached a terminal state
   */
  boolean cancelBacktest(String jobId);

  /**
   * Jobs submitted in this session, optionally filtered by status.
   *
   * <p>Session-scoped by construction: the API exposes no operation that lists a caller's
   * jobs, so there is nothing to fall back to for jobs submitted elsewhere.
   *
   * @param status {@code null} returns all jobs
   */
  List<JobSummary> listJobs(JobStatus status);

  /**
   * Compile the strategy, prepare the dataset and submit a parameter sweep. Blocks until the
   * platform accepts the sweep, because the sweep id does not exist before then.
   *
   * @param request the grid, the instrument and the window
   * @return the platform's acceptance: sweep id, grid size, effective seed, and whether this
   *         submission enqueued anything
   * @throws IllegalArgumentException on invalid input
   * @throws RuntimeException on backend error
   */
  ExecuteSweepAccepted submitSweep(SweepRequest request);

  /** Validate a sweep's grid and offsets without submitting it. */
  default SweepValidation validateSweep(SweepRequest request) {
    throw new UnsupportedOperationException("Sweep validation is unavailable");
  }

  /** Read the platform's public plan limits. */
  default PlanList getPlans() {
    throw new UnsupportedOperationException("Plan listing is unavailable");
  }

  /**
   * The cadence every trial of a sweep submitted in this session reads, as the platform reported
   * it when it prepared the data: the one the request named or, when it named none, the default of
   * the account's plan (the dataset's own cadence for a dataset). Session-scoped, like
   * {@link #cancelSweep}.
   *
   * <p>The default reports none, so a library consumer's own implementation keeps compiling.
   *
   * @param sweepId sweep identifier returned by {@link #submitSweep(SweepRequest)}
   * @return empty when the sweep is unknown to this session or the platform reported no cadence
   */
  default Optional<String> getSweepCadence(String sweepId) {
    return Optional.empty();
  }

  /**
   * Re-read the leaderboard of a sweep submitted in this session, in the platform's default
   * view. Readable while the sweep is still running, where it carries the rows finished so far.
   *
   * @param sweepId sweep identifier
   * @return empty when the sweep is unknown to this session
   */
  Optional<ExecuteSweepResult> getSweepStatus(String sweepId);

  /** Read retained execution history for the authenticated account. */
  default BacktestList getBacktests(BacktestHistoryQuery query) {
    throw new UnsupportedOperationException("Backtest history is unavailable");
  }

  /** Return a paper run's current account snapshot. */
  default LivePaper getLiveRunPaper(String runId) {
    throw new UnsupportedOperationException("Paper snapshots are unavailable");
  }

  /** Read the leaderboard using an optional attach offset and composite rank. */
  default Optional<ExecuteSweepResult> getSweepStatus(String sweepId, String offset, String rank) {
    return offset == null ? getSweepStatus(sweepId) : getSweepStatus(sweepId, offset);
  }

  /** Read the leaderboard at a selected attach offset. */
  default Optional<ExecuteSweepResult> getSweepStatus(String sweepId, String offset) {
    return getSweepStatus(sweepId);
  }

  /**
   * Read one retained sweep-run curve through the SDK's normalized, bounded façade.
   *
   * <p>Session-scoped: the sweep handle preserves the request and exchange provenance required
   * by the API. The returned curve never exposes generated API response models.
   *
   * @param sweepId sweep identifier
   * @param runIx trial index in the sweep
   * @param maxResample optional requested point ceiling; {@code null} uses the SDK default
   * @return the normalized bounded curve, or empty when the sweep is unknown to this session
   * @throws IllegalArgumentException if {@code maxResample} is outside the SDK safety bound
   */
  Optional<BoundedEquityCurve> getSweepRunEquityCurve(
      String sweepId, int runIx, Integer maxResample);

  /**
   * Ask the platform to stop a sweep submitted in this session between parameter vectors.
   * Rows already finished stay readable.
   *
   * @param sweepId sweep identifier
   * @return {@code true} if the call stopped a sweep that was still running, {@code false} if
   *         the sweep is unknown to this session or had already stopped
   */
  boolean cancelSweep(String sweepId);

  /**
   * Read how the objective responds to each swept axis for a sweep submitted in this session.
   *
   * @param sweepId   sweep identifier
   * @param objective metric to aggregate; {@code null} uses the objective the sweep was
   *                  submitted with
   * @return empty when the sweep is unknown to this session
   */
  Optional<SweepSensitivity> getSweepSensitivity(String sweepId, SweepObjective objective);

  /** Read sensitivity at a selected attach offset. */
  default Optional<SweepSensitivity> getSweepSensitivity(String sweepId, SweepObjective objective, String offset) {
    return getSweepSensitivity(sweepId, objective);
  }

  // ---- sweep groups ----------------------------------------------------------

  /** Check resolved datasets, grid and offsets without submitting the group. */
  default SweepGroupValidation validateSweepGroup(SweepGroupRequest request) {
    throw new UnsupportedOperationException("Sweep group validation is unavailable");
  }


  /**
   * Compile the strategy and submit one parameter sweep over several of the caller's own
   * datasets, named as a collection (less some of its datasets) or as a list. Blocks until the
   * platform accepts the group, because the group id does not exist before then. The platform
   * prepares each dataset itself over the whole span of its current version, so the request has
   * no instrument and no window.
   *
   * <p>The default throws, so a library consumer's own implementation keeps compiling.
   *
   * @param request the datasets and the grid
   * @return the platform's acceptance: group id, the datasets it froze, the grid size, the total
   *         runs, the effective seed, and whether this submission created anything
   * @throws IllegalArgumentException on invalid input
   * @throws RuntimeException on backend error
   */
  default ExecuteSweepGroupAccepted submitSweepGroup(SweepGroupRequest request) {
    throw new UnsupportedOperationException("Sweep groups are unavailable");
  }

  /**
   * Re-read the leaderboard of a sweep group submitted in this session, in the platform's
   * default order. Readable while the group is still running, where the leaderboard counts only
   * the datasets whose sweep has ended.
   *
   * @param groupId group identifier
   * @return empty when the group is unknown to this session
   */
  default Optional<ExecuteSweepGroupResult> getSweepGroupStatus(String groupId) {
    return getSweepGroupStatus(groupId, null);
  }

  /**
   * Re-read the leaderboard of a sweep group submitted in this session in a chosen order. The
   * order is a property of the read, not of the run: nothing runs again.
   *
   * @param groupId group identifier
   * @param rank    order of the leaderboard; {@code null} takes the platform default
   *                ({@link SweepGroupRank#WIN_RATE})
   * @return empty when the group is unknown to this session
   */
  default Optional<ExecuteSweepGroupResult> getSweepGroupStatus(String groupId, SweepGroupRank rank) {
    throw new UnsupportedOperationException("Sweep groups are unavailable");
  }

  /**
   * Re-read the group's leaderboard with composite ranking and an optional selected offset.
   *
   * @param groupId group identifier
   * @param rank comma-separated rank metrics, or null for platform default
   * @param offset attach point to select, or null for the full group
   * @return empty when the group is unknown to this session
   */
  default Optional<ExecuteSweepGroupResult> getSweepGroupStatus(String groupId, String rank, String offset) {
    return getSweepGroupStatus(groupId, null);
  }

  /**
   * Ask the platform to stop a sweep group submitted in this session, together with the sweep of
   * every dataset in it. The platform reports the group as cancelled at once; the datasets that
   * had already finished stay in the leaderboard.
   *
   * @param groupId group identifier
   * @return {@code true} if the call stopped a group that was still running, {@code false} if
   *         the group is unknown to this session or had already ended
   */
  default boolean cancelSweepGroup(String groupId) {
    throw new UnsupportedOperationException("Sweep groups are unavailable");
  }

  // ---- strategies ------------------------------------------------------------

  /** Request validation of a registered strategy or return its already-known state. */
  ValidationOutcome validateStrategy(String strategyId);

  /** Read the current detailed state of a registered strategy. */
  Optional<StrategyState> getStrategy(String strategyId);

  /**
   * List every strategy registered under the account behind this session's API key, most
   * recently compiled first. Unlike jobs and sweeps this is account-scoped, not session-scoped:
   * it answers for strategies compiled through any client, not just this session's calls.
   *
   * <p>Deliberately cheaper than reading each strategy individually: every entry carries the
   * same {@code compiledAt} / {@code requiredSources} provenance a full strategy state would,
   * but not validation state, so listing stays cheap no matter how many strategies exist.
   *
   * @return the caller's registered strategies; empty when the account has none, never an error
   */
  List<StrategySummary> listStrategies(boolean includeDeleted);

  default List<StrategySummary> listStrategies() { return listStrategies(false); }

  /**
   * Release a registered strategy. Not undone by recompiling the same source afterward — that
   * registers a brand-new strategy under a new id, it does not "undelete" this one. Backtests
   * already run against this strategy are completely unaffected.
   *
   * @param strategyId id of a registered strategy
   * @throws IllegalArgumentException on invalid input
   * @throws RuntimeException if the platform has no such strategy for this caller, or on backend
   *         error
   */
  void deleteStrategy(String strategyId);

  /**
   * Fetch the exact source last registered for a strategy id — the same text originally
   * compiled, whitespace and comments included.
   *
   * @param strategyId id of a registered strategy
   * @return the raw strategy source last registered for this id
   * @throws IllegalArgumentException on invalid input
   * @throws RuntimeException if the platform has no such strategy for this caller, or on backend
   *         error
   */
  String getStrategyCode(String strategyId);

  Account getAccount();

  AccountUsage getAccountUsage();

  LiveRunWithStream startLive(String strategyId, StartLiveRequest request);

  /** Attach a source to a live run and return its asynchronous acceptance. */
  LiveAttachmentAccepted attachLiveSource(String runId, AttachLiveSourceRequest request);

  /** Detach a source from a live run and return its asynchronous acceptance. */
  LiveAttachmentAccepted detachLiveSource(String runId, String attachmentId);

  LiveRunWithStream getLive(String strategyId);

  LiveRunDetail getLiveRun(String runId);

  /** Read live-run details conditionally using an ETag from an earlier read. */
  default LiveRunSnapshot getLiveRun(String runId, String ifNoneMatch) {
    return new LiveRunSnapshot(false, null, getLiveRun(runId));
  }

  /** Read one page of subscription deliveries for a live run. */
  SignalDeliveryPage getLiveRunDeliveries(String runId, String status, String cursor, Integer limit);

  /** Read one page of instruments a run is or has been reading. */
  LiveInstrumentPage getLiveRunInstruments(String runId, String cursor, Integer limit);

  /** Read one page of closed trades from a paper run. */
  LiveTradePage getLiveRunTrades(
      String runId, String instrument, String instrumentId, String cursor, Integer limit);

  LiveRun stopLive(String strategyId);

  LiveStreamUrl rotateLiveStream(String runId);

  LiveStreamRevoked revokeLiveStream(String runId);

  LiveListResponse listLive(String cursor, Integer limit);

  PublicLiveListResponse listPublicLive(String cursor, Integer limit);

  LiveRunCompact updateLive(String runId, UpdateLiveRequest request);

  LiveParamsUpdateResult updateLiveParams(String runId, Map<String, Object> params);

  LiveCommandResult sendLiveCommand(String runId, SendLiveCommandRequest request);

  LiveSignalPage getLiveSignals(String runId, Long sinceMs, String instrument,
      String cursor, Integer limit);

  /** Read retained signals with a type filter, including system detach records. */
  default LiveSignalPage getLiveSignals(String runId, Long sinceMs, String instrument,
      String cursor, Integer limit, String type) {
    return getLiveSignals(runId, sinceMs, instrument, cursor, limit);
  }

  /** Read retained signals using the full set of REST query filters. */
  default LiveSignalPage getLiveSignals(String runId, LiveSignalsQuery query) {
    return getLiveSignals(runId, query.sinceMs(), query.instrument(), query.cursor(), query.limit(), query.type());
  }
}
