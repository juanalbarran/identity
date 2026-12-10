package com.jarsolutions.identity.directory.infrastructure.in.web;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import com.jarsolutions.identity.directory.application.port.in.ApplicationSettingsCommand;
import com.jarsolutions.identity.directory.application.port.in.NewApplicationCommand;
import com.jarsolutions.identity.directory.domain.application.Application;
import com.jarsolutions.identity.directory.domain.application.ClientType;
import com.jarsolutions.identity.directory.domain.application.Protocol;

/**
 * The application page's fields, as typed. Redirect URIs are entered one per line. The
 * client type and protocol are kept as text, so an unknown value reads as "not chosen"
 * instead of failing the binding.
 */
class ApplicationForm {

    private String name;
    private String clientId;
    private String clientType = ClientType.CONFIDENTIAL.name();
    private String protocol = Protocol.OIDC.name();
    private boolean ssoEnabled;
    private String redirectUris;
    private String postLogoutRedirectUris;

    static ApplicationForm of(Application application) {
        ApplicationForm form = new ApplicationForm();
        form.name = application.name();
        form.clientId = application.clientId();
        form.clientType = application.clientType().name();
        form.protocol = application.protocol().name();
        form.ssoEnabled = application.ssoEnabled();
        form.redirectUris = lines(application.redirectUris());
        form.postLogoutRedirectUris = lines(application.postLogoutRedirectUris());
        return form;
    }

    NewApplicationCommand toNewCommand() {
        return new NewApplicationCommand(clientId, toSettingsCommand());
    }

    ApplicationSettingsCommand toSettingsCommand() {
        return new ApplicationSettingsCommand(name, parse(ClientType.class, clientType), parse(Protocol.class, protocol),
                ssoEnabled, split(redirectUris), split(postLogoutRedirectUris));
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String value) {
        return Arrays.stream(type.getEnumConstants())
                .filter(constant -> constant.name().equals(value))
                .findFirst()
                .orElse(null);
    }

    private static Set<String> split(String text) {
        return text == null ? Set.of() : Arrays.stream(text.split("\\R")).collect(Collectors.toSet());
    }

    private static String lines(Set<String> uris) {
        return uris.stream().sorted().collect(Collectors.joining("\n"));
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public String getClientType() {
        return clientType;
    }

    public void setClientType(String clientType) {
        this.clientType = clientType;
    }

    public String getProtocol() {
        return protocol;
    }

    public void setProtocol(String protocol) {
        this.protocol = protocol;
    }

    public boolean isSsoEnabled() {
        return ssoEnabled;
    }

    public void setSsoEnabled(boolean ssoEnabled) {
        this.ssoEnabled = ssoEnabled;
    }

    public String getRedirectUris() {
        return redirectUris;
    }

    public void setRedirectUris(String redirectUris) {
        this.redirectUris = redirectUris;
    }

    public String getPostLogoutRedirectUris() {
        return postLogoutRedirectUris;
    }

    public void setPostLogoutRedirectUris(String postLogoutRedirectUris) {
        this.postLogoutRedirectUris = postLogoutRedirectUris;
    }
}
