package com.usthb.leave.exceptions;

public class LeaveRequestNotFoundException extends RuntimeException {
    public LeaveRequestNotFoundException(String message) { super(message); }
}
