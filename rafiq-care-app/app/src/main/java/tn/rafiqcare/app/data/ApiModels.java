package tn.rafiqcare.app.data;

import java.util.List;
import java.util.Map;

/** Formats JSON échangés avec l'API (les noms de champs sont ceux de l'API). */
public final class ApiModels {

    private ApiModels() {}

    public static class Consents {
        public Boolean serviceUse;
        public Boolean healthData;
        public Boolean survey;
    }

    public static class RegisterRequest {
        public String phone;
        public Boolean ageConfirmed18Plus;
        public String ageBand;
        public String governorate;
        public String preferredLanguage;
        public String displayName;
        public Consents consents;
    }

    public static class MessageResponse {
        public String message;
    }

    public static class CodeRequest {
        public String phone;
        public CodeRequest(String phone) { this.phone = phone; }
    }

    public static class CodeResponse {
        public String message;
        public String devCode;
    }

    public static class VerifyRequest {
        public String phone;
        public String code;
        public VerifyRequest(String phone, String code) { this.phone = phone; this.code = code; }
    }

    public static class TokenResponse {
        public String accessToken;
        public String tokenType;
        public long expiresInSeconds;
    }

    public static class UserProfile {
        public String userPid;
        public String ageBand;
        public String governorate;
        public String preferredLanguage;
        public String registrationDate;
        public String lastActiveDate;
    }

    // ------------------------------------------------------------------ M2 : profil

    public static class ProfileUpdateRequest {
        public String ageBand;
        public String governorate;
        public String preferredLanguage;
    }

    public static class ConsentView {
        public String consentId;
        public String purpose;
        public String version;
        public String status;
        public String givenAt;
        public String withdrawnAt;
    }

    // ------------------------------------------------------------------ M3 : espace santé

    /** Sert à l'envoi (PUT) et à la réponse ; updatedAt n'est rempli que dans la réponse. */
    public static class HealthProfile {
        public String cancerType;
        public String carePhase;
        public String diagnosisPeriodBand;
        public Integer diagnosisYear;
        public String facilityType;
        public Boolean fertilityInfoInterest;
        public List<String> treatments;
        public String updatedAt;
    }

    /** Sert à l'envoi (POST) et à la réponse ; checkinId n'est rempli que dans la réponse. */
    public static class Checkin {
        public String checkinId;
        public String date;
        public List<String> sideEffects;
    }

    /** Fiche. Dans la liste de la bibliothèque, contentText et les champs de source sont vides. */
    public static class KbItem {
        public String contentId;
        public String title;
        public String topic;
        public String language;
        public String contentText;
        public String sourceType;
        public String sourceReference;
        public String evidenceLevel;
        public String reviewDate;
        public boolean fictional;
    }

    public static class FertilityResponse {
        public boolean interested;
        public List<KbItem> items;
    }

    // ------------------------------------------------------------------ M5 : chat

    public static class ChatSession {
        public String sessionId;
        public String startedAt;
    }

    public static class SendMessageRequest {
        public String text;
        public SendMessageRequest(String text) { this.text = text; }
    }

    /** Réponse à un message. helpResources n'est rempli que si une détresse est détectée. */
    public static class ChatReply {
        public String messageId;
        public String text;
        public String language;
        public boolean distress;
        public List<KbItem> kbItems;
        public List<Organisation> helpResources;
    }

    /** Message de l'historique. senderRole : User, AI ou Human reviewer. */
    public static class ChatMessage {
        public String messageId;
        public String senderRole;
        public String text;
        public String timestamp;
        public String contentId;
        public boolean distress;
        public Integer feedback;
    }

    public static class FeedbackRequest {
        public int rating;
        public FeedbackRequest(int rating) { this.rating = rating; }
    }

    // ------------------------------------------------------------------ M6 : annuaire

    public static class Organisation {
        public String orgId;
        public String orgName;
        public String serviceType;
        public String governorate;
        public String contactPhone;
        public String address;
        public String cost;
        public String verifiedDate;
        public String verificationMethod;
        public List<String> languages;
    }

    // ------------------------------------------------------------------ M7 : mes données

    /** purpose : "Health data" ou "Survey". */
    public static class ConsentChangeRequest {
        public String purpose;
        public ConsentChangeRequest(String purpose) { this.purpose = purpose; }
    }

    public static class DataRequest {
        public String requestId;
        public String recordType;
        public String receivedAt;
        public String closedAt;
        public String outcome;
        public String status;
    }

    /** Erreur renvoyée par l'API : {"code":..., "message":..., "fields":{...}}. */
    public static class ApiError {
        public String code;
        public String message;
        public Map<String, String> fields;
    }
}
