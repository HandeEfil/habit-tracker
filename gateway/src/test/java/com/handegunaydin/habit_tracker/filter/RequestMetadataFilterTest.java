package com.handegunaydin.habit_tracker.filter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.net.InetSocketAddress;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class RequestMetadataFilterTest {
    private RequestMetadataFilter filterChain;
    private GatewayFilterChain chain;
    private ArgumentCaptor<ServerWebExchange> captor;

    @BeforeEach
    void setUp() {
        filterChain = new RequestMetadataFilter();
        chain = mock(GatewayFilterChain.class);
        captor = ArgumentCaptor.forClass(ServerWebExchange.class);
        when(chain.filter(captor.capture())).thenReturn(Mono.empty());
    }

    @Test
    void shouldSetRequestMetadata_WhenRequestIsReceived() {
        MockServerHttpRequest mockServerHttpRequest = MockServerHttpRequest.get("/auth/login")
                .header(HttpHeaders.AUTHORIZATION, "Bearer test@test.com_token")
                .header(HttpHeaders.USER_AGENT, "mock")
                .remoteAddress(new InetSocketAddress("127.0.0.1", 1234))
                .build();

        MockServerWebExchange exchange = MockServerWebExchange.from(mockServerHttpRequest);
        StepVerifier.create(filterChain.filter(exchange, chain)).verifyComplete();
        HttpHeaders headers = captor.getValue().getRequest().getHeaders();
        assertEquals("127.0.0.1", headers.getFirst("X-Client-Ip"));
        assertEquals("mock", headers.getFirst(HttpHeaders.USER_AGENT));
    }

}
