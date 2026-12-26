package tn.rafiqcare.app;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import tn.rafiqcare.app.data.ApiModels;
import tn.rafiqcare.app.ui.RegisterActivity;

import static androidx.test.espresso.Espresso.closeSoftKeyboard;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Parcours 1 : inscription (M1). */
@RunWith(AndroidJUnit4.class)
public class RegisterJourneyTest {

    private static final String PHONE = "+216 00 000 001"; // numéro fictif

    private final FakeApi api = new FakeApi().on("register", args -> new ApiModels.MessageResponse());
    private ActivityScenario<RegisterActivity> screen;

    @Before
    public void open() {
        api.install();
        screen = ActivityScenario.launch(RegisterActivity.class);
    }

    @After
    public void close() {
        screen.close();
        FakeApi.uninstall();
    }

    @Test
    public void under18IsBlockedAndGuided() {
        onView(withId(R.id.btnNo)).perform(scrollTo(), click());

        onView(withId(R.id.textTitle)).check(matches(withText(R.string.register_under18_title)));
        onView(withId(R.id.textMessage)).check(matches(withText(R.string.register_under18_text)));
        onView(withId(R.id.btnYes)).check(matches(not(isDisplayed())));
        assertFalse("Aucun compte ne doit être créé", api.wasCalled("register"));
    }

    @Test
    public void refusingTheServiceBlocksTheAccount() {
        onView(withId(R.id.btnYes)).perform(scrollTo(), click()); // 18 ans ou plus
        onView(withId(R.id.btnNo)).perform(scrollTo(), click());  // refuse le service

        onView(withId(R.id.textTitle)).check(matches(withText(R.string.register_refused_title)));
        assertFalse("Aucun compte ne doit être créé", api.wasCalled("register"));
    }

    @Test
    public void eachConsentIsAskedAndSentSeparately() {
        onView(withId(R.id.btnYes)).perform(scrollTo(), click()); // 18 ans ou plus
        onView(withId(R.id.textTitle)).check(matches(withText(R.string.register_service_title)));
        onView(withId(R.id.btnYes)).perform(scrollTo(), click()); // accepte le service
        onView(withId(R.id.textTitle)).check(matches(withText(R.string.register_health_title)));
        onView(withId(R.id.btnNo)).perform(scrollTo(), click());  // refuse la santé
        onView(withId(R.id.textTitle)).check(matches(withText(R.string.register_survey_title)));
        onView(withId(R.id.btnYes)).perform(scrollTo(), click()); // accepte l'enquête

        onView(withId(R.id.inputPhone)).perform(scrollTo(), replaceText(PHONE));
        closeSoftKeyboard();
        onView(withId(R.id.btnCreate)).perform(scrollTo(), click());

        ApiModels.RegisterRequest sent = api.sent("register", 0);
        assertEquals(PHONE, sent.phone);
        assertTrue(sent.ageConfirmed18Plus);
        assertTrue(sent.consents.serviceUse);
        assertFalse("Santé refusée", sent.consents.healthData);
        assertTrue("Enquête acceptée", sent.consents.survey);

        // L'écran de connexion s'ouvre avec le numéro déjà rempli.
        onView(withId(R.id.btnGetCode)).check(matches(isDisplayed()));
        onView(withId(R.id.inputPhone)).check(matches(withText(PHONE)));
    }
}
