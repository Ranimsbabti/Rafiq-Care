package tn.rafiqcare.api.kb;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** M4 : bibliothèque. Filtres facultatifs : ?topic=...&language=French&q=mot-clé */
@RestController
@RequestMapping("/api/kb")
public class KbController {

    private final KbService kb;

    public KbController(KbService kb) {
        this.kb = kb;
    }

    @GetMapping
    public List<KbSummary> list(@RequestParam(required = false) String topic,
                                @RequestParam(required = false) String language,
                                @RequestParam(required = false, name = "q") String keyword) {
        return kb.list(topic, language, keyword);
    }

    @GetMapping("/topics")
    public List<String> topics() {
        return kb.topics();
    }

    @GetMapping("/{contentId}")
    public KbItemView get(@PathVariable String contentId) {
        return kb.get(contentId);
    }
}
