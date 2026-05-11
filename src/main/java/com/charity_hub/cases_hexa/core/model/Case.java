package com.charity_hub.cases_hexa.core.model;

import com.charity_hub.cases_hexa.core.exceptions.CannotContributeException;
import com.charity_hub.cases_hexa.core.exceptions.CannotDeleteCaseException;
import com.charity_hub.cases_hexa.core.exceptions.InvalidStatusTransitionException;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * Domain Model - Hexagonal Architecture
 * Rich domain model containing business logic
 * No dependencies on infrastructure or frameworks
 */
public class Case {
    private final Integer caseCode;
    private String title;
    private String description;
    private Integer goal;
    private CaseStatus status;
    private Boolean acceptZakat;
    private List<String> documents;
    private List<String> tags;
    private final Date creationDate;
    private Date lastUpdated;
    private List<Contribution> contributions;

    // Private constructor - use factory methods
    private Case(Integer caseCode, String title, String description, Integer goal,
                 CaseStatus status, Boolean acceptZakat, List<String> documents,
                 List<String> tags, Date creationDate, Date lastUpdated,
                 List<Contribution> contributions) {
        this.caseCode = caseCode;
        this.title = title;
        this.description = description;
        this.goal = goal;
        this.status = status;
        this.acceptZakat = acceptZakat;
        this.documents = documents != null ? new ArrayList<>(documents) : new ArrayList<>();
        this.tags = tags != null ? new ArrayList<>(tags) : new ArrayList<>();
        this.creationDate = creationDate;
        this.lastUpdated = lastUpdated;
        this.contributions = contributions != null ? new ArrayList<>(contributions) : new ArrayList<>();
    }

    // Factory method for creating new case
    public static Case createNew(Integer caseCode, String title, String description,
                                  Integer goal, boolean publish, Boolean acceptZakat,
                                  List<String> documents) {
        Date now = new Date();
        CaseStatus status = publish ? CaseStatus.OPENED : CaseStatus.DRAFT;

        return new Case(caseCode, title, description, goal, status, acceptZakat,
                documents, new ArrayList<>(), now, now, new ArrayList<>());
    }

    // Factory method for reconstructing from persistence
    public static Case reconstruct(Integer caseCode, String title, String description,
                                    Integer goal, CaseStatus status, Boolean acceptZakat,
                                    List<String> documents, List<String> tags,
                                    Date creationDate, Date lastUpdated,
                                    List<Contribution> contributions) {
        return new Case(caseCode, title, description, goal, status, acceptZakat,
                documents, tags, creationDate, lastUpdated, contributions);
    }

    // Business logic: Update case details
    public void update(String title, String description, Integer goal,
                       Boolean acceptZakat, List<String> documents) {
        this.title = title;
        this.description = description;
        this.goal = goal;
        this.acceptZakat = acceptZakat;
        this.documents = documents != null ? new ArrayList<>(documents) : new ArrayList<>();
        this.lastUpdated = new Date();
    }

    // Business logic: Delete case (only drafts can be deleted)
    public void delete() {
        if (!status.isDraft()) {
            throw new CannotDeleteCaseException("Cannot delete case that is not in DRAFT status");
        }
    }

    // Business logic: Open case
    public void open() {
        if (!status.isDraft()) {
            throw new InvalidStatusTransitionException("Can only open cases in DRAFT status");
        }
        this.status = CaseStatus.OPENED;
        this.lastUpdated = new Date();
    }

    // Business logic: Close case
    public void close() {
        if (!status.isOpened()) {
            throw new InvalidStatusTransitionException("Can only close cases in OPENED status");
        }
        this.status = CaseStatus.CLOSED;
        this.lastUpdated = new Date();
    }

    // Business logic: Create contribution
    public Contribution contribute(UUID contributorId, Integer amount) {
        if (!status.isOpened()) {
            throw new CannotContributeException("Cannot contribute to case that is not OPENED");
        }

        Contribution contribution = Contribution.createNew(contributorId, this.caseCode, amount);
        this.contributions.add(contribution);
        return contribution;
    }

    // Business logic: Calculate total contributions
    public Integer getTotalContributions() {
        return contributions.stream()
                .mapToInt(Contribution::getAmount)
                .sum();
    }

    // Getters
    public Integer getCaseCode() {
        return caseCode;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public Integer getGoal() {
        return goal;
    }

    public CaseStatus getStatus() {
        return status;
    }

    public Boolean getAcceptZakat() {
        return acceptZakat;
    }

    public List<String> getDocuments() {
        return new ArrayList<>(documents);
    }

    public List<String> getTags() {
        return new ArrayList<>(tags);
    }

    public Date getCreationDate() {
        return creationDate;
    }

    public Date getLastUpdated() {
        return lastUpdated;
    }

    public List<Contribution> getContributions() {
        return new ArrayList<>(contributions);
    }

    public int getNumberOfContributions() {
        return contributions.size();
    }
}
