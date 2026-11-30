package com.handegunaydin.habit_tracker.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;

@Component
public class RequestMetadataFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        System.out.println("RequestMetadataFilter çalıştı");

        String ip = resolveIp(exchange);
        String user_agent = exchange.getRequest().getHeaders().getFirst(HttpHeaders.USER_AGENT);
        ServerHttpRequest mutated = exchange.getRequest().mutate()
                .headers(h -> {
                    h.remove("X-Client-Ip");
                    h.remove(HttpHeaders.USER_AGENT);
                    h.set("X-Client-Ip", ip);
                    h.set(HttpHeaders.USER_AGENT, user_agent);
                })
                .build();

        return chain.filter(exchange.mutate().request(mutated).build());
    }

    private String resolveIp(ServerWebExchange exchange) {
        ServerHttpRequest request = exchange.getRequest();
        String xff = request.getHeaders().getFirst("X-Forward-For");
        if (xff != null && xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        InetSocketAddress remote = request.getRemoteAddress();
        return remote != null && remote.getAddress() != null ?
                remote.getAddress().getHostAddress()
                : "unknown";
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
