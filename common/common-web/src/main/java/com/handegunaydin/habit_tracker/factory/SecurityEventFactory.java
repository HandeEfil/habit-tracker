package com.handegunaydin.habit_tracker.factory;

import com.handegunaydin.habit_tracker.dto.SecurityEvent;
import com.handegunaydin.habit_tracker.enums.SecurityEventType;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Map;
import java.util.UUID;

@Component
public class SecurityEventFactory {
    private static final String IP_HEADER = "X-Client-Ip";
    private static final String UA_HEADER = "X-User-Agent";

    public static SecurityEvent create(String mail, SecurityEventType eventType, Object source, Object target, Map<String, Object> metaData) {
        String ip = null;
        String userAgent = null;

        if(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attr) {
            HttpServletRequest httpServletRequest = attr.getRequest();
            ip = httpServletRequest.getHeader(IP_HEADER);
            userAgent = httpServletRequest.getHeader(UA_HEADER);
        }

        return new SecurityEvent(UUID.randomUUID(), mail, eventType, ip, userAgent, source, target, metaData);
    }


}
