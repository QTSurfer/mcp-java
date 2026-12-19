package com.qtsurfer.mcp;

import io.modelcontextprotocol.json.McpJsonDefaults;
import io.modelcontextprotocol.json.McpJsonMapper;
import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.McpSyncServer;
import io.modelcontextprotocol.server.transport.StdioServerTransportProvider;
import io.modelcontextprotocol.spec.McpSchema.ServerCapabilities;
import io.modelcontextprotocol.spec.McpServerTransportProvider;
import com.qtsurfer.mcp.service.BacktestingService;
import com.qtsurfer.mcp.tool.McpTools;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.io.OutputStream;

/**
 * Configures and runs the QTSurfer MCP server.
 *
 * <p>The stdio transport reads from the provided streams — inject {@code System.in} /
 * {@code System.out} for production, or piped streams for integration tests.
 */
public final class McpServerRunner {

  public static final String SERVER_NAME = "qtsurfer-mcp";
  public static final String SERVER_VERSION = BuildInfo.VERSION;

  /**
   * Server instructions sent to MCP clients in the {@code initialize} response. Public so a
   * project embedding the tools (see {@link McpTools#build(BacktestingService, String)})
   * can advertise the same guidance.
   */
  public static final String INSTRUCTIONS =
      "QTSurfer backtesting tools. "
          + "Start with list_instruments to see available exchanges and markets, "
          + "then call submit_backtest with your strategy code. "
          + "Poll results with get_job_status. "
          + "To explore a strategy's parameter space, use submit_sweep rather than a loop "
          + "of backtests: it returns a ranked leaderboard with overfitting diagnostics, "
          + "and get_sweep_sensitivity says which parameter actually mattered. "
          + "To rank a parameter grid across several of your own datasets, or a whole collection, "
          + "use submit_sweep_group.";

  private static final Logger log = LoggerFactory.getLogger(McpServerRunner.class);

  private final McpSyncServer server;

  public McpServerRunner(BacktestingService backtestingService, String apiUrl) {
    this(System.in, System.out, backtestingService, apiUrl);
  }

  /** Testable constructor — inject streams to avoid touching real stdin/stdout. */
  McpServerRunner(InputStream in, OutputStream out, BacktestingService backtestingService, String apiUrl) {
    McpJsonMapper mapper = McpJsonDefaults.getMapper();
    McpServerTransportProvider transport = new StdioServerTransportProvider(mapper, in, out);
    server = McpServer.sync(transport)
        .serverInfo(SERVER_NAME, SERVER_VERSION)
        .instructions(INSTRUCTIONS)
        .capabilities(ServerCapabilities.builder().tools(false).build())
        .tools(McpTools.build(backtestingService, apiUrl))
        .build();
    log.info("McpServerRunner ready: {} {}", SERVER_NAME, SERVER_VERSION);
  }

  /** Block until the transport closes (client disconnects or stdin EOF). */
  public void run() {
    log.info("QTSurfer MCP server {} listening on stdio", SERVER_VERSION);
    try {
      Thread.currentThread().join();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
    log.info("QTSurfer MCP server stopped");
  }

  public void close() {
    server.closeGracefully();
  }

  McpSyncServer getServer() {
    return server;
  }
}
