package tn.rafiqcare.app.data;

import java.util.List;

/** Modèles JSON du chat (M5). */
public final class ChatModels {

    private ChatModels() {}

    public static class Session {
        public String sessionId;
    }

    public static class SendRequest {
        public String text;

        public SendRequest(String text) {
            this.text = text;
        }
    }

    public static class KbSummary {
        public String contentId;
        public String title;
        public String topic;
    }

    public static class Org {
        public String orgId;
        public String orgName;
        public String serviceType;
        public String contactPhone;
        public String address;
    }

    public static class Reply {
        public String messageId;
        public String text;
        public String language;
        public boolean distress;
        public List<KbSummary> kbItems;
        public List<Org> helpResources;
    }
}
