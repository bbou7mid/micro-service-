package com.esprit.peerlearn.assessment.controller;

import com.esprit.peerlearn.assessment.entity.QuizStart;
import com.esprit.peerlearn.assessment.repository.AttemptRepository;
import com.esprit.peerlearn.assessment.repository.QuizRepository;
import com.esprit.peerlearn.assessment.repository.QuizStartRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Date;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class QuizControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private QuizRepository quizRepository;
    @Autowired private AttemptRepository attemptRepository;
    @Autowired private QuizStartRepository quizStartRepository;
    @Value("${auth.jwt.secret}") private String secret;

    @BeforeEach
    void setUp() {
        attemptRepository.deleteAll();
        quizStartRepository.deleteAll();
        quizRepository.deleteAll();
    }

    @Test
    void createQuiz_byTeacher() throws Exception {
        create("Java", "EASY", "TEACHER").andExpect(status().isCreated())
            .andExpect(jsonPath("$.questions", hasSize(1)));
    }

    @Test
    void createQuiz_byStudent_isForbidden() throws Exception {
        create("Java", "EASY", "STUDENT").andExpect(status().isForbidden());
    }

    @Test
    void createQuiz_invalidInput() throws Exception {
        create("", "EASY", "TEACHER").andExpect(status().isBadRequest());
        create("Java", "INVALID", "TEACHER").andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message", containsString("EASY")));
    }

    @Test
    void withoutToken_orWithForgedHeaders_isUnauthorized() throws Exception {
        mockMvc.perform(get("/api/quizzes")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/quizzes").header("X-User-Role", "ADMIN").header("X-User-Id", "1"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void listQuizzes_withFilters() throws Exception {
        create("A", "EASY", "TEACHER");
        create("B", "HARD", "TEACHER");
        mockMvc.perform(get("/api/quizzes").param("courseId", "1").param("difficulty", "EASY")
                .header("Authorization", bearer("STUDENT", 42)))
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].title").value("A"));
    }

    @Test
    void getQuiz_hidesCorrectAnswer_andUnknownIs404() throws Exception {
        long id = newQuiz();
        open(id, 42).andExpect(status().isOk())
            .andExpect(jsonPath("$.questions[0].correctAnswer").doesNotExist());
        open(999, 42).andExpect(status().isNotFound());
    }

    @Test
    void attempt_isGraded_forTokenOwner_andOnlyOnce() throws Exception {
        long id = newQuiz();
        open(id, 42);
        submit(id, 42, "A").andExpect(status().isCreated())
            .andExpect(jsonPath("$.studentId").value(42))
            .andExpect(jsonPath("$.score").value(100.0))
            .andExpect(jsonPath("$.passed").value(true));
        submit(id, 42, "A").andExpect(status().isConflict());
    }

    @Test
    void attempt_withoutOpening_isConflict() throws Exception {
        submit(newQuiz(), 42, "A").andExpect(status().isConflict());
    }

    @Test
    void attempt_afterTimeLimit_isConflict_evenIfReopened() throws Exception {
        long id = newQuiz();
        quizStartRepository.save(new QuizStart(null, 42L, id, LocalDateTime.now().minusMinutes(15)));
        open(id, 42);
        submit(id, 42, "A").andExpect(status().isConflict())
            .andExpect(jsonPath("$.message", containsString("Time limit")));
    }

    @Test
    void attempt_duplicateQuestionId_isBadRequest() throws Exception {
        long id = newQuiz();
        open(id, 42);
        long q = questionId(id);
        post(id, 42, "{\"answers\":[{\"questionId\":" + q + ",\"answer\":\"A\"},{\"questionId\":" + q + ",\"answer\":\"B\"}]}")
            .andExpect(status().isBadRequest());
    }

    @Test
    void results_visibleToOwnerAndTeacher_only() throws Exception {
        long id = newQuiz();
        open(id, 42);
        submit(id, 42, "B").andExpect(jsonPath("$.passed").value(false));
        results(42, "STUDENT", 42).andExpect(status().isOk())
            .andExpect(jsonPath("$.attemptsCount").value(1));
        results(42, "TEACHER", 2).andExpect(status().isOk());
        results(42, "STUDENT", 43).andExpect(status().isForbidden());
        results(999, "TEACHER", 2).andExpect(status().isNotFound());
    }

    @Test
    void author_canUpdateAndDelete_othersCannot() throws Exception {
        long id = newQuiz();
        update(id, "TEACHER", 2).andExpect(status().isForbidden());
        update(id, "STUDENT", 1).andExpect(status().isForbidden());
        update(id, "TEACHER", 1).andExpect(status().isOk())
            .andExpect(jsonPath("$.title").value("Nouveau"))
            .andExpect(jsonPath("$.questions", hasSize(1)));
        remove(id, "TEACHER", 2).andExpect(status().isForbidden());
        remove(id, "ADMIN", 9).andExpect(status().isNoContent());
        remove(id, "ADMIN", 9).andExpect(status().isNotFound());
    }

    @Test
    void quizWithAttempts_cannotBeChanged() throws Exception {
        long id = newQuiz();
        open(id, 42);
        submit(id, 42, "A").andExpect(status().isCreated());
        update(id, "TEACHER", 1).andExpect(status().isConflict());
        remove(id, "TEACHER", 1).andExpect(status().isConflict());
    }

    @Test
    void list_tellsWhoCanEdit_andIfAnswered() throws Exception {
        long id = newQuiz();
        listAs("TEACHER", 1).andExpect(jsonPath("$[0].canEdit").value(true))
            .andExpect(jsonPath("$[0].answered").value(false));
        listAs("TEACHER", 2).andExpect(jsonPath("$[0].canEdit").value(false));
        listAs("STUDENT", 1).andExpect(jsonPath("$[0].canEdit").value(false));
        listAs("ADMIN", 9).andExpect(jsonPath("$[0].canEdit").value(true));
        open(id, 42);
        submit(id, 42, "A").andExpect(status().isCreated());
        listAs("TEACHER", 1).andExpect(jsonPath("$[0].answered").value(true));
    }

    @Test
    void list_isPaginatedOnlyWhenSizeIsGiven() throws Exception {
        newQuiz(); newQuiz(); newQuiz();
        list("").andExpect(jsonPath("$", hasSize(3)));
        list("?page=1&size=2").andExpect(jsonPath("$", hasSize(1)));
        list("?size=0").andExpect(status().isBadRequest());
    }

    @Test
    void sameStudentOpeningTwiceAtOnce_startsOneTimer() throws Exception {
        long id = newQuiz();
        var pool = java.util.concurrent.Executors.newFixedThreadPool(20);
        try {
            var calls = java.util.Collections.nCopies(20, (java.util.concurrent.Callable<Integer>)
                () -> open(id, 77).andReturn().getResponse().getStatus());
            for (var result : pool.invokeAll(calls)) {
                org.junit.jupiter.api.Assertions.assertEquals(200, result.get());
            }
        } finally {
            pool.shutdown();
        }
        org.junit.jupiter.api.Assertions.assertEquals(1, quizStartRepository.count());
    }

    @Test
    void optionsDifferingOnlyByCase_areRejected() throws Exception {
        createRaw("Java", "\"String\",\"string\"", "String").andExpect(status().isBadRequest());
    }

    @Test
    void tooLongTitle_orEmptyOption_isBadRequest() throws Exception {
        createRaw("x".repeat(300), "\"A\",\"B\"", "A").andExpect(status().isBadRequest());
        createRaw("Java", "\"A\",null", "A").andExpect(status().isBadRequest());
        createRaw("Java", "\"A\",\" \"", "A").andExpect(status().isBadRequest());
    }

    @Test
    void unknownUrl_andWrongMethod_areNotServerErrors() throws Exception {
        mockMvc.perform(get("/api/inconnu").header("Authorization", bearer("STUDENT", 1)))
            .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/quizzes").header("Authorization", bearer("TEACHER", 1)))
            .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void updatingQuiz_resetsStudentTimer() throws Exception {
        long id = newQuiz();
        open(id, 42);
        update(id, "TEACHER", 1).andExpect(status().isOk());
        org.junit.jupiter.api.Assertions.assertEquals(0, quizStartRepository.count());
    }

    private ResultActions createRaw(String title, String options, String correct) throws Exception {
        return mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/quizzes")
            .header("Authorization", bearer("TEACHER", 1))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"courseId\":1,\"title\":\"" + title + "\",\"difficulty\":\"EASY\",\"durationMin\":5,"
                + "\"questions\":[{\"text\":\"Q\",\"options\":[" + options + "],\"correctAnswer\":\"" + correct + "\"}]}"));
    }

    @Test
    void remainingSeconds_isGivenToStudentOnly() throws Exception {
        long id = newQuiz();
        open(id, 42).andExpect(jsonPath("$.remainingSeconds", greaterThan(0)));
        mockMvc.perform(get("/api/quizzes/{id}", id).header("Authorization", bearer("TEACHER", 1)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.remainingSeconds").doesNotExist());
    }

    private ResultActions listAs(String role, long caller) throws Exception {
        return mockMvc.perform(get("/api/quizzes").header("Authorization", bearer(role, caller)));
    }

    private ResultActions list(String query) throws Exception {
        return mockMvc.perform(get("/api/quizzes" + query).header("Authorization", bearer("STUDENT", 42)));
    }

    private ResultActions update(long id, String role, long caller) throws Exception {
        return mockMvc.perform(put("/api/quizzes/{id}", id)
            .header("Authorization", bearer(role, caller))
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"courseId":1,"title":"Nouveau","difficulty":"HARD","durationMin":5,
                 "questions":[{"text":"N?","options":["C","D"],"correctAnswer":"D"}]}
                """));
    }

    private ResultActions remove(long id, String role, long caller) throws Exception {
        return mockMvc.perform(delete("/api/quizzes/{id}", id).header("Authorization", bearer(role, caller)));
    }

    private String bearer(String role, long accountId) throws Exception {
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), new JWTClaimsSet.Builder()
            .claim("accountId", accountId).claim("role", role)
            .expirationTime(Date.from(Instant.now().plusSeconds(600))).build());
        jwt.sign(new MACSigner(secret.getBytes()));
        return "Bearer " + jwt.serialize();
    }

    private ResultActions create(String title, String difficulty, String role) throws Exception {
        return mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/quizzes")
            .header("Authorization", bearer(role, 1))
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"courseId":1,"title":"%s","difficulty":"%s","durationMin":10,
                 "questions":[{"text":"Q?","options":["A","B"],"correctAnswer":"A"}]}
                """.formatted(title, difficulty)));
    }

    private long newQuiz() throws Exception {
        String body = create("Quiz", "EASY", "TEACHER").andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("id").asLong();
    }

    private long questionId(long quizId) throws Exception {
        String body = open(quizId, 1000).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("questions").get(0).get("id").asLong();
    }

    private ResultActions open(long quizId, long student) throws Exception {
        return mockMvc.perform(get("/api/quizzes/{id}", quizId).header("Authorization", bearer("STUDENT", student)));
    }

    private ResultActions submit(long quizId, long student, String answer) throws Exception {
        return post(quizId, student,
            "{\"answers\":[{\"questionId\":" + questionId(quizId) + ",\"answer\":\"" + answer + "\"}]}");
    }

    private ResultActions post(long quizId, long student, String body) throws Exception {
        return mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
            .post("/api/quizzes/{id}/attempts", quizId)
            .header("Authorization", bearer("STUDENT", student))
            .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions results(long student, String role, long caller) throws Exception {
        return mockMvc.perform(get("/api/students/{id}/results", student).header("Authorization", bearer(role, caller)));
    }
}
