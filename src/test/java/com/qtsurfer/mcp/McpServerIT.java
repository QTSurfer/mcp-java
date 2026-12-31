package com.qtsurfer.mcp;

import io.modelcontextprotocol.spec.McpSchema.Tool;
import com.qtsurfer.mcp.service.BacktestingServiceStub;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration test: verifies the McpServerRunner wires the expected tools into
 * McpSyncServer. Uses null I/O streams so no real stdio is consumed.
 */
class McpServerIT {

  McpServerRunner runner;

  @BeforeEach
  void setUp() {
    runner = new McpServerRunner(
        new java.io.ByteArrayInputStream(new byte[0]),
        java.io.OutputStream.nullOutputStream(),
        new BacktestingServiceStub(),
        "stub");
  }

  @AfterEach
  void tearDown() { runner.close(); }

  @Test
  void serverInfoIsCorrect() {
    var info = runner.getServer().getServerInfo();
    assertThat(info.name()).isEqualTo(McpServerRunner.SERVER_NAME);
    assertThat(info.version()).isEqualTo(McpServerRunner.SERVER_VERSION);
  }

  @Test
  void registersExactlySixtyFourTools() {
    assertThat(runner.getServer().listTools()).hasSize(64);
  }

  @Test
  void allExpectedToolsPresent() {
    List<String> names = runner.getServer().listTools().stream().map(Tool::name).toList();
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
  void toolsCapabilityEnabled() {
    assertThat(runner.getServer().getServerCapabilities().tools()).isNotNull();
  }

  @Test
  void allToolsHaveDescriptions() {
    runner.getServer().listTools().forEach(t ->
        assertThat(t.description()).as("tool %s", t.name()).isNotBlank());
  }
}
