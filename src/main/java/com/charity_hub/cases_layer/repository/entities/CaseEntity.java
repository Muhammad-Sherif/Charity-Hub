package com.charity_hub.cases_layer.repository.entities;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.codecs.pojo.annotations.BsonId;
import org.bson.codecs.pojo.annotations.BsonProperty;

import java.util.Date;
import java.util.List;

/**
 * MongoDB Entity for Case - Layered Architecture
 * Data Access Layer representation
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CaseEntity {
    @BsonId
    private Integer code;

    @BsonProperty("title")
    private String title;

    @BsonProperty("description")
    private String description;

    @BsonProperty("goal")
    private Integer goal;

    @BsonProperty("status")
    private String status;

    @BsonProperty("acceptZakat")
    private Boolean acceptZakat;

    @BsonProperty("documents")
    private List<String> documents;

    @BsonProperty("tags")
    private List<String> tags;

    @BsonProperty("creationDate")
    private Date creationDate;

    @BsonProperty("lastUpdated")
    private Date lastUpdated;
}
