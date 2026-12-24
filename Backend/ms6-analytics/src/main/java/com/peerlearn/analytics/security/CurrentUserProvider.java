package com.peerlearn.analytics.security;

public interface CurrentUserProvider {
    Long getUserId();
    String getRole();
}
