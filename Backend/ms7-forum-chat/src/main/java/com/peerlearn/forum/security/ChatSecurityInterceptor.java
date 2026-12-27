package com.peerlearn.forum.security;

import com.peerlearn.forum.client.CourseGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.regex.Pattern;

/**
 * Un navigateur ne peut pas mettre le jeton dans la requete WebSocket : il l'envoie dans la trame
 * STOMP CONNECT (en-tete Authorization). Sans jeton valable, la connexion est refusee.
 */
@Component
@RequiredArgsConstructor
public class ChatSecurityInterceptor implements ChannelInterceptor {

    private static final Pattern SEND = Pattern.compile("/app/chat/\\d{1,18}");
    private static final Pattern SUBSCRIBE = Pattern.compile("/topic/chat/\\d{1,18}");

    private final JwtDecoder jwtDecoder;
    private final CurrentUserResolver users;
    private final CourseGateway courses;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }
        StompCommand command = accessor.getCommand();
        if (command == StompCommand.CONNECT || command == StompCommand.STOMP) {
            String authorization = accessor.getFirstNativeHeader("Authorization");
            CurrentUser user = authenticate(authorization);
            accessor.setUser(new UsernamePasswordAuthenticationToken(user, authorization,
                AuthorityUtils.createAuthorityList("ROLE_" + user.role())));
        } else if (command == StompCommand.SEND) {
            // sinon un client pourrait ecrire directement dans /topic avec une fausse identite
            check(accessor, SEND);
        } else if (command == StompCommand.SUBSCRIBE) {
            check(accessor, SUBSCRIBE);
        }
        return message;
    }

    private CurrentUser authenticate(String header) {
        if (header == null || !header.startsWith("Bearer ")) {
            throw new MessagingException("Authentication required");
        }
        CurrentUser user;
        try {
            user = users.fromJwt(jwtDecoder.decode(header.substring(7).trim()));
        } catch (JwtException e) {
            throw new MessagingException("Invalid token");
        }
        if (user.userId() == null || user.role() == null) {
            throw new MessagingException("The token carries no PeerLearn account");
        }
        return user;
    }

    private void check(StompHeaderAccessor accessor, Pattern allowed) {
        String destination = accessor.getDestination();
        if (accessor.getUser() == null || destination == null || !allowed.matcher(destination).matches()) {
            throw new MessagingException("Destination not allowed");
        }
        checkCourse(accessor, Long.valueOf(destination.substring(destination.lastIndexOf('/') + 1)));
    }

    /** MS3 n'est interroge qu'une fois par cours et par connexion, pas a chaque message. */
    private void checkCourse(StompHeaderAccessor accessor, Long courseId) {
        Map<String, Object> session = accessor.getSessionAttributes();
        String key = "course-" + courseId;
        if (session != null && session.containsKey(key)) {
            return;
        }
        String authorization = (String) ((Authentication) accessor.getUser()).getCredentials();
        if (!courses.courseExists(courseId, authorization)) {
            throw new MessagingException("Course not found with id: " + courseId);
        }
        if (session != null) {
            session.put(key, true);
        }
    }
}
