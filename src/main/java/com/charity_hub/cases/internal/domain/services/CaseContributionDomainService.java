package com.charity_hub.cases.internal.domain.services;

import com.charity_hub.cases.internal.domain.model.Case.Case;
import com.charity_hub.cases.internal.domain.model.Contribution.Contribution;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * DOMAIN SERVICE - Onion Architecture
 *
 * Domain services contain business logic that:
 * - Doesn't naturally belong to a single entity
 * - Involves multiple domain entities
 * - Represents domain concepts that aren't entities themselves
 *
 * This service handles cross-entity logic between Case and Contributions
 */
@Service
public class CaseContributionDomainService {

    /**
     * Calculate case funding progress
     * Cross-entity logic: involves Case goal and Contribution amounts
     */
    public CaseFundingProgress calculateFundingProgress(Case case_) {
        int goal = case_.getGoal();
        int totalContributions = case_.totalContributions();
        int numberOfContributions = case_.numberOfContributions();

        double percentageFunded = goal > 0 ? (double) totalContributions / goal * 100 : 0;
        int remainingAmount = goal - totalContributions;
        boolean isFunded = totalContributions >= goal;

        return new CaseFundingProgress(
                goal,
                totalContributions,
                remainingAmount,
                percentageFunded,
                numberOfContributions,
                isFunded
        );
    }

    /**
     * Validate contribution amount against case rules
     * Cross-entity business rule
     */
    public void validateContributionAmount(Case case_, int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Contribution amount must be positive");
        }

        int goal = case_.getGoal();
        int currentTotal = case_.totalContributions();
        int remaining = goal - currentTotal;

        // Domain rule: Can't contribute more than remaining amount
        if (amount > remaining) {
            throw new IllegalArgumentException(
                    String.format("Contribution amount (%d) exceeds remaining goal (%d)", amount, remaining)
            );
        }
    }

    /**
     * Check if case should be automatically closed
     * Cross-entity business rule
     */
    public boolean shouldAutoCloseCase(Case case_) {
        if (case_.getStatus() != com.charity_hub.cases.internal.domain.model.Case.Status.OPENED) {
            return false;
        }

        int goal = case_.getGoal();
        int totalConfirmedContributions = case_.getContributions().stream()
                .filter(c -> c.getContributionStatus() ==
                        com.charity_hub.cases.internal.domain.model.Contribution.ContributionStatus.CONFIRMED)
                .mapToInt(c -> c.getMoneyValue().value())
                .sum();

        // Domain rule: Auto-close when confirmed contributions reach goal
        return totalConfirmedContributions >= goal;
    }

    /**
     * Value object representing funding progress
     */
    public record CaseFundingProgress(
            int goal,
            int totalContributions,
            int remainingAmount,
            double percentageFunded,
            int numberOfContributions,
            boolean isFunded
    ) {}
}
