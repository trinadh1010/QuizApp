package com.trinadh.quizapp.dto;

/** Everything the Super Administrator needs to review one organization. */
public record OrganizationDetail(OrganizationResponse organization, AdminUserResponse admin,
                                 VerificationInfo verification, long teacherCount, long studentCount,
                                 long quizCount) {
}
