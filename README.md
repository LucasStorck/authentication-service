# Authentication Service

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4-brightgreen)
![License](https://img.shields.io/badge/license-MIT-blue)

A standalone authentication and authorization API built with Spring Boot and
Spring Security, issuing self-signed JWTs (RSA) for stateless, scope-based
access control. Built as a learning/portfolio project.

## Features

- User registration with bcrypt password hashing
- Login issuing a short-lived access token and a longer-lived refresh token
- Refresh-token flow to obtain a new access token without re-authenticating
- Stateless authorization via Spring Security's OAuth2 Resource Server,
  validating JWTs signed with an RSA key pair (no external identity provider)
- Role-based access control (`USER`, `SUPERUSER`) plus per-resource ownership
  checks, so a user can manage their own account but not someone else's
- Schema versioned with Liquibase
- OpenAPI/Swagger UI documentation

## Tech stack

- Java 21, Spring Boot 3.4
- Spring Security (OAuth2 Resource Server, JWT)
- Spring Data JPA + PostgreSQL
- Liquibase
- springdoc-openapi (Swagger UI)
- React + Vite + Tailwind CSS with neobrutalism.dev components (login, register and a protected home page)
- Docker & Docker Compose

## Architecture

```mermaid
classDiagram
    direction TB

    class UserDetailsService {
        <<interface>>
        +loadUserByUsername(String) UserDetails
    }

    class UserDetailsServiceImpl {
        -UserRepository userRepository
        +loadUserByUsername(String) UserDetails
    }

    class JwtService {
        -JwtEncoder jwtEncoder
        +generateAccessToken(User) String
        +generateRefreshToken(User) String
    }

    class TokenController {
        -JwtService jwtService
        -AuthenticationManager authManager
        -UserRepository userRepository
        +login(LoginRequestDto) ResponseEntity
        +refresh(RefreshRequestDto) ResponseEntity
    }

    class UserController {
        -UserRepository userRepository
        -RoleRepository roleRepository
        -BCryptPasswordEncoder passwordEncoder
        +createUser(CreateUserDto) ResponseEntity
        +updateUser(String, UpdateUserDto) ResponseEntity
        +deleteUser(String) ResponseEntity
    }

    class SecurityConfig {
        +securityFilterChain(HttpSecurity) SecurityFilterChain
        +authenticationManager(AuthConfig) AuthenticationManager
    }

    UserDetailsServiceImpl ..|> UserDetailsService : implements

    TokenController ..> JwtService
    TokenController ..> UserRepository
    UserController ..> UserRepository
    UserController ..> RoleRepository
    UserDetailsServiceImpl ..> UserRepository
    SecurityConfig ..> UserDetailsService
```

Access tokens (5 min TTL) carry the user's roles in a `scope` claim and are
validated on every request by Spring Security's resource server filter, so no
database lookup is needed to authorize a request. Refresh tokens (24h TTL)
only carry the user's identity; exchanging one for a new access token still
requires that the user exists. A `token_use` claim (`access` or `refresh`)
tells them apart and is checked when a token is decoded: protected endpoints
reject refresh tokens with 401, and `/api/refresh` rejects anything but a
refresh token.

## API

| Method | Path                 | Auth                    | Description                          |
|--------|----------------------|--------------------------|---------------------------------------|
| POST   | `/api/user`          | Public                  | Register a new user                   |
| POST   | `/api/login`         | Public                  | Authenticate, receive access + refresh tokens |
| POST   | `/api/refresh`       | Public                  | Exchange a refresh token for a new access token |
| GET    | `/api/user`          | `SUPERUSER`              | List all users                        |
| GET    | `/api/user/{username}` | Owner or `SUPERUSER`   | Get a single user                     |
| PUT    | `/api/user/{username}` | Owner or `SUPERUSER`   | Update a user                         |
| DELETE | `/api/user/{username}` | Owner or `SUPERUSER`   | Delete a user                         |

Full request/response schemas are available via Swagger UI once the app is
running, at `/swagger-ui.html`.

```bash
# Register
curl -X POST localhost:8080/api/user \
  -H "Content-Type: application/json" \
  -d '{"username":"lucas","email":"lucas@example.com","password":"secret123"}'

# Log in
curl -X POST localhost:8080/api/login \
  -H "Content-Type: application/json" \
  -d '{"username":"lucas","password":"secret123"}'

# Call a protected endpoint
curl localhost:8080/api/user/lucas -H "Authorization: Bearer <accessToken>"
```

## Running locally

### 1. Generate an RSA key pair

The app signs and validates JWTs with an RSA key pair, provided via the
`JWT_PUBLIC_KEY`/`JWT_PRIVATE_KEY` environment variables.

```bash
openssl genpkey -algorithm RSA -out app.key -outform PEM
openssl rsa -pubout -in app.key -out app.pub
```

### 2. Configure environment variables

Copy [`.env.example`](.env.example) to `.env` and fill in the Postgres
credentials and the two key files generated above.

```bash
cp .env.example .env
```

Each key can go on a single line, markers included (whitespace and line breaks
inside the PEM are ignored), e.g. with `tr -d '\r\n' < app.pub`.

### 3a. Run with Docker Compose

```bash
docker compose up -d --build
```

This starts Postgres, the API and the web UI together; migrations run
automatically on startup. The UI is served at http://localhost:4200 and proxies
`/api` to the backend.

Compose refuses to start if `POSTGRES_USER`, `POSTGRES_PASSWORD` or the JWT keys
are missing from `.env`, and the API waits for the database healthcheck before
starting.

### 3b. Run without Docker

Start Postgres yourself (or `docker compose up -d db`), export the same
variables from `.env` into your shell, then:

```bash
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

And, in another terminal, the frontend (dev server with `/api` proxied to
`localhost:8080`):

```bash
cd frontend
npm install
npm start
```

### Default superuser

With the `dev` Spring profile active, a `superuser` account is seeded on first
startup (see
[`SuperuserConfig`](backend/src/main/java/com/lucas/auth/configs/SuperuserConfig.java))
with a hardcoded password, purely to have a `SUPERUSER` account to test
admin-only endpoints with locally. `.env.example` sets
`SPRING_PROFILES_ACTIVE=dev`; without that profile nothing is seeded. Never
enable `dev` beyond your own machine.

The seed only creates the account; turning the profile off later doesn't delete
it from an existing database.

## Project structure

This is a monorepo: `backend/` (Spring Boot API) and `frontend/` (React + Tailwind).

```
backend/src/main/java/com/lucas/auth/
├── configs/        Spring Security, JWT keys, JPA auditing, Swagger, dev-seed data
├── controllers/     REST endpoints
├── dtos/            Request/response records (entities are never exposed directly)
├── entities/        JPA entities
├── exceptions/       Global exception handling
├── repositories/    Spring Data JPA repositories
└── services/        Business rules (auth, users, access policy), JWT issuing, UserDetailsService

frontend/src/
├── core/            API client (JWT), auth context, route guard
├── pages/           Login, register, home
└── components/ui/   neobrutalism.dev components
```

## License

MIT — see [LICENSE](LICENSE).

---

Built by [Lucas Storck](https://github.com/LucasStorck)
