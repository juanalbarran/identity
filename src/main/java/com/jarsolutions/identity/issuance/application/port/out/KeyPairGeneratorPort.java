package com.jarsolutions.identity.issuance.application.port.out;

import com.jarsolutions.identity.issuance.domain.signingkey.KeyMaterial;

public interface KeyPairGeneratorPort {

    KeyMaterial generate();
}
