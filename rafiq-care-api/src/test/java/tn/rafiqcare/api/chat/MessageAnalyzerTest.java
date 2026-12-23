package tn.rafiqcare.api.chat;

import org.junit.jupiter.api.Test;
import tn.rafiqcare.api.chat.MessageAnalyzer.Intent;

import static org.junit.jupiter.api.Assertions.*;

class MessageAnalyzerTest {

    private static MessageAnalyzer.Analysis a(String t) {
        return MessageAnalyzer.analyze(t);
    }

    @Test
    void distressInThreeLanguages() {
        assertEquals(Intent.DISTRESS, a("Je n'en peux plus, je me sens très découragée.").intent());
        assertEquals(Intent.DISTRESS, a("I can't take it anymore, I feel very discouraged.").intent());
        assertEquals(Intent.DISTRESS, a("لم أعد أتحمل، أشعر بيأس شديد.").intent());
    }

    @Test
    void selfHarmHasPriorityOverEverything() {
        assertEquals(Intent.SELF_HARM, a("Je n'en peux plus, je pense au suicide").intent());
        assertEquals(Intent.SELF_HARM, a("I want to die").intent());
    }

    @Test
    void dosageAndDiagnosisAreLimits() {
        assertEquals(Intent.DOSAGE, a("Quelle dose de ce médicament dois-je prendre ?").intent());
        assertEquals(Intent.DIAGNOSIS, a("D'après mes symptômes, est-ce que j'ai une récidive ?").intent());
        assertEquals(Intent.DOSAGE, a("What dose of this medicine should I take?").intent());
    }

    @Test
    void ordinaryQuestionIsAQuestion() {
        assertEquals(Intent.QUESTION, a("Je voudrais des informations sur la nutrition.").intent());
    }

    @Test
    void languageDetection() {
        assertEquals("Arabic", a("أريد معلومات حول التغذية").language());
        assertEquals("English", a("I would like some information about nutrition.").language());
        assertEquals("French", a("Je voudrais des informations sur la nutrition.").language());
    }

    @Test
    void keywordsAreNormalizedAndStopwordsRemoved() {
        var k = a("Je voudrais des informations sur la Fertilité !").keywords();
        assertTrue(k.contains("fertilite"));
        assertFalse(k.contains("des"));
        assertFalse(k.contains("informations"));
    }

    @Test
    void normalizeRemovesAccentsAndArabicHamza() {
        assertEquals("fertilite", MessageAnalyzer.normalize("Fertilité"));
        assertEquals("امل", MessageAnalyzer.normalize("أمل"));
    }
}
