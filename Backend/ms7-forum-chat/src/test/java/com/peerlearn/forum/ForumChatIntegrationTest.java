package com.peerlearn.forum;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.peerlearn.forum.client.CourseGateway;
import com.peerlearn.forum.dto.event.PostCreatedEvent;
import com.peerlearn.forum.messaging.PostEventPublisher;
import com.peerlearn.forum.messaging.PostEventRelay;
import com.peerlearn.forum.repository.QuestionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {"app.events.relay-delay-ms=3600000", "spring.profiles.active="})
class ForumChatIntegrationTest {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7.0");

    @Autowired
    private TestRestTemplate http;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private QuestionRepository questions;
    @Autowired
    private PostEventRelay relay;
    @MockBean
    private CourseGateway courses;
    @MockBean
    private PostEventPublisher publisher;
    @LocalServerPort
    private int port;
    @Value("${auth.jwt.secret}")
    private String secret;

    @BeforeEach
    void setUp() {
        questions.deleteAll();
        when(courses.courseExists(anyLong())).thenReturn(true);
        when(courses.courseExists(anyLong(), anyString())).thenReturn(true);
        http.getRestTemplate().setRequestFactory(new JdkClientHttpRequestFactory()); // PATCH
    }

    // ---- forum

    @Test
    void question_checksTokenRoleContentAndCourse() throws Exception {
        var valid = Map.of("title", "T", "content", "C", "courseId", 7);
        assertThat(status(HttpMethod.POST, "/api/forum/questions", valid, null, null)).isEqualTo(401);
        assertThat(status(HttpMethod.POST, "/api/forum/questions", valid, 1L, "ADMIN")).isEqualTo(403);
        assertThat(status(HttpMethod.POST, "/api/forum/questions",
            Map.of("title", " ", "content", "C", "courseId", 7), 1L, "STUDENT")).isEqualTo(400);
        when(courses.courseExists(7L)).thenReturn(false);
        assertThat(status(HttpMethod.POST, "/api/forum/questions", valid, 1L, "STUDENT")).isEqualTo(400);
    }

    @Test
    void list_filtersByCourse_andRejectsBadParameters() throws Exception {
        ask(1L);
        assertThat(call(HttpMethod.GET, "/api/forum/questions?courseId=7", null, 1L, "STUDENT")
            .getBody().get("totalElements").asInt()).isEqualTo(1);
        assertThat(call(HttpMethod.GET, "/api/forum/questions?courseId=8", null, 1L, "STUDENT")
            .getBody().get("totalElements").asInt()).isZero();
        assertThat(status(HttpMethod.GET, "/api/forum/questions?size=0", null, 1L, "STUDENT")).isEqualTo(400);
        assertThat(status(HttpMethod.GET, "/api/forum/questions?courseId=abc", null, 1L, "STUDENT")).isEqualTo(400);
    }

