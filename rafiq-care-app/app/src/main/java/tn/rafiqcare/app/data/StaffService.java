package tn.rafiqcare.app.data;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

/** API de l'équipe. Les droits de chaque rôle sont vérifiés par le serveur à chaque appel. */
public interface StaffService {

    // B1 : connexion

    @POST("api/staff/auth/login")
    Call<StaffModels.Session> login(@Body StaffModels.LoginRequest body);

    // B2 : contenus

    @GET("api/staff/kb")
    Call<List<StaffModels.Sheet>> sheets(@Query("status") String status);

    @GET("api/staff/kb/{id}")
    Call<StaffModels.Sheet> sheet(@Path("id") String id);

    @POST("api/staff/kb")
    Call<StaffModels.Sheet> createSheet(@Body StaffModels.SheetDraft body);

    @PUT("api/staff/kb/{id}")
    Call<StaffModels.Sheet> updateSheet(@Path("id") String id, @Body StaffModels.SheetDraft body);

    @POST("api/staff/kb/{id}/approve")
    Call<StaffModels.Sheet> approveSheet(@Path("id") String id, @Body StaffModels.ApproveRequest body);

    @POST("api/staff/kb/{id}/retire")
    Call<StaffModels.Sheet> retireSheet(@Path("id") String id);

    // B3 : file de sécurité

    @GET("api/staff/safety")
    Call<List<StaffModels.SafetyEvent>> safetyEvents(@Query("status") String status);

    @GET("api/staff/safety/{id}")
    Call<StaffModels.SafetyEvent> safetyEvent(@Path("id") String id);

    @POST("api/staff/safety/{id}/assign")
    Call<StaffModels.SafetyEvent> assignEvent(@Path("id") String id, @Body StaffModels.AssignRequest body);

    @POST("api/staff/safety/{id}/status")
    Call<StaffModels.SafetyEvent> updateEvent(@Path("id") String id, @Body StaffModels.StatusRequest body);

    // B4 : annuaire

    @GET("api/staff/organisations")
    Call<List<ApiModels.Organisation>> organisations(@Query("governorate") String governorate,
                                                     @Query("serviceType") String serviceType);

    @GET("api/staff/organisations/alerts")
    Call<StaffModels.OrgAlerts> organisationAlerts();

    @POST("api/staff/organisations")
    Call<ApiModels.Organisation> createOrganisation(@Body StaffModels.OrgRequest body);

    @PUT("api/staff/organisations/{id}")
    Call<ApiModels.Organisation> updateOrganisation(@Path("id") String id, @Body StaffModels.OrgRequest body);

    @POST("api/staff/organisations/{id}/verify")
    Call<ApiModels.Organisation> verifyOrganisation(@Path("id") String id, @Body StaffModels.VerifyRequest body);

    // B5 : demandes

    @GET("api/staff/requests")
    Call<List<StaffModels.UserRequest>> requests(@Query("status") String status, @Query("type") String type);

    @GET("api/staff/requests/{id}")
    Call<StaffModels.UserRequest> request(@Path("id") String id);

    @POST("api/staff/requests/{id}/assign")
    Call<StaffModels.UserRequest> assignRequest(@Path("id") String id);

    @POST("api/staff/requests/{id}/close")
    Call<StaffModels.UserRequest> closeRequest(@Path("id") String id, @Body StaffModels.CloseRequest body);

    @POST("api/staff/requests/{id}/erase")
    Call<StaffModels.UserRequest> eraseAccount(@Path("id") String id);

    // B6 : journal d'accès

    @GET("api/staff/access-log?limit=200")
    Call<List<StaffModels.LogEntry>> accessLog(@Query("table") String table, @Query("action") String action);

    // B7 : tableau de bord

    @GET("api/staff/dashboard")
    Call<StaffModels.Dashboard> dashboard();
}
