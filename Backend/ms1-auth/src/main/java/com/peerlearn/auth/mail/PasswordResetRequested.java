package com.peerlearn.auth.mail;

public record PasswordResetRequested(String email, String fullName, String token, String tokenHash) {

    /** Le lien secret ne doit pas apparaitre dans les journaux. */
    @Override
    public String toString() {
        return "PasswordResetRequested[email=" + email + "]";
    }
}
