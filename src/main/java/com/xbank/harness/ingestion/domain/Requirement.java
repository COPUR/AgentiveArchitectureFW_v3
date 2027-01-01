package com.xbank.harness.ingestion.domain;

public class Requirement {
    private final String id;
    private final String content;
    private String mappedDomain;
    private IngestionBianDomain mappedBianDomain;
    private BianClassificationResult classificationResult;

    public Requirement(String id, String content) {
        this.id = id;
        this.content = content;
    }

    public String getId() {
        return id;
    }

    public String getContent() {
        return content;
    }

    public String getMappedDomain() {
        return mappedDomain;
    }

    public void setMappedDomain(String mappedDomain) {
        this.mappedDomain = mappedDomain;
    }

    public IngestionBianDomain getMappedBianDomain() {
        return mappedBianDomain;
    }

    public BianClassificationResult getClassificationResult() {
        return classificationResult;
    }

    public void applyClassification(BianClassificationResult result) {
        if (result == null) {
            throw new IllegalArgumentException("classificationResult must not be null.");
        }
        this.classificationResult = result;
        this.mappedBianDomain = result.domain();
        this.mappedDomain = result.canonicalDomainName();
    }
}
