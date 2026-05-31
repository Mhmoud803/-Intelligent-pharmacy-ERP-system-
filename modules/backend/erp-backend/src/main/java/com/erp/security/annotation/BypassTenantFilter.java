package com.erp.security.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Indicates that the Tenant Filter should not be automatically enabled
 * for the annotated method or all methods within the annotated class.
 * Useful for global reporting or master data synchronization endpoints.
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface BypassTenantFilter {
}
