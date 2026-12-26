package tn.rafiqcare.app;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import tn.rafiqcare.app.data.ApiDates;
import tn.rafiqcare.app.data.ApiModels;
import tn.rafiqcare.app.ui.CheckinActivity;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertEquals;

/** Parcours 2 : saisir un bilan et le retrouver dans l'historique (M3). */
@RunWith(AndroidJUnit4.class)
public class CheckinJourneyTest {

    private final List<ApiModels.Checkin> saved = new ArrayList<>();
    private final FakeApi api = new FakeApi()
            .on("addCheckin", args -> {
                saved.add((ApiModels.Checkin) args[0]);
                return args[0];
            })
            .on("checkins", args -> new ArrayList<>(saved));
    private ActivityScenario<CheckinActivity> screen;
    /** Libellés dans la langue de l'application : le test marche en français, arabe et anglais. */
    private String[] labels;

    @Before
    public void open() {
        api.install();
        screen = ActivityScenario.launch(CheckinActivity.class);
        screen.onActivity(a -> labels = a.getResources().getStringArray(R.array.side_effects_display));
    }

    @After
    public void close() {
        screen.close();
        FakeApi.uninstall();
    }

    @Test
    public void checkedEffectsAreSentThenShownInHistory() {
        onView(withText(labels[0])).perform(scrollTo(), click()); // Fatigue
        onView(withText(labels[1])).perform(scrollTo(), click()); // Nausées
        onView(withId(R.id.btnSave)).perform(scrollTo(), click());

        ApiModels.Checkin sent = api.sent("addCheckin", 0);
        assertEquals(Arrays.asList("Fatigue", "Nausea"), sent.sideEffects);
        assertEquals(ApiDates.todayUtc(), sent.date);

        onView(withId(R.id.chart)).perform(scrollTo()).check(matches(isDisplayed()));
        onView(withId(R.id.textEffects)).perform(scrollTo())
                .check(matches(withText(labels[0] + " · " + labels[1])));
    }

    @Test
    public void nothingCheckedMeansNoEffect() {
        onView(withId(R.id.btnSave)).perform(scrollTo(), click());

        ApiModels.Checkin sent = api.sent("addCheckin", 0);
        assertEquals(Collections.emptyList(), sent.sideEffects);
        onView(withId(R.id.textEffects)).perform(scrollTo()).check(matches(withText(R.string.no_side_effect)));
    }
}
