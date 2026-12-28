package com.peerlearn.auth;

import com.peerlearn.auth.entity.Account;
import com.peerlearn.auth.entity.PasswordResetToken;
import com.peerlearn.auth.entity.Role;
import com.peerlearn.auth.exception.IdentityProviderException;
import com.peerlearn.auth.idp.IdentityProviderClient;
import com.peerlearn.auth.repository.AccountRepository;
import com.peerlearn.auth.repository.PasswordResetTokenRepository;
import jakarta.mail.BodyPart;
import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PasswordResetTest {

    private static final String EMAIL = "reset.user@esprit.tn";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private AccountRepository accounts;
    @Autowired
    private PasswordResetTokenRepository tokens;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @MockBean
    private JavaMailSender mailSender;
    @SpyBean
    private IdentityProviderClient identityProvider;

    private Account account;

    @BeforeEach
    void setUp() {
        when(mailSender.createMimeMessage()).thenAnswer(i -> new MimeMessage((Session) null));
        account = accounts.save(new Account(UUID.randomUUID().toString(), EMAIL, "Reset <b>User</b>",
                passwordEncoder.encode("ancien123"), Role.STUDENT, true));
    }

    @AfterEach
    void cleanUp() {
        tokens.deleteAll();
        accounts.delete(account);
    }

    @Test
    void linkReceivedByEmail_changesThePassword_andWorksOnce() throws Exception {
        forgot(EMAIL.toUpperCase()).andExpect(status().isAccepted());
        String token = tokenFromEmail();

        reset(token, "nouveau123").andExpect(status().isNoContent());

        login("ancien123").andExpect(status().isUnauthorized());
        login("nouveau123").andExpect(status().isOk());
        verify(identityProvider).resetPassword(EMAIL, "nouveau123");
        reset(token, "encore1234").andExpect(status().isBadRequest());
        login("nouveau123").andExpect(status().isOk());
    }

    @Test
    void unknownOrDisabledAccount_getsTheSameAnswer_butNoEmail() throws Exception {
        account.setEnabled(false);
        account = accounts.save(account);

        forgot("personne@esprit.tn").andExpect(status().isAccepted()).andExpect(content().string(""));
        forgot(EMAIL).andExpect(status().isAccepted()).andExpect(content().string(""));

        assertThat(tokens.count()).isZero();
        verify(mailSender, after(300).never()).send(any(MimeMessage.class));
    }

    @Test
    void secondRequestInTheSameMinute_sendsNoOtherEmail() throws Exception {
        forgot(EMAIL).andExpect(status().isAccepted());
        forgot(EMAIL).andExpect(status().isAccepted());

        verify(mailSender, after(500).times(1)).send(any(MimeMessage.class));
    }

    @Test
    void newRequest_replacesTheOldLink() throws Exception {
        forgot(EMAIL);
        String oldToken = tokenFromEmail();
        PasswordResetToken saved = tokens.findById(account.getId()).orElseThrow();
        ReflectionTestUtils.setField(saved, "createdAt", LocalDateTime.now().minusMinutes(2));
        tokens.save(saved);

        forgot(EMAIL);
        verify(mailSender, timeout(5000).times(2)).send(any(MimeMessage.class));

        reset(oldToken, "nouveau123").andExpect(status().isBadRequest());
    }

    @Test
    void expiredWrongOrTooShort_isRefused() throws Exception {
        forgot(EMAIL);
        String token = tokenFromEmail();
        reset("faux-lien", "nouveau123").andExpect(status().isBadRequest());
        reset(token, "court").andExpect(status().isBadRequest());

        PasswordResetToken saved = tokens.findById(account.getId()).orElseThrow();
        ReflectionTestUtils.setField(saved, "expiresAt", LocalDateTime.now().minusSeconds(1));
        tokens.save(saved);
        reset(token, "nouveau123").andExpect(status().isBadRequest());

        login("ancien123").andExpect(status().isOk());
    }

    @Test
    void keycloakDown_changesNothing_andKeepsTheLink() throws Exception {
        forgot(EMAIL);
        String token = tokenFromEmail();
        doThrow(new IdentityProviderException("Keycloak down")).when(identityProvider).resetPassword(anyString(), anyString());

        reset(token, "nouveau123").andExpect(status().isBadGateway());

        login("ancien123").andExpect(status().isOk());
        doNothing().when(identityProvider).resetPassword(anyString(), anyString());
        reset(token, "nouveau123").andExpect(status().isNoContent());
    }

    @Test
    void mailServerDown_allowsAnImmediateNewRequest() throws Exception {
        doThrow(new MailSendException("SMTP down")).when(mailSender).send(any(MimeMessage.class));

        forgot(EMAIL).andExpect(status().isAccepted());

        verify(mailSender, timeout(5000)).send(any(MimeMessage.class));
        for (int i = 0; i < 50 && tokens.count() > 0; i++) {
            Thread.sleep(100);
        }
        assertThat(tokens.count()).isZero();
    }

    private String tokenFromEmail() throws Exception {
        ArgumentCaptor<MimeMessage> sent = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, timeout(5000)).send(sent.capture());
        sent.getValue().saveChanges();
        assertThat(sent.getValue().getAllRecipients()[0].toString()).isEqualTo(EMAIL);
        String text = read(sent.getValue().getContent());
        // le nom ecrit par l'utilisateur ne doit pas devenir du HTML
        assertThat(text).contains("&lt;b&gt;User");
        Matcher link = Pattern.compile("http://localhost:5173/#/nouveau-mot-de-passe/([\\w-]{43})").matcher(text);
        assertThat(link.find()).isTrue();
        return link.group(1);
    }

    private String read(Object part) throws Exception {
        if (!(part instanceof Multipart parts)) {
            return String.valueOf(part);
        }
        StringBuilder all = new StringBuilder();
        for (int i = 0; i < parts.getCount(); i++) {
            BodyPart body = parts.getBodyPart(i);
            all.append(read(body.getContent()));
        }
        return all.toString();
    }

    private ResultActions forgot(String email) throws Exception {
        return send("/api/auth/password/forgot", "{\"email\":\"" + email + "\"}");
    }

    private ResultActions reset(String token, String password) throws Exception {
        return send("/api/auth/password/reset", "{\"token\":\"" + token + "\",\"password\":\"" + password + "\"}");
    }

    private ResultActions login(String password) throws Exception {
        return send("/api/auth/login", "{\"email\":\"" + EMAIL + "\",\"password\":\"" + password + "\"}");
    }

    private ResultActions send(String url, String json) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
