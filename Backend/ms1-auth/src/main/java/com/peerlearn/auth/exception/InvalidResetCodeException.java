package com.peerlearn.auth.exception;

/** Le meme message pour un code faux, expire ou deja utilise. */
public class InvalidResetCodeException extends IllegalArgumentException {
    public InvalidResetCodeException() {
        super("This code is wrong or expired");
    }
}
