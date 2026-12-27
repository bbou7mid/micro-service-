package com.peerlearn.profile;

import com.peerlearn.profile.event.SessionRatedEvent;
import com.peerlearn.profile.service.ProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Tests des 7 endpoints de la slide 16 (codes 200/201/400/404/409) et de la securite (401). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProfileControllerTest {

    @Autowired MockMvc mvc;
    @Autowired ProfileService service;

    private static MockHttpServletRequestBuilder asStudent(MockHttpServletRequestBuilder b, long accountId) {
        return b.header("X-User-Role", "STUDENT").header("X-User-Id", String.valueOf(accountId))
                .contentType(MediaType.APPLICATION_JSON);
    }

    /** Cree un profil via l'API et renvoie son id. */
    private long createProfile(long accountId, String fullName) throws Exception {
        String body = mvc.perform(asStudent(post("/api/profiles"), accountId)
                        .content("{\"accountId\":" + accountId + ",\"fullName\":\"" + fullName + "\",\"level\":\"L2\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return Long.parseLong(body.replaceAll(".*\"id\":(\\d+).*", "$1"));
    }

    // ---------------------------------------------------------------- POST /api/profiles

    @Test
    void create_returns201_withLocation() throws Exception {
        mvc.perform(asStudent(post("/api/profiles"), 1)
                        .content("{\"accountId\":1,\"fullName\":\"Sara Ben Ali\",\"level\":\"L2\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.accountId", is(1)))
                .andExpect(jsonPath("$.fullName", is("Sara Ben Ali")))
                .andExpect(jsonPath("$.rating", is(0.0)))
                .andExpect(jsonPath("$.ratingCount", is(0)))
                .andExpect(jsonPath("$.subjects", hasSize(0)))
                .andExpect(jsonPath("$.availabilities", hasSize(0)));
    }

    @Test
    void create_withoutAccountId_usesCallerAccount() throws Exception {
        mvc.perform(asStudent(post("/api/profiles"), 42).content("{\"fullName\":\"Omar\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accountId", is(42)));
    }

    @Test
    void create_blankFullName_returns400() throws Exception {
        mvc.perform(asStudent(post("/api/profiles"), 1).content("{\"accountId\":1,\"fullName\":\" \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void create_duplicateAccount_returns409() throws Exception {
        createProfile(7, "Lina");
        mvc.perform(asStudent(post("/api/profiles"), 7).content("{\"accountId\":7,\"fullName\":\"Lina bis\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void noIdentity_returns401() throws Exception {
        mvc.perform(get("/api/profiles/1")).andExpect(status().isUnauthorized());
    }

    // ---------------------------------------------------------------- GET / PUT /api/profiles/{id}

    @Test
    void get_returns200_then404() throws Exception {
        long id = createProfile(1, "Sara");
        mvc.perform(asStudent(get("/api/profiles/" + id), 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName", is("Sara")));
        mvc.perform(asStudent(get("/api/profiles/999999"), 1)).andExpect(status().isNotFound());
    }

    @Test
    void getByAccount_returns200_then404() throws Exception {
        long id = createProfile(5, "Mehdi");
        mvc.perform(asStudent(get("/api/profiles/by-account/5"), 5))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) id)));
        mvc.perform(asStudent(get("/api/profiles/by-account/999"), 5)).andExpect(status().isNotFound());
    }

    @Test
    void update_returns200_400_404() throws Exception {
        long id = createProfile(1, "Sara");
        mvc.perform(asStudent(put("/api/profiles/" + id), 1).content("{\"fullName\":\"Sara B.\",\"level\":\"L3\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName", is("Sara B.")))
                .andExpect(jsonPath("$.level", is("L3")));
        mvc.perform(asStudent(put("/api/profiles/" + id), 1).content("{\"fullName\":\"\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(asStudent(put("/api/profiles/999999"), 1).content("{\"fullName\":\"X\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void anotherStudentsProfile_isForbidden_exceptForAdmin() throws Exception {
        long id = createProfile(1, "Sara");
        String url = "/api/profiles/" + id;
        String name = "{\"fullName\":\"Pirate\"}";
        mvc.perform(asStudent(put(url), 2).content(name)).andExpect(status().isForbidden());
        mvc.perform(asStudent(post(url + "/subjects"), 2).content("{\"courseId\":10,\"type\":\"NEED\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(asStudent(post(url + "/availabilities"), 2)
                        .content("{\"dayOfWeek\":\"MONDAY\",\"startTime\":\"10:00\",\"endTime\":\"11:00\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(asStudent(post("/api/profiles"), 2).content("{\"accountId\":3,\"fullName\":\"Autre\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(asStudent(get(url), 2)).andExpect(status().isOk()).andExpect(jsonPath("$.fullName", is("Sara")));
        mvc.perform(put(url).header("X-User-Role", "ADMIN").header("X-User-Id", "9")
                .contentType(MediaType.APPLICATION_JSON).content("{\"fullName\":\"Sara B.\"}")).andExpect(status().isOk());
    }

    // ---------------------------------------------------------------- subjects

    @Test
    void addSubject_returns201_400_404() throws Exception {
        long id = createProfile(1, "Sara");
        mvc.perform(asStudent(post("/api/profiles/" + id + "/subjects"), 1)
                        .content("{\"courseId\":10,\"type\":\"STRENGTH\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.courseId", is(10)))
                .andExpect(jsonPath("$.type", is("STRENGTH")));
        // type inconnu -> 400
        mvc.perform(asStudent(post("/api/profiles/" + id + "/subjects"), 1)
                        .content("{\"courseId\":10,\"type\":\"WHATEVER\"}"))
                .andExpect(status().isBadRequest());
        // courseId manquant -> 400
        mvc.perform(asStudent(post("/api/profiles/" + id + "/subjects"), 1).content("{\"type\":\"NEED\"}"))
                .andExpect(status().isBadRequest());
        // profil inconnu -> 404
        mvc.perform(asStudent(post("/api/profiles/999999/subjects"), 1)
                        .content("{\"courseId\":10,\"type\":\"NEED\"}"))
                .andExpect(status().isNotFound());
        // la matiere apparait dans le profil
        mvc.perform(asStudent(get("/api/profiles/" + id), 1))
                .andExpect(jsonPath("$.subjects", hasSize(1)));
    }

    @Test
    void addSubject_twice_isIdempotent() throws Exception {
        long id = createProfile(1, "Sara");
        for (int i = 0; i < 2; i++) {
            mvc.perform(asStudent(post("/api/profiles/" + id + "/subjects"), 1)
                            .content("{\"courseId\":10,\"type\":\"NEED\"}"))
                    .andExpect(status().isCreated());
        }
        mvc.perform(asStudent(get("/api/profiles/" + id), 1)).andExpect(jsonPath("$.subjects", hasSize(1)));
    }

    // ---------------------------------------------------------------- availabilities

    @Test
    void addAvailability_returns201_400_404() throws Exception {
        long id = createProfile(1, "Sara");
        mvc.perform(asStudent(post("/api/profiles/" + id + "/availabilities"), 1)
                        .content("{\"dayOfWeek\":\"monday\",\"startTime\":\"14:00\",\"endTime\":\"16:00\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dayOfWeek", is("MONDAY")))
                .andExpect(jsonPath("$.startTime", startsWith("14:00")));
        // fin avant debut -> 400
        mvc.perform(asStudent(post("/api/profiles/" + id + "/availabilities"), 1)
                        .content("{\"dayOfWeek\":\"MONDAY\",\"startTime\":\"16:00\",\"endTime\":\"14:00\"}"))
                .andExpect(status().isBadRequest());
        // jour invalide -> 400
        mvc.perform(asStudent(post("/api/profiles/" + id + "/availabilities"), 1)
                        .content("{\"dayOfWeek\":\"FUNDAY\",\"startTime\":\"10:00\",\"endTime\":\"11:00\"}"))
                .andExpect(status().isBadRequest());
        // heure manquante -> 400
        mvc.perform(asStudent(post("/api/profiles/" + id + "/availabilities"), 1)
                        .content("{\"dayOfWeek\":\"MONDAY\",\"startTime\":\"10:00\"}"))
                .andExpect(status().isBadRequest());
        // profil inconnu -> 404
        mvc.perform(asStudent(post("/api/profiles/999999/availabilities"), 1)
                        .content("{\"dayOfWeek\":\"MONDAY\",\"startTime\":\"10:00\",\"endTime\":\"11:00\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(asStudent(get("/api/profiles/" + id), 1))
                .andExpect(jsonPath("$.availabilities", hasSize(1)));
    }

    // ---------------------------------------------------------------- tutors

    @Test
    void tutors_filteredByCourseAndSortedByRatingDesc() throws Exception {
        long a = createProfile(1, "Alice");   // STRENGTH cours 10, note 5
        long b = createProfile(2, "Bob");     // STRENGTH cours 10, note 3
        long c = createProfile(3, "Chloe");   // STRENGTH cours 10, note 4
        long d = createProfile(4, "Dora");    // NEED cours 10 -> exclue
        long e = createProfile(5, "Eli");     // STRENGTH cours 11 -> exclu
        long f = createProfile(6, "Farah");   // STRENGTH cours 10, jamais notee -> en dernier

        Map<Long, Integer> accounts = Map.of(a, 1, b, 2, c, 3, f, 6);
        for (long id : accounts.keySet()) {
            mvc.perform(asStudent(post("/api/profiles/" + id + "/subjects"), accounts.get(id))
                    .content("{\"courseId\":10,\"type\":\"STRENGTH\"}")).andExpect(status().isCreated());
        }
        mvc.perform(asStudent(post("/api/profiles/" + d + "/subjects"), 4)
                .content("{\"courseId\":10,\"type\":\"NEED\"}")).andExpect(status().isCreated());
        mvc.perform(asStudent(post("/api/profiles/" + e + "/subjects"), 5)
                .content("{\"courseId\":11,\"type\":\"STRENGTH\"}")).andExpect(status().isCreated());

        service.applySessionRated(new SessionRatedEvent(1L, a, 5, null));
        service.applySessionRated(new SessionRatedEvent(2L, b, 3, null));
        service.applySessionRated(new SessionRatedEvent(3L, c, 4, null));

        mvc.perform(asStudent(get("/api/profiles/tutors?courseId=10"), 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].fullName", is("Alice")))
                .andExpect(jsonPath("$[1].fullName", is("Chloe")))
                .andExpect(jsonPath("$[2].fullName", is("Bob")))
                .andExpect(jsonPath("$[3].fullName", is("Farah")));
    }

    @Test
    void tutors_unknownCourse_returnsEmptyList200() throws Exception {
        mvc.perform(asStudent(get("/api/profiles/tutors?courseId=12345"), 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void tutors_missingCourseId_returns400() throws Exception {
        mvc.perform(asStudent(get("/api/profiles/tutors"), 1)).andExpect(status().isBadRequest());
    }

    // ---------------------------------------------------------------- reputation

    @Test
    void reputation_returns200_then404() throws Exception {
        long id = createProfile(1, "Sara");
        service.applySessionRated(new SessionRatedEvent(1L, id, 5, null));
        service.applySessionRated(new SessionRatedEvent(2L, id, 4, null));
        mvc.perform(asStudent(get("/api/profiles/" + id + "/reputation"), 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileId", is((int) id)))
                .andExpect(jsonPath("$.rating", is(4.5)))
                .andExpect(jsonPath("$.ratingCount", is(2)));
        mvc.perform(asStudent(get("/api/profiles/999999/reputation"), 1)).andExpect(status().isNotFound());
    }
}
