package com.trinadh.quizapp.model;

public enum OrganizationStatus {
    PENDING,       // registration submitted, waiting for the Super Administrator
    ACTIVE,        // approved and working
    REJECTED,      // registration rejected
    SUSPENDED,     // temporarily blocked by the Super Administrator
    DEACTIVATED    // switched off
}
