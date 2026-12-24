package com.cxy.aihelp.ai.mcp;

import dev.langchain4j.mcp.McpToolProvider;
import dev.langchain4j.mcp.client.DefaultMcpClient;
import dev.langchain4j.mcp.client.McpClient;
import dev.langchain4j.mcp.client.transport.McpTransport;

import dev.langchain4j.mcp.client.transport.http.StreamableHttpMcpTransport;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Configuration
public class McpConfig {

    @Value("${bigmodel.api-key}")
    private String apiKey;

    @Bean
    public McpToolProvider mcpToolProvider(){
        // 和mcp服务通讯
       /* McpTransport transport = new HttpMcpTransport.Builder()
                .sseUrl("https://open.bigmodel.cn/api/mcp/web_search/sse?Authorization=" + apiKey)
                .logRequests(true)
                .logResponses(true)
                .build();*/
        McpTransport transport = StreamableHttpMcpTransport.builder()
                .url("https://open.bigmodel.cn/api/mcp/web_search_prime/mcp")
                .customHeaders(Map.of(
                        "Authorization", "Bearer " + apiKey
                ))
                .logResponses(true)
                .logRequests(true)
                .build();

        McpClient mcpClient = new DefaultMcpClient.Builder()
                .key("zhipu-web-search-client")
                .transport(transport)
                .build();

        return McpToolProvider.builder()
                .mcpClients(mcpClient)
                .build();
    }
}
