package com.usthb.leave.exceptions;

public class LeaveInsufficientBalanceException extends RuntimeException {
    public LeaveInsufficientBalanceException(String message) { super(message); }
}
