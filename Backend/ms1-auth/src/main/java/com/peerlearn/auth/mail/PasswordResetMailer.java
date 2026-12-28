package com.peerlearn.auth.mail;

import com.peerlearn.auth.repository.PasswordResetTokenRepository;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.util.HtmlUtils;

import java.nio.charset.StandardCharsets;

/** Envoie par SMTP le lien "mot de passe oublie". */
@Component
public class PasswordResetMailer {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetMailer.class);

    private final JavaMailSender mailSender;
    private final PasswordResetTokenRepository tokens;
    private final String from;
    private final String siteUrl;
    private final long validityMinutes;

    public PasswordResetMailer(
            JavaMailSender mailSender,
            PasswordResetTokenRepository tokens,
            @Value("${auth.mail.from}") String from,
            @Value("${auth.password-reset.site-url}") String siteUrl,
            @Value("${auth.password-reset.validity-minutes}") long validityMinutes
    ) {
        this.mailSender = mailSender;
        this.tokens = tokens;
        this.from = from;
        this.siteUrl = siteUrl;
        this.validityMinutes = validityMinutes;
    }

    /** Apres l'enregistrement en base, et sans faire attendre l'utilisateur. */
    @Async
    @TransactionalEventListener
    public void send(PasswordResetRequested request) {
        try {
            // apres le #, le navigateur n'envoie pas le lien secret au serveur : il n'est dans aucun journal
            String link = siteUrl + "/#/nouveau-mot-de-passe/" + request.token();
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(from, "PeerLearn");
            helper.setTo(request.email());
            helper.setSubject("Réinitialiser votre mot de passe PeerLearn");
            helper.setText(text(request.fullName(), link), html(request.fullName(), link));
            mailSender.send(message);
            log.info("Password reset email sent");
        } catch (Exception e) {
            log.error("Password reset email could not be sent: {}", e.getMessage());
            // l'utilisateur peut refaire une demande tout de suite
            tokens.deleteByTokenHash(request.tokenHash());
        }
    }

    private String text(String fullName, String link) {
        return """
                %s

                Vous avez demandé un nouveau mot de passe pour PeerLearn. Ouvrez ce lien pour le choisir :
                %s

                Ce lien est valable %d minutes et ne sert qu'une fois.
                Si vous n'avez rien demandé, ignorez cet e-mail : votre mot de passe ne change pas.
                """.formatted(greeting(fullName), link, validityMinutes);
    }

    private String html(String fullName, String link) {
        return """
                <!doctype html>
                <html lang="fr">
                <body style="margin:0;padding:32px 16px;background:#f3f2f8;font-family:Arial,sans-serif;color:#17152e">
                  <div style="max-width:480px;margin:0 auto;padding:32px;background:#ffffff;border-radius:16px">
                    <p style="margin:0 0 24px;font-size:22px;font-weight:bold;color:#6d28d9">PeerLearn</p>
                    <p style="font-size:15px;line-height:1.6">%s</p>
                    <p style="font-size:15px;line-height:1.6">Vous avez demandé un nouveau mot de passe. Cliquez sur le bouton pour le choisir.</p>
                    <p style="margin:28px 0"><a href="%s" style="display:inline-block;padding:14px 24px;background:#6d28d9;color:#ffffff;text-decoration:none;border-radius:10px;font-weight:bold">Choisir un nouveau mot de passe</a></p>
                    <p style="font-size:13px;line-height:1.6;color:#5f5d73">Ce lien est valable %d minutes et ne sert qu'une fois. Si vous n'avez rien demandé, ignorez cet e-mail : votre mot de passe ne change pas.</p>
                  </div>
                </body>
                </html>
                """.formatted(HtmlUtils.htmlEscape(greeting(fullName), StandardCharsets.UTF_8.name()), link, validityMinutes);
    }

    private String greeting(String fullName) {
        return fullName == null || fullName.isBlank() ? "Bonjour," : "Bonjour " + fullName + ",";
    }
}
