package com.rikkei.smarthub.mcp.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;

@SpringBootApplication(exclude = {SecurityAutoConfiguration.class})
public class McpServerApplication {

    public static void main(String[] args) {
        // Disable banner for Stdio transport - CRITICAL for MCP
        SpringApplication app = new SpringApplication(McpServerApplication.class);
        app.setBannerMode(org.springframework.boot.Banner.Mode.OFF);
        app.run(args);
    }
}