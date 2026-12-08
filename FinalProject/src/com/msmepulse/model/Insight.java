package com.msmepulse.model;

public class Insight {
    public static final String CRITICAL = "CRITICAL";
    public static final String WARNING = "WARNING";
    public static final String INFO = "INFO";

    private String severity;
    private String category;
    private String title;
    private String explanation;
    private String recommendation;
    private String actionPath;
    private String actionLabel;

    public Insight() {
    }

    public Insight(String severity, String category, String title, String explanation,
                   String recommendation, String actionPath, String actionLabel) {
        this.severity = severity;
        this.category = category;
        this.title = title;
        this.explanation = explanation;
        this.recommendation = recommendation;
        this.actionPath = actionPath;
        this.actionLabel = actionLabel;
    }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }

    public String getRecommendation() { return recommendation; }
    public void setRecommendation(String recommendation) { this.recommendation = recommendation; }

    public String getActionPath() { return actionPath; }
    public void setActionPath(String actionPath) { this.actionPath = actionPath; }

    public String getActionLabel() { return actionLabel; }
    public void setActionLabel(String actionLabel) { this.actionLabel = actionLabel; }

    public int getSeverityRank() {
        if (CRITICAL.equals(severity)) return 1;
        if (WARNING.equals(severity)) return 2;
        return 3;
    }
}
