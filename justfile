mod report

docs-dev:
    pnpm -F @mastercookvn/docs dev

docs-build:
    pnpm -F @mastercookvn/docs build

format-docs:
    pnpm -F @mastercookvn/docs format

web-dev:
    pnpm -F @mastercookvn/web dev

web-format:
    pnpm -F @mastercookvn/web format

backend-dev:
    ./mvnw -B -ntp -pl backend spring-boot:run -Dspring-boot.run.profiles=api

backend-api-review:
    ./mvnw -B -ntp -pl backend spring-boot:run -Dspring-boot.run.profiles=api-review

backend-format:
    ./mvnw -B -ntp -pl backend spotless:apply

backend-lint:
    ./mvnw -B -ntp -pl backend pmd:check

backend-check:
    ./mvnw -B -ntp -pl backend -am verify
    node --test backend/src/test/js/*.test.mjs
