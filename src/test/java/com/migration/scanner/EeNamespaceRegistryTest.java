package com.migration.scanner;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EeNamespaceRegistryTest {

    // ---- EE namespaces that MUST be flagged ----------------------------------

    @Test
    void flagsServlet() {
        assertTrue(EeNamespaceRegistry.isEeNamespace("javax/servlet/http/HttpServletRequest"));
    }

    @Test
    void flagsPersistence() {
        assertTrue(EeNamespaceRegistry.isEeNamespace("javax/persistence/Entity"));
    }

    @Test
    void flagsTransaction() {
        assertTrue(EeNamespaceRegistry.isEeNamespace("javax/transaction/Transactional"));
    }

    @Test
    void flagsValidation() {
        assertTrue(EeNamespaceRegistry.isEeNamespace("javax/validation/constraints/NotNull"));
    }

    @Test
    void flagsWsRs() {
        assertTrue(EeNamespaceRegistry.isEeNamespace("javax/ws/rs/GET"));
    }

    @Test
    void flagsXmlBind() {
        assertTrue(EeNamespaceRegistry.isEeNamespace("javax/xml/bind/annotation/XmlRootElement"));
    }

    @Test
    void flagsEjb() {
        assertTrue(EeNamespaceRegistry.isEeNamespace("javax/ejb/Stateless"));
    }

    @Test
    void flagsInject() {
        assertTrue(EeNamespaceRegistry.isEeNamespace("javax/inject/Inject"));
    }

    @Test
    void flagsAnnotation() {
        // javax.annotation is EE (e.g. @PostConstruct, @Resource, @ManagedBean)
        assertTrue(EeNamespaceRegistry.isEeNamespace("javax/annotation/PostConstruct"));
    }

    @Test
    void flagsSecurityAuthMessage() {
        assertTrue(EeNamespaceRegistry.isEeNamespace("javax/security/auth/message/MessageInfo"));
    }

    @Test
    void flagsWebSocket() {
        assertTrue(EeNamespaceRegistry.isEeNamespace("javax/websocket/Session"));
    }

    @Test
    void flagsJson() {
        assertTrue(EeNamespaceRegistry.isEeNamespace("javax/json/JsonObject"));
    }

    @Test
    void flagsMail() {
        assertTrue(EeNamespaceRegistry.isEeNamespace("javax/mail/Session"));
    }

    // ---- SE namespaces that must NOT be flagged -----------------------------

    @Test
    void ignoresSql() {
        assertFalse(EeNamespaceRegistry.isEeNamespace("javax/sql/DataSource"));
    }

    @Test
    void ignoresCrypto() {
        assertFalse(EeNamespaceRegistry.isEeNamespace("javax/crypto/SecretKey"));
    }

    @Test
    void ignoresSwing() {
        assertFalse(EeNamespaceRegistry.isEeNamespace("javax/swing/JFrame"));
    }

    @Test
    void ignoresNet() {
        assertFalse(EeNamespaceRegistry.isEeNamespace("javax/net/ssl/SSLContext"));
    }

    @Test
    void ignoresNaming() {
        assertFalse(EeNamespaceRegistry.isEeNamespace("javax/naming/InitialContext"));
    }

    @Test
    void ignoresManagement() {
        assertFalse(EeNamespaceRegistry.isEeNamespace("javax/management/MBeanServer"));
    }

    @Test
    void ignoresXmlTransform() {
        // javax.xml (SE transform, xpath…) — NOT the same as javax.xml.bind/soap/ws
        assertFalse(EeNamespaceRegistry.isEeNamespace("javax/xml/transform/Transformer"));
    }

    @Test
    void ignoresAnnotationProcessing() {
        // javax.annotation.processing is SE — must not be confused with javax.annotation (EE)
        assertFalse(EeNamespaceRegistry.isEeNamespace("javax/annotation/processing/Processor"));
    }

    @Test
    void ignoresSecurityAuthCore() {
        // javax.security.auth (JAAS) is SE; only .message is EE
        assertFalse(EeNamespaceRegistry.isEeNamespace("javax/security/auth/Subject"));
    }

    @Test
    void ignoresNullAndBlank() {
        assertFalse(EeNamespaceRegistry.isEeNamespace(null));
        assertFalse(EeNamespaceRegistry.isEeNamespace(""));
        assertFalse(EeNamespaceRegistry.isEeNamespace("   "));
    }
}
