package com.qtsurfer.mcp;

import com.qtsurfer.api.client.model.CollectionCreateRequest;
import com.qtsurfer.api.client.model.SweepGroupVector;
import com.qtsurfer.api.sdk.BacktestRequest;
import com.qtsurfer.api.sdk.ParamAxis;
import com.qtsurfer.api.sdk.SweepGroupRank;
import com.qtsurfer.api.sdk.SweepGroupRequest;
import com.qtsurfer.api.sdk.SweepObjective;
import com.qtsurfer.api.sdk.SweepRequest;
import com.qtsurfer.mcp.model.JobStatus;
import com.qtsurfer.mcp.service.BacktestingServiceStub;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BacktestingServiceStubTest {

  BacktestingServiceStub stub;

  @BeforeEach
  void setUp() { stub = new BacktestingServiceStub(); }

  // ---- listExchanges ------------------------------------------------------

  @Test
  void listExchangesReturnsNonEmptyList() {
    assertThat(stub.listExchanges()).isNotEmpty();
  }

  @Test
  void listExchangesIncludesBinance() {
    var ids = stub.listExchanges().stream().map(e -> e.getId()).toList();
    assertThat(ids).contains("binance");
  }

  @Test
  void listExchangesAllHaveNames() {
    stub.listExchanges().forEach(e ->
        assertThat(e.getName()).as("name for %s", e.getId()).isNotBlank());
  }

  // ---- listInstruments ----------------------------------------------------

  @Test
  void listInstrumentsReturnsNonEmptyForBinance() {
    assertThat(stub.listInstruments("binance")).isNotEmpty();
  }

  @Test
  void listInstrumentsReturnsDifferentSetForFutures() {
    var spot = stub.listInstruments("binance").stream().map(i -> i.getId()).toList();
    var perp = stub.listInstruments("binancefutures").stream().map(i -> i.getId()).toList();
    assertThat(spot).doesNotContainAnyElementsOf(perp);
  }

  @Test
  void listInstrumentsAllHaveBaseAndQuote() {
    stub.listInstruments("binance").forEach(i -> {
      assertThat(i.getBase()).as("base for %s", i.getId()).isNotBlank();
      assertThat(i.getQuote()).as("quote for %s", i.getId()).isNotBlank();
    });
  }

  // ---- submitBacktest -----------------------------------------------------

  @Test
  void submitBacktestReturnsJobId() {
    assertThat(stub.submitBacktest("// code", "binance", "BTC/USDT", "2024-01-01", "2024-03-31"))
        .startsWith("bt-");
  }

  @Test
  void aBacktestReportsOnlyTheCadenceItNamed() {
    String named = stub.submitBacktest(BacktestRequest.builder().strategy("// code")
        .exchangeId("binance").instrument("BTC/USDT").from("2024-01-01").to("2024-03-31")
        .cadence("15m").build());
    String unnamed = stub.submitBacktest("// code", "binance", "BTC/USDT", "2024-01-01", "2024-03-31");

    assertThat(stub.getBacktestCadence(named)).contains("15m");
    assertThat(stub.getBacktestCadence(unnamed)).as("the stub has no plan default").isEmpty();
    assertThat(stub.getBacktestCadence("bt-unknown")).isEmpty();
  }

  @Test
  void submitBacktestRejectsBlankStrategy() {
    assertThatThrownBy(() -> stub.submitBacktest("", "binance", "BTC/USDT", "2024-01-01", "2024-03-31"))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("strategyCode");
  }

  @Test
  void getJobStatusReturnsExecutingAfterSubmit() {
    String jobId = stub.submitBacktest("// code", "binance", "ETH/USDT", "2024-01-01", "2024-01-31");
    var summary = stub.getJobStatus(jobId, null);
    assertThat(summary).isPresent();
    assertThat(summary.get().status()).isEqualTo(JobStatus.EXECUTING);
    assertThat(summary.get().instrument()).isEqualTo("ETH/USDT");
    assertThat(summary.get().exchangeId()).isEqualTo("binance");
  }

  @Test
  void getJobStatusReturnsEmptyForUnknownId() {
    assertThat(stub.getJobStatus("bt-unknown", null)).isEmpty();
  }

  // ---- cancelBacktest -------------------------------------------------------

  @Test
  void cancelBacktestIsIdempotentAfterTheFirstCall() {
    String jobId = stub.submitBacktest("// c", "binance", "BTC/USDT", "2024-01-01", "2024-01-31");
    assertThat(stub.cancelBacktest(jobId)).isTrue();
    assertThat(stub.cancelBacktest(jobId)).isFalse();
    assertThat(stub.getJobStatus(jobId, null).get().status()).isEqualTo(JobStatus.CANCELED);
  }

  @Test
  void cancelBacktestReturnsFalseForAnUnknownJob() {
    assertThat(stub.cancelBacktest("bt-unknown")).isFalse();
  }

  @Test
  void listJobsReturnsAll() {
    stub.submitBacktest("// c", "binance", "BTC/USDT", "2024-01-01", "2024-01-31");
    stub.submitBacktest("// c", "binance", "ETH/USDT", "2024-01-01", "2024-01-31");
    assertThat(stub.listJobs(null)).hasSize(2);
  }

  @Test
  void listJobsFiltersCorrectly() {
    stub.submitBacktest("// c", "binance", "BTC/USDT", "2024-01-01", "2024-01-31");
    assertThat(stub.listJobs(JobStatus.EXECUTING)).hasSize(1);
    assertThat(stub.listJobs(JobStatus.COMPLETED)).isEmpty();
  }

  // ---- strategies ----------------------------------------------------------

  @Test
  void listStrategiesEmptyInitially() {
    assertThat(stub.listStrategies()).isEmpty();
  }

  @Test
  void submitBacktestRegistersAStrategy() {
    stub.submitBacktest("// code", "binance", "BTC/USDT", "2024-01-01", "2024-01-31");
    assertThat(stub.listStrategies()).hasSize(1);
    assertThat(stub.listStrategies().get(0).getStrategyId()).startsWith("st-");
  }

  @Test
  void getStrategyCodeReturnsTheSourceLastRegistered() {
    stub.submitBacktest("// marker", "binance", "BTC/USDT", "2024-01-01", "2024-01-31");
    String strategyId = stub.listStrategies().get(0).getStrategyId();
    assertThat(stub.getStrategyCode(strategyId)).isEqualTo("// marker");
  }

  @Test
  void getStrategyCodeThrowsForAnUnknownId() {
    assertThatThrownBy(() -> stub.getStrategyCode("st-unknown"))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("st-unknown");
  }

  @Test
  void deleteStrategyRemovesItFromTheList() {
    stub.submitBacktest("// code", "binance", "BTC/USDT", "2024-01-01", "2024-01-31");
    String strategyId = stub.listStrategies().get(0).getStrategyId();
    stub.deleteStrategy(strategyId);
    assertThat(stub.listStrategies()).isEmpty();
  }

  @Test
  void deleteStrategyThrowsForAnUnknownId() {
    assertThatThrownBy(() -> stub.deleteStrategy("st-unknown"))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("st-unknown");
  }

  // ---- sweeps -------------------------------------------------------------

  private static SweepRequest sweepRequest(int folds) {
    SweepRequest.Builder builder = SweepRequest.builder()
        .strategy("// code").exchangeId("binance").instrument("BTC/USDT")
        .from("2024-01-01").to("2024-03-31")
        .param("rsiPeriod", ParamAxis.range(1, 40, 1));
    if (folds > 0) builder.walkForward(folds);
    return builder.build();
  }

  @Test
  void submitSweepReportsTheGridSize() {
    var accepted = stub.submitSweep(sweepRequest(0));
    assertThat(accepted.getSweepId()).startsWith("sw-");
    assertThat(accepted.getTotalRuns()).isEqualTo(40);
    assertThat(accepted.getWalkForward()).isNull();
  }

  @Test
  void aSweepReportsOnlyTheCadenceItNamed() {
    String named = stub.submitSweep(SweepRequest.builder()
        .strategy("// code").exchangeId("binance").instrument("BTC/USDT")
        .from("2024-01-01").to("2024-03-31")
        .param("rsiPeriod", ParamAxis.range(1, 40, 1)).cadence("1h").build()).getSweepId();
    String unnamed = stub.submitSweep(sweepRequest(0)).getSweepId();

    assertThat(stub.getSweepCadence(named)).contains("1h");
    assertThat(stub.getSweepCadence(unnamed)).as("the stub has no plan default").isEmpty();
    assertThat(stub.getSweepCadence("sw-unknown")).isEmpty();
  }

  @Test
  void submitSweepWithFoldsAnnouncesWalkForward() {
    var accepted = stub.submitSweep(sweepRequest(3));
    assertThat(accepted.getWalkForward()).isNotNull();
    assertThat(accepted.getWalkForward().getFolds()).isEqualTo(3);
    assertThat(accepted.getTotalRuns()).isEqualTo(120);
  }

  @Test
  void sweepLeaderboardIsTruncatedAndSaysHowManyRowsExist() {
    String sweepId = stub.submitSweep(sweepRequest(0)).getSweepId();
    var result = stub.getSweepStatus(sweepId).orElseThrow();
    assertThat(result.getLeaderboard()).hasSize(25);
    assertThat(result.getLeaderboardSize()).isEqualTo(40);
    assertThat(result.getTruncated()).isTrue();
  }

  @Test
  void walkForwardSweepAnswersOneRowPerFold() {
    String sweepId = stub.submitSweep(sweepRequest(3)).getSweepId();
    var result = stub.getSweepStatus(sweepId).orElseThrow();
    assertThat(result.getLeaderboard()).hasSize(3);
    assertThat(result.getWalkForward()).isNotNull();
    assertThat(result.getLeaderboard().get(2).getRunIx()).isEqualTo(2);
    assertThat(result.getLeaderboard().get(0).getPlateauScore()).isNull();
  }

  @Test
  void cancelSweepIsIdempotentAfterTheFirstCall() {
    String sweepId = stub.submitSweep(sweepRequest(0)).getSweepId();
    assertThat(stub.cancelSweep(sweepId)).isTrue();
    assertThat(stub.cancelSweep(sweepId)).isFalse();
  }

  @Test
  void cancelSweepReturnsFalseForAnUnknownSweep() {
    assertThat(stub.cancelSweep("sw-unknown")).isFalse();
  }

  @Test
  void sweepSensitivityHonoursTheRequestedObjective() {
    String sweepId = stub.submitSweep(sweepRequest(0)).getSweepId();
    var sensitivity = stub.getSweepSensitivity(sweepId, SweepObjective.SORTINO).orElseThrow();
    assertThat(sensitivity.getObjective().getValue()).isEqualTo("sortino");
    assertThat(sensitivity.getMarginals()).hasSize(1);
  }

  @Test
  void sweepReadsAreEmptyForAnUnknownSweep() {
    assertThat(stub.getSweepStatus("sw-unknown")).isEmpty();
    assertThat(stub.getSweepSensitivity("sw-unknown", null)).isEmpty();
  }

  // ---- sweep groups -------------------------------------------------------

  private static SweepGroupRequest groupRequest(String... datasetIds) {
    return SweepGroupRequest.builder()
        .strategy("// code").datasetIds(List.of(datasetIds))
        .param("rsiPeriod", ParamAxis.range(1, 40, 1))
        .build();
  }

  @Test
  void submitSweepGroupFreezesTheDatasetsAndMultipliesTheGrid() {
    var accepted = stub.submitSweepGroup(groupRequest("ds_b", "ds_a", "ds_c"));
    assertThat(accepted.getGroupId()).startsWith("sg-");
    assertThat(accepted.getQueued()).isTrue();
    assertThat(accepted.getDatasets()).extracting(dataset -> dataset.getDatasetId())
        .containsExactly("ds_a", "ds_b", "ds_c");
    assertThat(accepted.getGridSize()).isEqualTo(40);
    assertThat(accepted.getTotalRuns()).isEqualTo(120);
    assertThat(accepted.getSeed()).isEqualTo(42L);
  }

  @Test
  void submitSweepGroupRefusesAnUnknownCollectionAndAGroupOfFewerThanTwoDatasets() {
    assertThatThrownBy(() -> stub.submitSweepGroup(SweepGroupRequest.builder().strategy("// code")
        .collectionId("dc-unknown").param("rsiPeriod", ParamAxis.range(1, 4, 1)).build()))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("dc-unknown");

    String collectionId = stub.createCollection(new CollectionCreateRequest().name("Solo")).getCollectionId();
    assertThatThrownBy(() -> stub.submitSweepGroup(SweepGroupRequest.builder().strategy("// code")
        .collectionId(collectionId).param("rsiPeriod", ParamAxis.range(1, 4, 1)).build()))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("at least two datasets");
  }

  @Test
  void sweepGroupLeaderboardIsCappedAndCarriesTheAbsentFigures() {
    String groupId = stub.submitSweepGroup(groupRequest("ds_a", "ds_b")).getGroupId();
    var result = stub.getSweepGroupStatus(groupId).orElseThrow();

    assertThat(result.getStatus().getValue()).isEqualTo("COMPLETED");
    assertThat(result.getRank().getValue()).isEqualTo("winRate");
    assertThat(result.getLeaderboard()).hasSize(25);
    assertThat(result.getLeaderboardSize()).isEqualTo(40);
    assertThat(result.getTruncated()).isTrue();
    assertThat(result.getProgress().getRunsDone()).isEqualTo(80L);

    SweepGroupVector neverLost = result.getLeaderboard().get(0);
    assertThat(neverLost.getEntries()).isEqualTo(2);
    assertThat(neverLost.getWinRate()).isEqualTo(1.0);
    assertThat(neverLost.getProfitRatio()).as("no entry lost").isNull();

    SweepGroupVector noEntries = result.getLeaderboard().get(24);
    assertThat(noEntries.getEntries()).isZero();
    assertThat(noEntries.getWinRate()).isNull();
    assertThat(noEntries.getProfitRatio()).isNull();
    assertThat(noEntries.getByDataset()).allSatisfy(cell -> assertThat(cell.getEntered()).isFalse());
  }

  @Test
  void sweepGroupCanBeReadInAnotherOrderAndCancelledOnce() {
    String groupId = stub.submitSweepGroup(groupRequest("ds_a", "ds_b")).getGroupId();

    assertThat(stub.getSweepGroupStatus(groupId, SweepGroupRank.TOTAL).orElseThrow().getRank().getValue())
        .isEqualTo("total");
    assertThat(stub.cancelSweepGroup(groupId)).isTrue();
    assertThat(stub.cancelSweepGroup(groupId)).isFalse();
    assertThat(stub.getSweepGroupStatus(groupId).orElseThrow().getStatus().getValue()).isEqualTo("CANCELLED");
  }

  @Test
  void sweepGroupReadsAreEmptyForAnUnknownGroup() {
    assertThat(stub.getSweepGroupStatus("sg-unknown")).isEmpty();
    assertThat(stub.cancelSweepGroup("sg-unknown")).isFalse();
  }
}
