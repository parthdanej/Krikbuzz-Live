# Krikbuzz Live — Copilot instructions

- Use Java 21 with Spring Boot for the backend, React with Vite for the frontend, and PostgreSQL for application data.
- Follow layered architecture: keep controllers thin, put business rules in services, and use DTOs for API requests and responses.
- Never store plain-text passwords. Enforce authentication and authorization on the backend; frontend route guards are not security controls.
- Keep AI API keys server-side in environment-based configuration. Never expose them in source, logs, API responses, or frontend `VITE_*` variables.
- Assign every delivery a strictly increasing sequence number and preserve its order across persistence, API responses, WebSocket events, and reconnect replay.
- Generate AI commentary asynchronously so it never delays live scoring or ball broadcasts.
- Derive match statistics only from verified database records. Refuse questions that cannot be answered from those records; never invent statistics.
- Preserve the required API contract, including routes, request/response DTOs, status codes, and authorization behavior.
- Preserve existing functionality when adding or changing features.
- Add or update tests for important behavior and edge cases. Run the relevant backend tests and frontend tests/build/lint after code changes, and report any checks that could not be run.
