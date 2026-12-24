# HTTP Access Logging Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Write safe summaries of successful and failed HTTP requests to access-log files.

**Architecture:** Use Tomcat's built-in access logging in the two web profiles.
No custom filter or application logging changes.

**Tech Stack:** Existing Spring Boot / embedded Tomcat and properties configuration.

**Spec:** `docs/superpowers/specs/2026-12-24-http-access-logging-design.md`

## Global Constraints

- No request/response bodies, headers, cookies, query strings, or authenticated identity.
- Preserve operator-only profiles and all authentication behavior.
- Seven-day retention; write immediately to `${user.dir}/logs`.
- Do not commit without a user request.

## Review Focus

- Expected 400 responses must appear just like successful responses.
- Security-rejected requests must appear without exposing credentials.
- Query strings and sensitive headers must not appear.
- The path must not depend on a temporary Tomcat directory.
- Both web profiles must enable the same configuration.

### Task 1: Enable and verify access-log files

**Files:**

- Modify: `backend/src/main/resources/application-api.properties`
- Modify: `backend/src/main/resources/application-api-review.properties`
- Modify: `backend/README.md`

**Interfaces:** Existing `server.tomcat.accesslog.*` properties; no new Java API.

- [x] Check resolved Tomcat support for `%{ms}T` and current web-profile settings.
- [x] Enable logging with pattern `%t %m %U status=%s bytes=%B durationMs=%{ms}T`,
      absolute directory `${user.dir}/logs`, prefix `access`, suffix `.log`,
      unbuffered output, and seven-day retention in both profiles.
- [x] Document the location, restart requirement, viewing command, and privacy limits.
- [x] Start the DB-free review server on a separate loopback port; send real success,
      invalid-body 400, and rejected requests with synthetic secrets in query/header data.
      Assert statuses are logged and synthetic secrets are absent.
- [ ] Run backend format/check and affected Markdown formatting checks. Review the diff.
