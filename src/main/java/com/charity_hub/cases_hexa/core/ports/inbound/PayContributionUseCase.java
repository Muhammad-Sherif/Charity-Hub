package com.charity_hub.cases_hexa.core.ports.inbound;

import com.charity_hub.cases_hexa.core.model.Contribution;

/**
 * INBOUND PORT (Driving Port) - Hexagonal Architecture
 */
public interface PayContributionUseCase {

    Contribution execute(PayContributionCommand command);

    record PayContributionCommand(String contributionId, String paymentProof) {}
}
