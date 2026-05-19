package com.erp.odoo.client;

import com.erp.odoo.config.OdooProperties;
import com.erp.odoo.exception.OdooRpcException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.xmlrpc.client.XmlRpcClient;
import org.apache.xmlrpc.client.XmlRpcClientConfigImpl;
import org.springframework.stereotype.Service;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Low-level Odoo XML-RPC client ({@code /xmlrpc/2/common} and {@code /xmlrpc/2/object}).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OdooClientService {

    private static final String COMMON_PATH = "/xmlrpc/2/common";
    private static final String OBJECT_PATH = "/xmlrpc/2/object";

    private final OdooProperties properties;

    private volatile Integer cachedUid;
    private final Object uidLock = new Object();

    /**
     * Authenticates against {@code common.authenticate} and caches the returned uid.
     */
    public int authenticate() {
        Integer uid = cachedUid;
        if (uid != null) {
            return uid;
        }
        synchronized (uidLock) {
            if (cachedUid != null) {
                return cachedUid;
            }
            try {
                XmlRpcClient client = xmlRpcClient(COMMON_PATH);
                Object result = client.execute(
                        "authenticate",
                        new Object[]{
                                properties.getDb(),
                                properties.getUsername(),
                                properties.getPassword(),
                                Collections.emptyMap()
                        }
                );
                int resolvedUid = resolveUid(result);
                cachedUid = resolvedUid;
                log.debug("Authenticated to Odoo as uid={}", resolvedUid);
                return resolvedUid;
            } catch (Exception e) {
                throw new OdooRpcException("Odoo authentication failed", e);
            }
        }
    }

    /**
     * Calls {@code execute_kw} on the object endpoint for CRUD/search operations.
     *
     * @param model  Odoo model name, e.g. {@code pos.order}
     * @param method Odoo method, e.g. {@code create}, {@code read}, {@code search}
     * @param args   positional arguments list (record values for {@code create}, etc.)
     * @return raw XML-RPC result (often {@link Integer} id or {@link Object[]} records)
     */
    public Object executeCommand(String model, String method, List<Object> args) {
        return executeCommand(model, method, args, Collections.emptyMap());
    }

    /**
     * Calls {@code execute_kw} with optional keyword arguments.
     */
    public Object executeCommand(String model, String method, List<Object> args, Map<String, Object> kwargs) {
        int uid = authenticate();
        try {
            XmlRpcClient client = xmlRpcClient(OBJECT_PATH);
            return client.execute(
                    "execute_kw",
                    new Object[]{
                            properties.getDb(),
                            uid,
                            properties.getPassword(),
                            model,
                            method,
                            args != null ? args : List.of(),
                            kwargs != null ? kwargs : Collections.emptyMap()
                    }
            );
        } catch (Exception e) {
            if (isLikelyAuthFailure(e)) {
                invalidateUid();
            }
            throw new OdooRpcException(
                    "Odoo execute_kw failed for " + model + "." + method, e);
        }
    }

    public void invalidateUid() {
        cachedUid = null;
    }

    private XmlRpcClient xmlRpcClient(String path) throws MalformedURLException {
        XmlRpcClientConfigImpl config = new XmlRpcClientConfigImpl();
        config.setServerURL(new URL(normalizeBaseUrl() + path));
        config.setEnabledForExtensions(true);
        config.setConnectionTimeout(30_000);
        config.setReplyTimeout(60_000);
        XmlRpcClient client = new XmlRpcClient();
        client.setConfig(config);
        return client;
    }

    private String normalizeBaseUrl() {
        String base = properties.getUrl();
        if (base == null || base.isBlank()) {
            throw new OdooRpcException("odoo.url is not configured");
        }
        return base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }

    private static int resolveUid(Object result) {
        if (result instanceof Integer intUid) {
            return intUid;
        }
        if (result instanceof Boolean || result == null) {
            throw new OdooRpcException("Odoo authentication rejected credentials");
        }
        if (result instanceof Number number) {
            return number.intValue();
        }
        throw new OdooRpcException("Unexpected authenticate response type: " + result.getClass().getName());
    }

    private static boolean isLikelyAuthFailure(Throwable e) {
        String message = e.getMessage();
        return message != null && message.toLowerCase().contains("access denied");
    }
}
