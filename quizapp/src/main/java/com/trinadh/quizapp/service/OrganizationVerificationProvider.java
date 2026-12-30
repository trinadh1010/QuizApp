package com.trinadh.quizapp.service;

import com.trinadh.quizapp.model.Organization;
import com.trinadh.quizapp.model.OrganizationVerification;

/**
 * Extension point for checking an organization against an official database or an external service.
 *
 * Today only ManualReviewVerificationProvider exists: it does NOT verify anything automatically.
 * The Super Administrator reviews the uploaded documents by hand.
 *
 * To integrate an external service later, implement this interface in a new @Component and mark it
 * @Primary. Its result is stored with the request and shown to the reviewer, but approval is still
 * a decision of the Super Administrator.
 */
public interface OrganizationVerificationProvider {

    record VerificationOutcome(boolean automaticallyVerified, String summary) {
    }

    String name();

    VerificationOutcome verify(Organization organization, OrganizationVerification verification);
}
