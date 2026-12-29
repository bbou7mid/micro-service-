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

/** Envoie par SMTP le code "mot de passe oublie". Aucun lien : il se lit sur n'importe quel appareil. */
@Component
public class PasswordResetMailer {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetMailer.class);

    private final JavaMailSender mailSender;
    private final PasswordResetTokenRepository tokens;
    private final String from;
    private final long validityMinutes;

    public PasswordResetMailer(
            JavaMailSender mailSender,
            PasswordResetTokenRepository tokens,
            @Value("${auth.mail.from}") String from,
            @Value("${auth.password-reset.validity-minutes}") long validityMinutes
    ) {
        this.mailSender = mailSender;
        this.tokens = tokens;
        this.from = from;
        this.validityMinutes = validityMinutes;
    }

    /** Apres l'enregistrement en base, et sans faire attendre l'utilisateur. */
    @Async
    @TransactionalEventListener
    public void send(PasswordResetRequested request) {
        try {
            // en deux groupes de 4 chiffres : plus facile a recopier
            String code = request.code().substring(0, 4) + " " + request.code().substring(4);
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(from, "PeerLearn");
            helper.setTo(request.email());
            helper.setSubject("Votre code PeerLearn");
            helper.setText(text(request.fullName(), code), html(request.fullName(), code));
            mailSender.send(message);
            log.info("Password reset email sent");
        } catch (Exception e) {
            log.error("Password reset email could not be sent: {}", e.getMessage());
            // l'utilisateur peut refaire une demande tout de suite
            tokens.deleteByTokenHash(request.codeHash());
        }
    }

    private String text(String fullName, String code) {
        return """
                %s

                Vous avez demandé un nouveau mot de passe pour PeerLearn. Voici votre code :
                %s

                Écrivez-le sur la page PeerLearn où vous avez fait la demande. Il est valable %d minutes. Ne le donnez à personne.
                Si vous n'avez rien demandé, ignorez cet e-mail : votre mot de passe ne change pas.
                """.formatted(greeting(fullName), code, validityMinutes);
    }

    private String html(String fullName, String code) {
        return """
                <!doctype html>
                <html lang="fr">
                <body style="margin:0;padding:32px 16px;background:#f3f2f8;font-family:Arial,sans-serif;color:#17152e">
                  <div style="max-width:480px;margin:0 auto;padding:32px;background:#ffffff;border-radius:16px">
                    <p style="margin:0 0 24px;font-size:22px;font-weight:bold;color:#6d28d9">PeerLearn</p>
                    <p style="font-size:15px;line-height:1.6">%s</p>
                    <p style="font-size:15px;line-height:1.6">Vous avez demandé un nouveau mot de passe. Voici votre code :</p>
                    <p style="margin:28px 0;padding:18px;background:#f1ebfe;border-radius:12px;text-align:center;font-size:32px;font-weight:bold;letter-spacing:4px;color:#5b21b6">%s</p>
                    <p style="font-size:15px;line-height:1.6">Écrivez-le sur la page PeerLearn où vous avez fait la demande.</p>
                    <p style="font-size:13px;line-height:1.6;color:#5f5d73">Ce code est valable %d minutes. Ne le donnez à personne. Si vous n'avez rien demandé, ignorez cet e-mail : votre mot de passe ne change pas.</p>
                  </div>
                </body>
                </html>
                """.formatted(HtmlUtils.htmlEscape(greeting(fullName), StandardCharsets.UTF_8.name()), code, validityMinutes);
    }

    private String greeting(String fullName) {
        return fullName == null || fullName.isBlank() ? "Bonjour," : "Bonjour " + fullName + ",";
    }
}
