package com.handegunaydin.habit_tracker.service.impl;

import com.handegunaydin.habit_tracker.dto.DomainEvent;
import com.handegunaydin.habit_tracker.dto.RegisterAttemptEvent;
import com.handegunaydin.habit_tracker.service.EmailContext;
import org.springframework.stereotype.Component;
import org.thymeleaf.context.Context;

@Component
public class RegisterAttemptContext extends EmailContext {

    @Override
    public Context resolve(DomainEvent object) {
        RegisterAttemptEvent registerAttemptEvent = (RegisterAttemptEvent) object;
        Context context = new Context();
        context.setVariable("to", registerAttemptEvent.mail());
        context.setVariable("name", registerAttemptEvent.name());
        return context;
    }

    @Override
    public boolean supports(DomainEvent object) {
        return RegisterAttemptEvent.class.equals(object.getClass());
    }

    @Override
    public String getTemplate() {
        return "email/register-attempt-email-body";
    }

    @Override
    public String getSubject() {
        return "email/register-attempt-email-subject";
    }

    @Override
    public Class<?> getType() {
        return RegisterAttemptEvent.class;
    }
}
