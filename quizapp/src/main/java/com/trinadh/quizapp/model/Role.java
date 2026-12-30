package com.trinadh.quizapp.model;

public enum Role {
    SUPER_ADMIN,   // platform owner: verifies and manages organizations
    ADMIN,         // organization owner (principal / head / owner of an institute)
    TUTOR,         // private tutor: owns one or more learning groups (no official organization)
    TEACHER,
    STUDENT
}
