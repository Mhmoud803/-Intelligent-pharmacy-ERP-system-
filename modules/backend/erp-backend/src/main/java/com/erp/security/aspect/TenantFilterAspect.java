package com.erp.security.aspect;

import com.erp.security.context.TenantContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.hibernate.Session;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Aspect
@Component
public class TenantFilterAspect {

    @PersistenceContext
    private EntityManager entityManager;

    /**
     * Intercepts all calls to any Service method.
     * If the method or class is NOT annotated with @BypassTenantFilter,
     * it attempts to activate the Hibernate "tenantFilter".
     */
    @Before("execution(* com.erp..*Service.*(..)) " +
            "&& !@annotation(com.erp.security.annotation.BypassTenantFilter) " +
            "&& !@target(com.erp.security.annotation.BypassTenantFilter)")
    public void enableTenantFilter() {
        UUID locationId = TenantContext.getLocationId();
        
        // Only enable if there is a bound tenant (global roles might have null)
        if (locationId != null) {
            Session session = entityManager.unwrap(Session.class);
            session.enableFilter("tenantFilter").setParameter("locationId", locationId);
        }
    }
}
