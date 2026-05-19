package com.erp.odoo.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Odoo XML-RPC connection settings (prefix {@code odoo} in application.yml).
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "odoo")
public class OdooProperties {

    /** Base URL without trailing slash, e.g. {@code https://erp.example.com}. */
    private String url = "http://localhost:8069";

    private String db = "odoo";

    private String username = "admin";

    private String password = "admin";

    /**
     * Fallback {@code pos.session} id when the local receipt does not specify one.
     * Must reference an open session in Odoo POS.
     */
    private int defaultPosSessionId = 1;
}
