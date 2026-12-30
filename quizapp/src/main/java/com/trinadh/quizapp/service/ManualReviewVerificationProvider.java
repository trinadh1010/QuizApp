package com.trinadh.quizapp.service;

import com.trinadh.quizapp.model.Organization;
import com.trinadh.quizapp.model.OrganizationVerification;
import org.springframework.stereotype.Component;

/** Default provider: nothing is verified automatically, a human reviews the documents. */
@Component
public class ManualReviewVerificationProvider implements OrganizationVerificationProvider {

    @Override
    public String name() {
        return "MANUAL_REVIEW";
    }

    @Override
    public VerificationOutcome verify(Organization organization, OrganizationVerification verification) {
        return new VerificationOutcome(false,
                "Waiting for manual document review. No automatic identity or organization check was performed.");
    }
}
