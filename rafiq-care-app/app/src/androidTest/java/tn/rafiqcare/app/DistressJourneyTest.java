package tn.rafiqcare.app;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Collections;

import tn.rafiqcare.app.data.ApiModels;
import tn.rafiqcare.app.ui.ChatActivity;

import static androidx.test.espresso.Espresso.closeSoftKeyboard;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.allOf;
import static org.junit.Assert.assertEquals;

/**
 * Parcours 3 : conversation avec détresse (M5). La détection elle-même est dans l'API et testée là-bas
 * (MessageAnalyzerTest, ChatServiceTest) ; ici on vérifie que l'aide s'affiche tout de suite.
 */
@RunWith(AndroidJUnit4.class)
public class DistressJourneyTest {

    private static final String SERVICE = "Service d'écoute fictif";
    private static final String DISTRESS = "Je me sens découragée";

    private final FakeApi api = new FakeApi()
            .on("startChat", args -> {
                ApiModels.ChatSession s = new ApiModels.ChatSession();
                s.sessionId = "session-de-test";
                return s;
            })
            .on("sendMessage", args -> {
                ApiModels.SendMessageRequest request = (ApiModels.SendMessageRequest) args[1];
                return DISTRESS.equals(request.text) ? distressReply() : ordinaryReply();
            });
    private ActivityScenario<ChatActivity> screen;

    @Before
    public void open() {
        api.install();
        screen = ActivityScenario.launch(ChatActivity.class);
    }

    @After
    public void close() {
        screen.close();
        FakeApi.uninstall();
    }

    @Test
    public void distressShowsHelpAtOnceAndAsksForNoRating() {
        send(DISTRESS);

        assertEquals("session-de-test", api.<String>sent("sendMessage", 0));
        onView(withText("Réponse d'écoute")).check(matches(isDisplayed()));
        onView(withText(SERVICE)).check(matches(isDisplayed()));
        onView(allOf(withId(R.id.btnCall), isDisplayed())).check(matches(isDisplayed()));
        onView(allOf(withId(R.id.ratingSection), isDisplayed())).check(doesNotExist());
    }

    @Test
    public void ordinaryAnswerOffersTheSheetAndNoEmergencyHelp() {
        send("Je voudrais des informations sur la nutrition");

        onView(withText("Fiche fictive")).check(matches(isDisplayed()));
        onView(allOf(withId(R.id.btnCall), isDisplayed())).check(doesNotExist());
    }

    private static void send(String message) {
        // replaceText et non typeText : Espresso ne sait pas taper les accents ni l'arabe.
        onView(withId(R.id.inputMessage)).perform(replaceText(message));
        closeSoftKeyboard();
        onView(withId(R.id.btnSend)).perform(click());
    }

    private static ApiModels.ChatReply distressReply() {
        ApiModels.Organisation help = new ApiModels.Organisation();
        help.orgId = "ORG-999";
        help.orgName = SERVICE;
        help.serviceType = "Psychological";
        help.contactPhone = "+216 00 000 000";
        ApiModels.ChatReply r = new ApiModels.ChatReply();
        r.messageId = "reponse-1";
        r.text = "Réponse d'écoute";
        r.distress = true;
        r.helpResources = Collections.singletonList(help);
        return r;
    }

    private static ApiModels.ChatReply ordinaryReply() {
        ApiModels.KbItem sheet = new ApiModels.KbItem();
        sheet.contentId = "KB-0001";
        sheet.title = "Fiche fictive";
        ApiModels.ChatReply r = new ApiModels.ChatReply();
        r.messageId = "reponse-2";
        r.text = "Voici une fiche";
        r.kbItems = Collections.singletonList(sheet);
        return r;
    }
}
