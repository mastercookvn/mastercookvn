# HTTP access logging

## Intent

Make successful and failed HTTP requests visible, including expected 400 responses
that do not produce application error logs.

## Approaches

- An application filter would put summaries in the application console but needs
  custom request-lifecycle handling and tests.
- The user selected built-in Tomcat access-log files instead: no custom Java code
  or dependency, and logging includes requests rejected before controllers.

## Small design

Enable access logs in the `api` and `api-review` profiles. Write dated
`access.YYYY-MM-DD.log` files under `${user.dir}/logs`, independently of Tomcat's
temporary base directory. Flush after each request and retain seven days.

Record timestamp, HTTP method, URL path, final response status, response bytes,
and elapsed milliseconds. Do not record query strings, headers, cookies, bodies,
or authenticated identity. URL paths still contain resource identifiers, so these
files should be treated as operational data, not public output.

Do not change authentication, exception handling, or operator-only profiles.
Validate using a real HTTP server, not only MockMvc, because Tomcat writes the logs.
