# Fixture: security7

A Spring Boot 3.5.6 app whose security config is written the Spring Security 5/6 way, which Security 7
(Spring Boot 4) no longer compiles. Three tests pin the access rules and must not change:

- `/public`: 200 without a login
- `/account`: 401 without a login
- `/admin`: 403 for a normal user (`@WithMockUser(roles = "USER")`)

## What the recipe does (recorded, rewrite-spring 6.37.1, parent 4.2.0)

**First version** (non-lambda DSL with `.and()` chains only): the recipe rewrote everything to the lambda DSL
(`authorizeHttpRequests(requests -> ...)`, `httpBasic(withDefaults())`, `csrf(csrf -> csrf.disable())`) and moved
`AutoConfigureMockMvc`. Green after Stage 1, 3 tests, nothing left to fix. Too easy, so the fixture was made harder.

**This version** adds Security 6.x APIs that Security 7 removed:

| Code | Security 7 | What the recipe did |
| --- | --- | --- |
| `.and()` chains, non-lambda DSL | removed | rewrote to the lambda DSL |
| `AntPathRequestMatcher` | removed (use `PathPatternRequestMatcher`) | left it: 5 compile errors |
| `new DaoAuthenticationProvider()` + `setUserDetailsService` | constructor takes the `UserDetailsService` | left it: 2 compile errors |
| `AuthorizationManager.check(...)` | removed, `authorize(...)` returns `AuthorizationResult` | renamed to `authorize` but kept the old signature: 2 compile errors |

Build after Stage 1: red, 9 compile errors (`src/test/resources/maven-output/security7-after-recipe.txt`).
Fixing them is SPRING_SECURITY_7 work for the fix loop, and the tests check that no rule became more open.
