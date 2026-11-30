# Participation Service

A small REST microservice for CityConnect. It stores activity sign-ups, respects the capacity of each activity and keeps a waiting list. When a confirmed registration is cancelled, the oldest waiting registration is promoted automatically.

## Rules

- A user can register for an activity only once.
- A registration is `CONFIRMED` while there are free spots, otherwise `WAITLISTED`.
- The capacity is sent with every registration request, because this service does not know the activities.
- Users and activities are only referenced by their ids. They live in the main application.

## API

| Method | Path | Success | Errors |
| --- | --- | --- | --- |
| POST | `/registrations` | 201, the created registration | 400 invalid input, 409 already registered |
| DELETE | `/registrations/{id}` | 204 | 404 not found |
| GET | `/activities/{activityId}/registrations` | 200, confirmed and waitlisted counts | |
| GET | `/users/{userId}/registrations` | 200, list of the user's registrations | |

Request body for `POST /registrations`:

```json
{
  "userId": "11111111-1111-1111-1111-111111111111",
  "activityId": "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
  "capacity": 2
}
```

Errors are returned as JSON with `status`, `message` and `timestamp`.

## Tech stack

Java 21, Spring Boot 4.0.10, Spring Web MVC, Spring Data JPA, Bean Validation, MySQL, Maven.

## Running

1. Start MySQL locally and set your username and password in `src/main/resources/application.properties`. The database `participation_db` is created automatically.
2. Start the service:
   ```
   ./mvnw spring-boot:run
   ```
3. It runs on http://localhost:8081.
4. If your MySQL user has a password, set it in the environment variable DB_PASSWORD

## Tests

```
./mvnw test
```

- Unit tests with Mockito for the registration service.
- API tests with MockMvc for the controller and the error handling.
- An integration test with the `test` profile, which uses an in-memory H2 database and runs the full registration flow.

Line coverage is about 88%.