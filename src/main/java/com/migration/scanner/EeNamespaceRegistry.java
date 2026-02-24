package com.migration.scanner;

import java.util.List;
import java.util.Set;

/**
 * Registry of javax.* packages that are Jakarta EE namespaces.
 *
 * <p>These are the packages that the Eclipse Transformer migrates from
 * {@code javax.*} to {@code jakarta.*} as part of the Jakarta EE 9+ migration.
 * SE packages (javax.crypto, javax.sql, javax.swing, etc.) are intentionally
 * excluded because the Transformer does not touch them.
 *
 * <p>The prefix list uses the internal JVM slash-separated form (e.g.
 * {@code javax/servlet}) so it can be matched directly against bytecode
 * descriptors without conversion.
 *
 * <p>Reference:
 * <a href="https://github.com/eclipse/transformer">Eclipse Transformer</a>
 * javax-to-jakarta rename rules.
 */
public final class EeNamespaceRegistry {

    /**
     * EE javax packages in dotted form, kept here for documentation and for
     * use in source-level checks.
     */
    public static final List<String> EE_PACKAGES_DOTTED = List.of(
            // Jakarta Activation (javax.activation -> jakarta.activation)
            "javax.activation",

            // Jakarta Annotations — EE annotations only; javax.annotation.processing is SE
            "javax.annotation",

            // Jakarta Batch
            "javax.batch",

            // Jakarta CDI: decorators, enterprise beans, events, inject, interceptors
            "javax.decorator",
            "javax.ejb",
            "javax.enterprise",
            "javax.inject",
            "javax.interceptor",

            // Jakarta Expression Language
            "javax.el",

            // Jakarta Faces (JSF)
            "javax.faces",

            // Jakarta Messaging (JMS)
            "javax.jms",

            // Jakarta JSON Processing / Jakarta JSON Binding
            "javax.json",

            // Jakarta Mail
            "javax.mail",

            // Jakarta Persistence (JPA)
            "javax.persistence",

            // Jakarta Connectors (JCA)
            "javax.resource",

            // Jakarta Security
            "javax.security.auth.message",
            "javax.security.enterprise",
            "javax.security.jacc",

            // Jakarta Servlet
            "javax.servlet",

            // Jakarta Transactions (JTA)
            "javax.transaction",

            // Jakarta Bean Validation
            "javax.validation",

            // Jakarta WebSocket
            "javax.websocket",

            // Jakarta RESTful Web Services (JAX-RS)
            "javax.ws.rs",

            // Jakarta XML Binding (JAXB)
            "javax.xml.bind",

            // Jakarta SOAP with Attachments
            "javax.xml.soap",

            // Jakarta XML Web Services (JAX-WS)
            "javax.xml.ws"
    );

    /**
     * Same list in the internal JVM slash-separated form.
     * Used for direct matching against bytecode class/type descriptors.
     */
    public static final List<String> EE_PREFIXES_SLASH = EE_PACKAGES_DOTTED.stream()
            .map(p -> p.replace('.', '/'))
            .toList();

    /**
     * SE javax packages that must NOT be flagged.
     * Provided for documentation purposes; the scanner does not use this
     * list directly — it simply only flags the EE list above.
     */
    public static final Set<String> SE_PACKAGES_DOTTED = Set.of(
            "javax.accessibility",
            "javax.annotation.processing",   // SE annotation processor API
            "javax.crypto",
            "javax.imageio",
            "javax.lang.model",
            "javax.management",
            "javax.naming",
            "javax.net",
            "javax.print",
            "javax.rmi",
            "javax.script",
            "javax.security.auth",            // SE auth (JAAS); .message is EE
            "javax.security.cert",
            "javax.security.sasl",
            "javax.sound",
            "javax.sql",
            "javax.swing",
            "javax.tools",
            "javax.xml"                       // SE XML (xpath, transform…); bind/soap/ws are EE
    );

    private EeNamespaceRegistry() {
        // utility class
    }

    /**
     * SE sub-packages that are children of an EE-flagged prefix but must NOT
     * be flagged themselves.
     *
     * <p>The only case today is {@code javax.annotation.processing}: the parent
     * package {@code javax.annotation} is EE (contains {@code @PostConstruct},
     * {@code @Resource}, etc.) but the {@code processing} sub-package belongs
     * to the SE annotation-processor API and is never touched by the Eclipse
     * Transformer.
     */
    private static final List<String> SE_EXCLUSION_PREFIXES_SLASH = List.of(
            "javax/annotation/processing"
    );

    /**
     * Returns {@code true} if the given internal class name (slash-form) or
     * type descriptor starts with one of the EE javax prefixes AND is not
     * overridden by a known SE exclusion.
     *
     * @param internalName internal JVM class name or descriptor fragment
     * @return {@code true} if it belongs to a Jakarta-EE-migrated namespace
     */
    public static boolean isEeNamespace(String internalName) {
        if (internalName == null || internalName.isBlank()) {
            return false;
        }
        // Check SE exclusions first — they take priority over the EE prefix list
        for (String exclusion : SE_EXCLUSION_PREFIXES_SLASH) {
            if (internalName.startsWith(exclusion + "/") || internalName.equals(exclusion)) {
                return false;
            }
        }
        for (String prefix : EE_PREFIXES_SLASH) {
            if (internalName.startsWith(prefix + "/") || internalName.equals(prefix)) {
                return true;
            }
        }
        return false;
    }
}
