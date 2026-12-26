package tn.rafiqcare.app.data;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.PUT;

/** Les routes de l'API utilisées par l'application (on en ajoute au fil des modules). */
public interface ApiService {

    // M1
    @POST("api/auth/register")
    Call<ApiModels.MessageResponse> register(@Body ApiModels.RegisterRequest body);

    @POST("api/auth/request-code")
    Call<ApiModels.CodeResponse> requestCode(@Body ApiModels.CodeRequest body);

    @POST("api/auth/verify-code")
    Call<ApiModels.TokenResponse> verifyCode(@Body ApiModels.VerifyRequest body);

    // M2
    @GET("api/me")
    Call<ApiModels.UserProfile> me();

    @PUT("api/me")
    Call<ApiModels.UserProfile> updateMe(@Body ApiModels.ProfileUpdate body);

    // M3
    @GET("api/health/profile")
    Call<ApiModels.HealthProfile> healthProfile();

    @PUT("api/health/profile")
    Call<ApiModels.HealthProfile> saveHealthProfile(@Body ApiModels.HealthProfile body);

    @POST("api/health/checkins")
    Call<ApiModels.Checkin> addCheckin(@Body ApiModels.CheckinRequest body);

    @GET("api/health/checkins")
    Call<List<ApiModels.Checkin>> checkins();

    @GET("api/health/fertility")
    Call<ApiModels.Fertility> fertility();

    // M7 (utilisé ici pour accorder le consentement santé)
    @POST("api/me/consents")
    Call<List<ApiModels.Consent>> grantConsent(@Body ApiModels.ConsentChange body);

    // M5 (chat)
    @POST("api/chat/sessions")
    Call<ChatModels.Session> startChat();

    @POST("api/chat/sessions/{id}/messages")
    Call<ChatModels.Reply> sendChat(@Path("id") String sessionId, @Body ChatModels.SendRequest body);

    @GET("api/kb/{id}")
    Call<ApiModels.KbItem> kbItem(@Path("id") String contentId);
}
