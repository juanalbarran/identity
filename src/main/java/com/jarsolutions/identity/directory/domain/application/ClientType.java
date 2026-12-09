package com.jarsolutions.identity.directory.domain.application;

/** Whether an application can keep a secret (a server) or not (a browser or mobile app). */
public enum ClientType {
    CONFIDENTIAL,
    PUBLIC
}
