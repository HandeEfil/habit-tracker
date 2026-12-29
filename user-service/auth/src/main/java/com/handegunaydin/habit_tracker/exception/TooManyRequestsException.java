package com.handegunaydin.habit_tracker.exception;

import lombok.Getter;

@Getter
public class TooManyRequestsException extends RuntimeException{
    private final String errMsg ;
    private final Object[] args;

    public TooManyRequestsException(String errMsg, String email) {
        this.errMsg = errMsg;
        this.args = new Object[]{email};
    }
}
