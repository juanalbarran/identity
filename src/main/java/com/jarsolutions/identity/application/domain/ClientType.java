package com.jarsolutions.identity.application.domain;

/** Whether an application can keep a secret (a server) or not (a browser or mobile app). */
public enum ClientType {
    CONFIDENTIAL,
    PUBLIC
}
