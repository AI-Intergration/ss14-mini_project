package com.rikkei.smarthub.config;

import org.springframework.ai.mcp.client.McpSyncClient;
import org.springframework.ai.mcp.client.McpTransport;
import org.springframework.ai.mcp.client.autoconfigure.McpClientProperties;
import org.springframework.ai.mcp.client.stdio.StdioMcpTransport;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Map;

@Configuration
public class McpConfig {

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

        // Parse args from comma-separated string
        List<String> argList = List.of(args.split(","));

        // Build stdio transport
        McpTransport transport = StdioMcpTransport.builder(command)
                .args(argList)
                .build();

        return McpSyncClient.builder(transport)
                .requestTimeout(java.time.Duration.ofSeconds(30))
                .build();
    }
}