    @Test
    void vote_countsOncePerUser_evenWithSimultaneousClicks() throws Exception {
        String answer = answer(ask(1L), 2L);
        String url = "/api/forum/answers/" + answer + "/vote";
        ExecutorService pool = Executors.newFixedThreadPool(10);
        List<Integer> codes = new ArrayList<>();
        try {
            List<Callable<Integer>> clicks = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                clicks.add(() -> status(HttpMethod.POST, url, null, 3L, "STUDENT"));
            }
            for (Future<Integer> f : pool.invokeAll(clicks)) {
                codes.add(f.get());
            }
        } finally {
            pool.shutdown();
        }
        assertThat(codes).containsOnly(200, 409);
        assertThat(codes.stream().filter(c -> c == 200)).hasSize(1);
        assertThat(call(HttpMethod.POST, url, null, 4L, "TEACHER").getBody().get("votes").asInt()).isEqualTo(2);
        assertThat(status(HttpMethod.POST, "/api/forum/answers/inconnu/vote", null, 3L, "STUDENT")).isEqualTo(404);
    }

    @Test
    void vote_forOwnAnswer_isForbidden() throws Exception {
        String question = ask(1L);
        String url = "/api/forum/answers/" + answer(question, 2L) + "/vote";
        assertThat(status(HttpMethod.POST, url, null, 2L, "STUDENT")).isEqualTo(403);
        assertThat(call(HttpMethod.GET, "/api/forum/questions/" + question, null, 1L, "STUDENT")
            .getBody().get("answers").get(0).get("votes").asInt()).isZero();
    }

    @Test
    void accept_onlyByQuestionAuthor_andOnlyOneAnswer() throws Exception {
        String question = ask(1L);
        String first = answer(question, 2L);
        String second = answer(question, 3L);
        assertThat(status(HttpMethod.PATCH, "/api/forum/answers/" + first + "/accept", null, 2L, "STUDENT")).isEqualTo(403);
        assertThat(status(HttpMethod.PATCH, "/api/forum/answers/" + first + "/accept", null, 1L, "STUDENT")).isEqualTo(200);
        assertThat(status(HttpMethod.PATCH, "/api/forum/answers/" + second + "/accept", null, 1L, "STUDENT")).isEqualTo(200);
        JsonNode list = call(HttpMethod.GET, "/api/forum/questions/" + question, null, 1L, "STUDENT").getBody().get("answers");
        assertThat(list.get(0).get("id").asText()).isEqualTo(second);
        assertThat(list.get(0).get("accepted").asBoolean()).isTrue();
        assertThat(list.get(1).get("accepted").asBoolean()).isFalse();
    }

    @Test
    void delete_isReservedToTeacherAndAdmin() throws Exception {
        String question = ask(1L);
        String answer = answer(question, 2L);
        String url = "/api/forum/questions/" + question;
        assertThat(status(HttpMethod.DELETE, url, null, 1L, "STUDENT")).isEqualTo(403);
        assertThat(status(HttpMethod.DELETE, url, null, 9L, "TEACHER")).isEqualTo(204);
        assertThat(status(HttpMethod.GET, url, null, 1L, "STUDENT")).isEqualTo(404);
        assertThat(status(HttpMethod.POST, "/api/forum/answers/" + answer + "/vote", null, 3L, "STUDENT")).isEqualTo(404);
        assertThat(status(HttpMethod.DELETE, url, null, 9L, "ADMIN")).isEqualTo(404);
    }

    @Test
    void event_isKeptUntilTheBrokerConfirms() throws Exception {
        String question = ask(1L);
        doThrow(new IllegalStateException("broker down")).when(publisher).publish(any());
        relay.relay();
        assertThat(questions.findById(question).orElseThrow().isEventSent()).isFalse();
        doNothing().when(publisher).publish(any());
        relay.relay();
        relay.relay();
        assertThat(questions.findById(question).orElseThrow().isEventSent()).isTrue();
        verify(publisher, times(2)).publish(argThat((PostCreatedEvent e) ->
            e.postId().equals(question) && e.courseId() == 7 && e.authorId() == 1));
    }

    // ---- chat

    @Test
    void chat_broadcastsAndStores_withTheIdentityOfTheToken() throws Exception {
        BlockingQueue<JsonNode> received = new LinkedBlockingQueue<>();
        StompSession reader = connect(token(2L, "STUDENT", secret), new LinkedBlockingQueue<>());
        reader.subscribe("/topic/chat/42", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return JsonNode.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                received.add((JsonNode) payload);
            }
        });
        Thread.sleep(500);
        StompSession writer = connect(token(1L, "TEACHER", secret), new LinkedBlockingQueue<>());
        writer.send("/app/chat/42", Map.of("content", "Bonjour", "senderId", 999));
        JsonNode message = received.poll(5, TimeUnit.SECONDS);
        assertThat(message).isNotNull();
        assertThat(message.get("senderId").asLong()).isEqualTo(1);
        JsonNode history = call(HttpMethod.GET, "/api/forum/chat/42/messages", null, 2L, "STUDENT").getBody();
        assertThat(history).hasSize(1);
        assertThat(history.get(0).get("content").asText()).isEqualTo("Bonjour");
    }

    @Test
    void chat_refusesMissingAndForgedTokens() throws Exception {
        String forged = token(1L, "ADMIN", "une-autre-cle-de-plus-de-trente-deux-octets");
        assertThatThrownBy(() -> connect(null, new LinkedBlockingQueue<>())).isInstanceOf(Exception.class);
        assertThatThrownBy(() -> connect(forged, new LinkedBlockingQueue<>())).isInstanceOf(Exception.class);
    }

    @Test
    void chat_refusesWritingDirectlyInTheTopic() throws Exception {
        BlockingQueue<String> errors = new LinkedBlockingQueue<>();
        StompSession session = connect(token(1L, "STUDENT", secret), errors);
        session.send("/topic/chat/42", Map.of("content", "faux", "senderId", 5));
        assertThat(errors.poll(5, TimeUnit.SECONDS)).isNotNull();
    }

    @Test
    void chat_refusesUnknownCourse_forReadingAndWriting() throws Exception {
        when(courses.courseExists(eq(99L), anyString())).thenReturn(false);
        BlockingQueue<String> writing = new LinkedBlockingQueue<>();
        connect(token(1L, "STUDENT", secret), writing).send("/app/chat/99", Map.of("content", "Perdu"));
        assertThat(writing.poll(5, TimeUnit.SECONDS)).isNotNull();
        BlockingQueue<String> reading = new LinkedBlockingQueue<>();
        connect(token(1L, "STUDENT", secret), reading).subscribe("/topic/chat/99", new StompSessionHandlerAdapter() { });
        assertThat(reading.poll(5, TimeUnit.SECONDS)).isNotNull();
        assertThat(call(HttpMethod.GET, "/api/forum/chat/99/messages", null, 1L, "STUDENT").getBody()).isEmpty();
    }

    // ---- outils

    private String token(Long id, String role, String key) throws Exception {
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), new JWTClaimsSet.Builder()
            .subject("u" + id).claim("accountId", id).claim("role", role)
            .expirationTime(new Date(System.currentTimeMillis() + 60_000)).build());
        jwt.sign(new MACSigner(key));
        return jwt.serialize();
    }

    private ResponseEntity<JsonNode> call(HttpMethod method, String url, Object body, Long id, String role) throws Exception {
        HttpHeaders headers = new HttpHeaders();
        if (id != null) {
            headers.setBearerAuth(token(id, role, secret));
        }
        return http.exchange(url, method, new HttpEntity<>(body, headers), JsonNode.class);
    }

    private int status(HttpMethod method, String url, Object body, Long id, String role) throws Exception {
        return call(method, url, body, id, role).getStatusCode().value();
    }

    private String ask(Long author) throws Exception {
        var response = call(HttpMethod.POST, "/api/forum/questions",
            Map.of("title", "Boucle for", "content", "Comment faire ?", "courseId", 7), author, "STUDENT");
        assertThat(response.getStatusCode().value()).isEqualTo(201);
        return response.getBody().get("id").asText();
    }

    private String answer(String question, Long author) throws Exception {
        var response = call(HttpMethod.POST, "/api/forum/questions/" + question + "/answers",
            Map.of("content", "Voici"), author, "STUDENT");
        assertThat(response.getStatusCode().value()).isEqualTo(201);
        return response.getBody().get("id").asText();
    }

    private StompSession connect(String token, BlockingQueue<String> errors) throws Exception {
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        MappingJackson2MessageConverter converter = new MappingJackson2MessageConverter();
        converter.setObjectMapper(json);
        client.setMessageConverter(converter);
        StompHeaders headers = new StompHeaders();
        if (token != null) {
            headers.add("Authorization", "Bearer " + token);
        }
        return client.connectAsync("ws://localhost:" + port + "/ws", new WebSocketHttpHeaders(), headers,
            new StompSessionHandlerAdapter() {
                @Override
                public void handleFrame(StompHeaders frame, Object payload) {
                    errors.add(String.valueOf(frame.getFirst("message")));
                }

                @Override
                public void handleTransportError(StompSession session, Throwable error) {
                    errors.add("closed");
                }
            }).get(5, TimeUnit.SECONDS);
    }
}
