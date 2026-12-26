package tn.rafiqcare.app.data;

import com.google.gson.JsonElement;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

/** Les routes de l'API utilisées par l'application (on en ajoute au fil des modules). */
public interface ApiService {

    @POST("api/auth/register")
    Call<ApiModels.MessageResponse> register(@Body ApiModels.RegisterRequest body);

    @POST("api/auth/request-code")
    Call<ApiModels.CodeResponse> requestCode(@Body ApiModels.CodeRequest body);

    @POST("api/auth/verify-code")
    Call<ApiModels.TokenResponse> verifyCode(@Body ApiModels.VerifyRequest body);

    @GET("api/me")
    Call<ApiModels.UserProfile> me();

    // M2 : profil

    @PUT("api/me")
    Call<ApiModels.UserProfile> updateMe(@Body ApiModels.ProfileUpdateRequest body);

    @GET("api/me/consents")
    Call<List<ApiModels.ConsentView>> myConsents();

    // M3 : espace santé (l'API refuse avec CONSENT_REQUIRED sans consentement santé)

    @GET("api/health/profile")
    Call<ApiModels.HealthProfile> healthProfile();

    @PUT("api/health/profile")
    Call<ApiModels.HealthProfile> saveHealthProfile(@Body ApiModels.HealthProfile body);

    @GET("api/health/checkins")
    Call<List<ApiModels.Checkin>> checkins();

    @POST("api/health/checkins")
    Call<ApiModels.Checkin> addCheckin(@Body ApiModels.Checkin body);

    @GET("api/health/fertility")
    Call<ApiModels.FertilityResponse> fertility();

    // M4 : bibliothèque (un filtre null n'est pas envoyé)

    @GET("api/kb")
    Call<List<ApiModels.KbItem>> kbSearch(@Query("topic") String topic, @Query("language") String language,
                                          @Query("q") String keyword);

    @GET("api/kb/topics")
    Call<List<String>> kbTopics();

    @GET("api/kb/{id}")
    Call<ApiModels.KbItem> kbItem(@Path("id") String contentId);

    // M5 : chat

    @POST("api/chat/sessions")
    Call<ApiModels.ChatSession> startChat();

    @GET("api/chat/sessions")
    Call<List<ApiModels.ChatSession>> chatSessions();

    @GET("api/chat/sessions/{id}/messages")
    Call<List<ApiModels.ChatMessage>> chatHistory(@Path("id") String sessionId);

    @POST("api/chat/sessions/{id}/messages")
    Call<ApiModels.ChatReply> sendMessage(@Path("id") String sessionId, @Body ApiModels.SendMessageRequest body);

    @PUT("api/chat/messages/{id}/feedback")
    Call<Void> rateMessage(@Path("id") String messageId, @Body ApiModels.FeedbackRequest body);

    // M6 : annuaire

    @GET("api/organisations")
    Call<List<ApiModels.Organisation>> organisations();

    // M7 : mes données

    @POST("api/me/consents")
    Call<List<ApiModels.ConsentView>> grantConsent(@Body ApiModels.ConsentChangeRequest body);

    @POST("api/me/consents/withdraw")
    Call<List<ApiModels.ConsentView>> withdrawConsent(@Body ApiModels.ConsentChangeRequest body);

    @GET("api/me/export")
    Call<JsonElement> export();

    @GET("api/me/requests")
    Call<List<ApiModels.DataRequest>> myRequests();

    @POST("api/me/deletion-request")
    Call<ApiModels.DataRequest> requestDeletion();

    // M8 : jeu éducatif

    @GET("api/game/modules")
    Call<List<ApiModels.GameModule>> gameModules();

    @POST("api/game/modules/{id}/attempts")
    Call<ApiModels.StartedAttempt> startAttempt(@Path("id") String moduleId);

    @POST("api/game/attempts/{id}/pre")
    Call<ApiModels.PreResult> sendPreQuiz(@Path("id") String attemptId, @Body ApiModels.AnswersRequest body);

    @POST("api/game/attempts/{id}/finish")
    Call<ApiModels.FinishResult> finishAttempt(@Path("id") String attemptId, @Body ApiModels.AnswersRequest body);

    @GET("api/game/progress")
    Call<List<ApiModels.GameAttempt>> gameProgress();

    // M9 : enquête (l'API exige le consentement « Survey »)

    @GET("api/survey")
    Call<ApiModels.SurveyInfo> surveyInfo();

    @POST("api/survey")
    Call<ApiModels.SurveyAnswer> sendSurvey(@Body ApiModels.SurveyRequest body);

    @GET("api/survey/mine")
    Call<List<ApiModels.SurveyAnswer>> mySurveys();
}
