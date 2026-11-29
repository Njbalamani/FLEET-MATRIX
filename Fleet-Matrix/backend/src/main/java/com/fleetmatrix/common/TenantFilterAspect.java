package com.fleetmatrix.common;

import jakarta.persistence.EntityManager;
import java.lang.reflect.Method;
import java.util.UUID;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.hibernate.Session;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Aspect
@Component
@Order(2)
public class TenantFilterAspect {

    private final EntityManager entityManager;

    public TenantFilterAspect(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Around("@annotation(transactional) || @within(transactional)")
    public Object applyTenantFilter(ProceedingJoinPoint joinPoint, Transactional transactional) throws Throwable {
        Session session = entityManager.unwrap(Session.class);
        if (isExempt(joinPoint)) {
            session.disableFilter(TenantFilter.FILTER_NAME);
            return joinPoint.proceed();
        }
        UUID tenantId = TenantContext.get().orElse(Ids.ZERO);
        session.enableFilter(TenantFilter.FILTER_NAME).setParameter("tenantId", tenantId);
        try {
            return joinPoint.proceed();
        } finally {
            TenantContext.clear();
        }
    }

    private boolean isExempt(ProceedingJoinPoint joinPoint) {
        Method method = ((MethodSignature) joinPoint.getSignature()).getMethod();
        return method.isAnnotationPresent(NoTenantFilter.class)
                || method.getDeclaringClass().isAnnotationPresent(NoTenantFilter.class)
                || joinPoint.getTarget().getClass().isAnnotationPresent(NoTenantFilter.class);
    }
}
