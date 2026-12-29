package com.handegunaydin.habit_tracker.service.impl;

import com.handegunaydin.habit_tracker.dto.DomainEvent;
import com.handegunaydin.habit_tracker.dto.RegisterVerificationDomainEvent;
import com.handegunaydin.habit_tracker.service.EmailContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;
import org.thymeleaf.context.Context;

import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

@Component
@Slf4j
public class RegisterVerificationContext extends EmailContext {

    @Value("${app.backend.url}")
    private String backendUrl;

    @Override
    public Context resolve(DomainEvent object) {
        RegisterVerificationDomainEvent registerVerificationDomainEvent = (RegisterVerificationDomainEvent) object;
        Context context = new Context();
        LocalTime time = LocalTime.ofInstant(registerVerificationDomainEvent.expiredAt(), ZoneId.of("Europe/Istanbul"));
        context.setVariable("to", registerVerificationDomainEvent.mail());
        context.setVariable("userName", registerVerificationDomainEvent.userName());
        context.setVariable("expireHours", time.truncatedTo(ChronoUnit.MINUTES));
        context.setVariable("verificationLink", resolveLink(registerVerificationDomainEvent));
        return context;
    }

    private String resolveLink(RegisterVerificationDomainEvent event) {
        return UriComponentsBuilder.fromUriString(backendUrl)
                .path("/api/auth/verify")
                .queryParam("rawToken", event.rawToken())
                .queryParam("mail", event.mail())
                .encode()
                .build()
                .toUriString();
    }

    @Override
    public boolean supports(DomainEvent object) {
        return RegisterVerificationDomainEvent.class.equals(object.getClass());
    }

    @Override
    public String getTemplate() {
        return "email/register-verification-email-body";
    }

    @Override
    public String getSubject() {
        return "email/register-verification-email-subject";
    }

    @Override
    public Class<?> getType() {
        return RegisterVerificationDomainEvent.class;
    }
}
