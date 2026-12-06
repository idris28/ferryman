# Fixture: spring-framework7

A Spring Boot 3.5.6 app using four Spring Framework 6 APIs that Framework 7 (Spring Boot 4) removed, each seen in
the 2026-12-03 bench (basta, oebs-fullmakt, petclinic-rest):

| Code | File |
| --- | --- |
| `org.springframework.orm.hibernate5.HibernateExceptionTranslator` | `WebConfig` |
| `PathMatchConfigurer.setUseTrailingSlashMatch(true)` | `WebConfig` |
| `new ContentCachingRequestWrapper(request)` | `RequestLoggingFilter` |
| `HttpHeaders.entrySet()` | `RequestLoggingFilter` |

Five tests (`FrameworkBehaviourTest`) pin the behaviour that has to survive: `/items/` still answers like `/items`,
the audit log keeps request bodies and only `X-` headers, and an exception translator is registered.

## What the recipe does (recorded, rewrite-spring 6.37.1, parent 4.2.0)

It leaves all four: 6 compile errors (`maven-output/spring-framework7-after-recipe.txt`). The SPRING_FRAMEWORK_7
guidance in `docs/failure-classes.md` (the JPA `HibernateExceptionTranslator`, a `UrlHandlerFilter` bean, the
two-argument wrapper with `Integer.MAX_VALUE`, `headerSet()`) makes it green with the tests unchanged
(`spring-framework7-fixed.txt`).
