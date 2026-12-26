package tn.rafiqcare.app.data;

import java.util.List;

/** Données échangées avec l'API de l'équipe (/api/staff/**). Mêmes noms que les DTO côté serveur. */
public final class StaffModels {

    private StaffModels() {}

    // B1
    public static class LoginRequest {
        public String login;
        public String password;
    }

    public static class Session {
        public String token;
        public String staffId;
        public String role;
    }

    // B2
    public static class Sheet {
        public String contentId;
        public String title;
        public String topic;
        public String contentText;
        public String language;
        public String sourceType;
        public String sourceReference;
        public String evidenceLevel;
        public String localApplicability;
        public String version;
        public String status;
        public String clinicalReviewer;
        public String reviewDate;
        public String expiryDate;
        public String supersededBy;
        public boolean fictional;
    }

    public static class SheetDraft {
        public String title;
        public String topic;
        public String contentText;
        public String language;
        public String sourceType;
        public String sourceReference;
        public String evidenceLevel;
        public String localApplicability;
    }

    public static class ApproveRequest {
        /** null = 12 mois, calculés par l'API. */
        public String expiryDate;
    }

    // B3
    public static class SafetyEvent {
        public String eventId;
        public String sessionId;
        public String reviewerId;
        public String orgId;
        public String triggerType;
        public String severity;
        public String actionTaken;
        public String status;
        public String flaggedAt;
        public String resolvedAt;
        public String referralOutcome;
        public Long resolutionDelaySeconds;
    }

    public static class AssignRequest {
        /** null = l'événement est pris par la personne connectée. */
        public String reviewerId;
    }

    public static class StatusRequest {
        public String status;
        public String actionTaken;
        public String orgId;
        public String referralOutcome;
    }

    // B4
    public static class OrgRequest {
        public String orgName;
        public String serviceType;
        public String governorate;
        public String contactPhone;
        public String address;
        public String cost;
        public List<String> languages;
        public String verificationMethod;
    }

    public static class VerifyRequest {
        public String verificationMethod;
    }

    public static class OrgAlerts {
        public int count;
        public List<ApiModels.Organisation> items;
    }

    // B5
    public static class UserRequest {
        public String requestId;
        public String recordType;
        public String userPid;
        public String handledBy;
        public String receivedAt;
        public String closedAt;
        public String outcome;
        public boolean inpdpNotified;
        public String status;
        public int ageDays;
    }

    public static class CloseRequest {
        public String outcome;
        public Boolean inpdpNotified;
    }

    // B6
    public static class LogEntry {
        public String staffId;
        public String tableName;
        public String recordRef;
        public String action;
        public String purpose;
        public String accessedAt;
    }

    // B7 : hidden = groupe trop petit, l'API ne donne pas le chiffre.
    public static class Bucket {
        public String label;
        public Long count;
        public boolean hidden;
    }

    public static class Average {
        public Double value;
        public boolean hidden;
    }

    public static class Dashboard {
        public Bucket activeUsersLast30Days;
        public Bucket registeredUsers;
        public List<Bucket> topTopics;
        public Average averageMessageRating;
        public Average averageSurveySatisfaction;
        public List<Bucket> safetyEventsByStatus;
        public int minGroupSize;
    }
}
