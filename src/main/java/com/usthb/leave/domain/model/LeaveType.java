package com.usthb.leave.domain.model;

public enum LeaveType {
    ANNUAL,
    SICK,
    UNPAID,
    MATERNITY,
    PATERNITY,
    BEREAVEMENT,
    STUDY,
    COMPENSATORY,
    PUBLIC_HOLIDAY;

    public boolean requiresBalance() {
        return this == ANNUAL || this == SICK || this == MATERNITY
                || this == PATERNITY || this == BEREAVEMENT
                || this == STUDY || this == COMPENSATORY;
    }

    public boolean requiresMedicalCertificate() {
        return this == SICK;
    }

    public boolean requiresManagerApproval() {
        return this != PUBLIC_HOLIDAY;
    }
}
