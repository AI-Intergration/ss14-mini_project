package com.rikkei.smarthub.mcp.client;

import org.springframework.ai.mcp.client.McpSyncClient;
import org.springframework.ai.mcp.client.autoconfigure.McpClientProperties;
import org.springframework.ai.mcp.client.stdio.StdioMcpTransport;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class McpClientConfig {

    @Value("${spring.mcp.client.stdio.command:java}")
    private String command;

    @Value("${spring.mcp.client.stdio.args:-jar,../mcp-server/target/mcp-server-1.0.0-SNAPSHOT.jar}")
    private String args;

    @Value("${mcp.server.enabled:true}")
    private boolean enabled;

    @Bean
    public McpSyncClient mcpSyncClient() {
        if (!enabled) {
            return null;
        }

        List<String> argList = List.of(args.split(","));

        StdioMcpTransport transport = StdioMcpTransport.builder(command)
                .args(argList)
                .build();

        return McpSyncClient.builder(transport)
                .requestTimeout(java.time.Duration.ofSeconds(30))
                .build();
    }

    @Bean
    public ToolCallbackProvider mcpToolCallbackProvider(McpSyncClient mcpSyncClient) {
        if (mcpSyncClient == null) {
            return () -> new ToolCallback[0];
        }
        return mcpSyncClient;
    }
}