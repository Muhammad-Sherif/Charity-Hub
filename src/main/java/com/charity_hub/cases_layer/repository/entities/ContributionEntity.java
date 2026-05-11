package com.charity_hub.cases_layer.repository.entities;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.codecs.pojo.annotations.BsonId;
import org.bson.codecs.pojo.annotations.BsonProperty;

import java.util.Date;

/**
 * MongoDB Entity for Contribution - Layered Architecture
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ContributionEntity {
    @BsonId
    private String id;

    @BsonProperty("contributorId")
    private String contributorId;

    @BsonProperty("caseCode")
    private Integer caseCode;

    @BsonProperty("amount")
    private Integer amount;

    @BsonProperty("status")
    private String status;

    @BsonProperty("paymentProof")
    private String paymentProof;

    @BsonProperty("createdAt")
    private Date createdAt;
}
