package tn.rafiqcare.api.game;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Questions du jeu éducatif (M8), par thème de module (game_modules.topic).
 * CONTENU FICTIF – NON VALIDÉ : textes de démonstration volontairement généraux ; ils doivent être
 * relus et remplacés par le relecteur clinique avant tout usage réel. Le serveur garde les bonnes
 * réponses : l'application ne les reçoit qu'après la fin d'une tentative.
 */
public final class QuizBank {

    public record Question(String id, String text, List<String> options, int correct, String explanation) {}

    private static final Map<String, List<Question>> BY_TOPIC = Map.of(
            "Effets secondaires", List.of(
                    q("Q1", "Un effet secondaire vous inquiète. Que faire ?",
                            List.of("Attendre sans rien dire", "En parler à l'équipe soignante",
                                    "Arrêter seule le traitement"), 1,
                            "L'équipe soignante peut vous conseiller et adapter la prise en charge. Arrêter seule un traitement est risqué."),
                    q("Q2", "Noter ses symptômes dans un carnet sert à...",
                            List.of("Remplacer la consultation", "Expliquer précisément ce que l'on ressent",
                                    "Éviter de prendre rendez-vous"), 1,
                            "Un carnet aide à décrire les symptômes (quand, combien de temps) ; il ne remplace pas la consultation."),
                    q("Q3", "Un effet secondaire est...",
                            List.of("Une réaction non voulue à un traitement", "Une maladie contagieuse",
                                    "Toujours le signe que le traitement ne marche pas"), 0,
                            "C'est une réaction indésirable possible d'un traitement ; elle ne dit pas à elle seule si le traitement est efficace."),
                    q("Q4", "Une amie vous propose un médicament « qui l'a aidée ». Que faire ?",
                            List.of("Le prendre, il est inoffensif", "Demander d'abord l'avis de l'équipe soignante",
                                    "Doubler la dose pour aller plus vite"), 1,
                            "Un médicament peut interagir avec votre traitement : il faut toujours demander avant.")),
            "Nutrition", List.of(
                    q("Q1", "Pendant les traitements, en cas de perte d'appétit, il est utile de...",
                            List.of("Sauter les repas", "Faire de petits repas plus fréquents",
                                    "Ne manger que des sucreries"), 1,
                            "De petits repas fréquents sont souvent mieux supportés qu'un gros repas."),
                    q("Q2", "Boire de l'eau régulièrement est...",
                            List.of("Inutile", "Recommandé sauf avis contraire de l'équipe soignante",
                                    "Dangereux"), 1,
                            "L'hydratation est généralement utile ; l'équipe soignante peut donner des consignes particulières."),
                    q("Q3", "Avant de commencer un régime ou un complément alimentaire, il faut...",
                            List.of("En parler à l'équipe soignante", "Suivre un conseil trouvé en ligne",
                                    "Ne rien dire"), 0,
                            "Certains régimes ou compléments peuvent gêner un traitement."),
                    q("Q4", "Un régime très strict « anti-cancer » trouvé sur les réseaux sociaux...",
                            List.of("Guérit la maladie", "Peut manquer de nutriments : demandez conseil",
                                    "Est obligatoire"), 1,
                            "Les régimes très restrictifs peuvent provoquer des carences et fatiguer l'organisme.")),
            "Droits et aide financière", List.of(
                    q("Q1", "Pour connaître vos droits et aides, vous pouvez vous adresser à...",
                            List.of("Un service social ou une association partenaire", "Personne", "Un inconnu en ligne"), 0,
                            "Les services sociaux et associations reconnues peuvent vous orienter."),
                    q("Q2", "Garder une copie de vos documents médicaux est...",
                            List.of("Inutile", "Utile pour vos démarches", "Interdit"), 1,
                            "Ces documents sont souvent demandés pour les démarches administratives."),
                    q("Q3", "Quand une démarche est refusée, il est possible de...",
                            List.of("Abandonner définitivement", "Demander les raisons et les recours possibles",
                                    "Payer quelqu'un qui promet un résultat"), 1,
                            "On peut demander la raison du refus et les voies de recours."),
                    q("Q4", "L'annuaire de l'application aide à...",
                            List.of("Trouver des services par gouvernorat et par type", "Obtenir un diagnostic",
                                    "Acheter des médicaments"), 0,
                            "L'annuaire oriente vers des services ; il ne remplace pas un avis médical.")),
            "Soutien psychologique", List.of(
                    q("Q1", "Se sentir triste ou anxieuse pendant la maladie est...",
                            List.of("Fréquent, et on peut être aidée", "Un signe de faiblesse", "Honteux"), 0,
                            "Ces émotions sont fréquentes ; un soutien psychologique existe."),
                    q("Q2", "En cas de grande détresse, il faut...",
                            List.of("La garder pour soi", "En parler à un proche ou à un professionnel",
                                    "Attendre que ça passe seule"), 1,
                            "Parler à un proche ou à un professionnel est important, surtout en cas de détresse."),
                    q("Q3", "Les groupes de pairs permettent de...",
                            List.of("Partager son expérience avec d'autres femmes", "Remplacer l'équipe soignante",
                                    "Obtenir des ordonnances"), 0,
                            "Échanger avec des pairs aide à se sentir moins seule ; cela ne remplace pas le suivi médical."),
                    q("Q4", "Respirer lentement quelques minutes peut...",
                            List.of("Aider à se calmer", "Guérir la maladie", "Remplacer un traitement"), 0,
                            "La respiration lente peut aider à apaiser l'anxiété ; ce n'est pas un traitement de la maladie.")),
            "Activité physique", List.of(
                    q("Q1", "Avant de reprendre une activité physique, il est conseillé de...",
                            List.of("Demander l'avis de l'équipe soignante", "Commencer très fort",
                                    "Ne jamais bouger"), 0,
                            "L'équipe soignante peut adapter l'effort à votre situation."),
                    q("Q2", "Une activité « en douceur » comme la marche permet de...",
                            List.of("Garder un peu de forme", "Remplacer les soins", "Éviter tout repos"), 0,
                            "Une activité douce peut aider à lutter contre la fatigue, selon l'avis de l'équipe soignante."),
                    q("Q3", "Si une douleur inhabituelle apparaît pendant l'effort...",
                            List.of("Continuer plus fort", "S'arrêter et en parler à l'équipe soignante",
                                    "L'ignorer"), 1,
                            "Une douleur inhabituelle doit être signalée."),
                    q("Q4", "Le repos est...",
                            List.of("Une faiblesse", "Aussi important que l'activité", "À éviter"), 1,
                            "Alterner activité douce et repos est souvent recommandé.")),
            "Suivi après traitement", List.of(
                    q("Q1", "Après la fin des traitements, les rendez-vous de suivi...",
                            List.of("Sont inutiles", "Restent importants", "Sont supprimés automatiquement"), 1,
                            "Le suivi régulier permet de surveiller la santé après les traitements."),
                    q("Q2", "Un nouveau symptôme qui vous inquiète après les traitements...",
                            List.of("Doit être signalé à l'équipe soignante", "Se traite avec internet",
                                    "Doit être caché"), 0,
                            "Il faut toujours signaler un symptôme nouveau ou inquiétant."),
                    q("Q3", "Garder son calendrier de suivi...",
                            List.of("Aide à ne pas oublier les rendez-vous", "N'a aucun intérêt",
                                    "Est réservé aux médecins"), 0,
                            "Un calendrier évite d'oublier des examens ou des consultations."),
                    q("Q4", "Fatigue, émotions et peur de la récidive après les traitements sont...",
                            List.of("Impossibles", "Fréquentes : il existe du soutien", "Toujours graves"), 1,
                            "Ces ressentis sont fréquents ; un soutien psychologique peut aider."))
    );

    private QuizBank() {}

    private static Question q(String id, String text, List<String> options, int correct, String explanation) {
        return new Question(id, text, options, correct, explanation);
    }

    /** Questions d'un thème de module (vide si aucun quiz n'existe pour ce thème). */
    public static Optional<List<Question>> forTopic(String topic) {
        return Optional.ofNullable(BY_TOPIC.get(topic));
    }
}
