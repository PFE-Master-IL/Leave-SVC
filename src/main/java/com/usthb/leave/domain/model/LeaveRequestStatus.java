package com.usthb.leave.domain.model;

public enum LeaveRequestStatus {
    PENDING,
    APPROVED,
    REJECTED,
    CANCELLED;

    public boolean isTerminal() {
        return this == REJECTED || this == CANCELLED;
    }
}
