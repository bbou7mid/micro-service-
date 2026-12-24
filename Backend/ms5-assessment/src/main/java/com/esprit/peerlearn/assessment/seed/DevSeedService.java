package com.esprit.peerlearn.assessment.seed;

import com.esprit.peerlearn.assessment.entity.Difficulty;
import com.esprit.peerlearn.assessment.entity.Question;
import com.esprit.peerlearn.assessment.entity.Quiz;
import com.esprit.peerlearn.assessment.repository.QuizRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Slf4j
@Component
@RequiredArgsConstructor
@Profile("!test")
@ConditionalOnProperty(name = "spring.jpa.hibernate.ddl-auto", havingValue = "update")
public class DevSeedService implements CommandLineRunner {

    private final QuizRepository quizRepository;

    @Override
    public void run(String... args) {
        if (quizRepository.count() > 0) {
            log.info("Quizzes already exist, skipping seed");
            return;
        }

        log.info("Seeding database with sample quizzes...");

        seedJavaQuiz();
        seedSqlQuiz();
        seedStatisticsQuiz();

        log.info("Database seeding completed");
    }

    private void seedJavaQuiz() {
        Quiz quiz = Quiz.builder()
            .courseId(1L)
            .title("Introduction à Java")
            .difficulty(Difficulty.MEDIUM)
            .durationMin(15)
            .build();

        quiz.addQuestion(Question.builder()
            .text("Quelle est la différence entre == et .equals() en Java?")
            .options(Arrays.asList(
                "== compare les références, .equals() compare les valeurs",
                ".equals() compare les références, == compare les valeurs",
                "Aucune différence",
                "Les deux comparent toujours les valeurs"
            ))
            .correctAnswer("== compare les références, .equals() compare les valeurs")
            .build());

        quiz.addQuestion(Question.builder()
            .text("Quel mot-clé permet de créer une classe qui ne peut pas être instanciée?")
            .options(Arrays.asList("abstract", "static", "final", "private"))
            .correctAnswer("abstract")
            .build());

        quiz.addQuestion(Question.builder()
            .text("Quelle méthode doit obligatoirement être définie dans une classe Thread?")
            .options(Arrays.asList("run()", "start()", "execute()", "init()"))
            .correctAnswer("run()")
            .build());

        quiz.addQuestion(Question.builder()
            .text("Quel est le résultat de 10 / 3 en Java?")
            .options(Arrays.asList("3", "3.33", "3.333333", "Erreur de compilation"))
            .correctAnswer("3")
            .build());

        quizRepository.save(quiz);
        log.info("Java quiz seeded");
    }

    private void seedSqlQuiz() {
        Quiz quiz = Quiz.builder()
            .courseId(1L)
            .title("Bases de données SQL")
            .difficulty(Difficulty.EASY)
            .durationMin(10)
            .build();

        quiz.addQuestion(Question.builder()
            .text("Quelle commande SQL permet de récupérer des données?")
            .options(Arrays.asList("SELECT", "GET", "FETCH", "RETRIEVE"))
            .correctAnswer("SELECT")
            .build());

        quiz.addQuestion(Question.builder()
            .text("Quelle clause permet de filtrer les résultats d'une requête?")
            .options(Arrays.asList("WHERE", "FILTER", "HAVING", "IF"))
            .correctAnswer("WHERE")
            .build());

        quiz.addQuestion(Question.builder()
            .text("Quelle commande permet de supprimer une table?")
            .options(Arrays.asList("DROP TABLE", "DELETE TABLE", "REMOVE TABLE", "DESTROY TABLE"))
            .correctAnswer("DROP TABLE")
            .build());

        quiz.addQuestion(Question.builder()
            .text("Quelle jointure retourne toutes les lignes de la table de gauche?")
            .options(Arrays.asList("LEFT JOIN", "RIGHT JOIN", "INNER JOIN", "OUTER JOIN"))
            .correctAnswer("LEFT JOIN")
            .build());

        quiz.addQuestion(Question.builder()
            .text("Quelle contrainte garantit l'unicité d'une colonne?")
            .options(Arrays.asList("UNIQUE", "PRIMARY KEY", "DISTINCT", "NOT NULL"))
            .correctAnswer("UNIQUE")
            .build());

        quizRepository.save(quiz);
        log.info("SQL quiz seeded");
    }

    private void seedStatisticsQuiz() {
        Quiz quiz = Quiz.builder()
            .courseId(2L)
            .title("Statistiques descriptives")
            .difficulty(Difficulty.HARD)
            .durationMin(20)
            .build();

        quiz.addQuestion(Question.builder()
            .text("Quelle mesure représente la valeur centrale d'un ensemble de données?")
            .options(Arrays.asList("Moyenne", "Écart-type", "Variance", "Coefficient de variation"))
            .correctAnswer("Moyenne")
            .build());

        quiz.addQuestion(Question.builder()
            .text("Quel est le symbole de l'écart-type dans une population?")
            .options(Arrays.asList("σ (sigma)", "μ (mu)", "ρ (rho)", "α (alpha)"))
            .correctAnswer("σ (sigma)")
            .build());

        quiz.addQuestion(Question.builder()
            .text("Dans une distribution normale, quel pourcentage de données se trouve à ±1 écart-type de la moyenne?")
            .options(Arrays.asList("68%", "95%", "99.7%", "50%"))
            .correctAnswer("68%")
            .build());

        quiz.addQuestion(Question.builder()
            .text("Quelle mesure de dispersion est la plus sensible aux valeurs extrêmes?")
            .options(Arrays.asList("Variance", "Intervalle interquartile", "Médiane", "Mode"))
            .correctAnswer("Variance")
            .build());

        quizRepository.save(quiz);
        log.info("Statistics quiz seeded");
    }
}
