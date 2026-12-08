package com.jarsolutions.identity.signingkey.application.port.out;

import com.jarsolutions.identity.signingkey.domain.KeyMaterial;

public interface KeyPairGeneratorPort {

    KeyMaterial generate();
}
