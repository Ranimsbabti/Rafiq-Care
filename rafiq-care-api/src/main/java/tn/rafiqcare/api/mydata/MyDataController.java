package tn.rafiqcare.api.mydata;

import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.rafiqcare.api.consent.ConsentView;
import tn.rafiqcare.api.mydata.MyDataDtos.ConsentChangeRequest;
import tn.rafiqcare.api.mydata.MyDataDtos.ExportResponse;
import tn.rafiqcare.api.security.AuthUser;

import java.util.List;

/** M7 : « Mes données ». La lecture simple des consentements (GET /api/me/consents) est dans MeController. */
@RestController
@RequestMapping("/api/me")
public class MyDataController {

    private final MyDataService myData;

    public MyDataController(MyDataService myData) {
        this.myData = myData;
    }

    @PostMapping("/consents")
    public List<ConsentView> grant(@AuthenticationPrincipal AuthUser user,
                                   @Valid @RequestBody ConsentChangeRequest request) {
        return myData.grant(user.userPid(), request.purpose());
    }

    @PostMapping("/consents/withdraw")
    public List<ConsentView> withdraw(@AuthenticationPrincipal AuthUser user,
                                      @Valid @RequestBody ConsentChangeRequest request) {
        return myData.withdraw(user.userPid(), request.purpose());
    }

    @GetMapping("/export")
    public ResponseEntity<ExportResponse> export(@AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"rafiq-care-mes-donnees.json\"")
                .body(myData.export(user.userPid()));
    }

    @PostMapping("/deletion-request")
    @ResponseStatus(HttpStatus.CREATED)
    public DataRequestView requestDeletion(@AuthenticationPrincipal AuthUser user) {
        return myData.requestDeletion(user.userPid());
    }

    @GetMapping("/requests")
    public List<DataRequestView> requests(@AuthenticationPrincipal AuthUser user) {
        return myData.myRequests(user.userPid());
    }
}
