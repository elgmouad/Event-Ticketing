# User Stories

See the [backlog overview](README.md). Each story follows the [issue template](../../.github/ISSUE_TEMPLATE/user_story.md).

## M1 - Definition and Architecture

<a id="us-01"></a>

### US-01: Document the business domain and use cases

As a **reviewer**, I want **a clear description of the problem, actors, rules and processes**, so that **I can judge whether the project has real business logic**.

**Priority:** Must · **Use cases:** All (definition) · **Business rules:** BR-01 to BR-14 · **Depends on:** None

**Acceptance criteria**

- [ ] The README describes the problem, the solution and the MVP scope
- [ ] Every use case has a description
- [ ] The use case and BPMN diagrams are visible on GitHub

**Technical tasks**

- [ ] Write the domain description
- [ ] Draw context, actor, use case, lifecycle and BPMN diagrams
- [ ] Check consistency between diagrams and text

<a id="us-02"></a>

### US-02: Document the cloud reference architecture

As a **reviewer**, I want **the NIST analysis, the architecture and the API specification**, so that **I can evaluate the design before implementation**.

**Priority:** Must · **Use cases:** - · **Business rules:** - · **Depends on:** US-01

**Acceptance criteria**

- [ ] NIST SP 800-145 and SP 500-292 are analysed, including current limitations
- [ ] Components, protocols and storage are shown in a diagram
- [ ] REST routes, verbs, payloads and response codes are specified

**Technical tasks**

- [ ] Write both NIST analyses
- [ ] Draw component, control plane and sequence diagrams
- [ ] Record architecture decisions
- [ ] Specify the REST API

<a id="us-03"></a>

### US-03: Organize the project workflow

As a **developer**, I want **templates, a backlog, milestones and a project board**, so that **work is planned and traceable**.

**Priority:** Must · **Use cases:** - · **Business rules:** - · **Depends on:** US-01, US-02

**Acceptance criteria**

- [ ] The issue and pull request templates exist in .github
- [ ] User stories are Issues labelled user-story and linked to a milestone
- [ ] The project board has a view grouped by milestone

**Technical tasks**

- [ ] Add the templates
- [ ] Write the backlog
- [ ] Create labels, milestones and Issues
- [ ] Create the project board and its views

## M2 - Core Application, Containers and CI

<a id="us-04"></a>

### US-04: Register an account

As a **visitor**, I want **to create an account**, so that **I can book tickets**.

**Priority:** Must · **Use cases:** UC-02 · **Business rules:** - · **Depends on:** US-06

**Acceptance criteria**

- [ ] Valid data creates an account with the CUSTOMER role
- [ ] An already registered email is refused with 409
- [ ] Invalid data is refused with 400
- [ ] The password is stored only as a salted hash

**Technical tasks**

- [ ] Create the user model and auth_db migration
- [ ] Implement POST /auth/register
- [ ] Write unit and integration tests
- [ ] Build the registration page

<a id="us-05"></a>

### US-05: Sign in and sign out

As an **account holder**, I want **to sign in and sign out securely**, so that **only I can use my account**.

**Priority:** Must · **Use cases:** UC-03 · **Business rules:** - · **Depends on:** US-04

**Acceptance criteria**

- [ ] Correct credentials return a short-lived access token and a refresh cookie
- [ ] Wrong credentials return a generic 401
- [ ] After sign out the refresh token cannot be used
- [ ] Protected endpoints return 401 without a valid token and 403 for a wrong role

**Technical tasks**

- [ ] Implement login, refresh, logout and the public key endpoint
- [ ] Create the administrator account at installation without a password in Git
- [ ] Configure token validation in services
- [ ] Build the sign-in page and route guards

<a id="us-06"></a>

### US-06: Set up the service foundation

As a **developer**, I want **service skeletons with configuration, discovery and a gateway**, so that **every business service is built the same way**.

**Priority:** Must · **Use cases:** - · **Business rules:** - · **Depends on:** US-02, ADR validation

**Acceptance criteria**

- [ ] config-service serves configuration from the separate repository
- [ ] Services register in discovery-service
- [ ] api-gateway routes requests according to the routing table
- [ ] Each service exposes a health endpoint

**Technical tasks**

- [ ] Validate the proposed architecture decisions
- [ ] Create the Maven projects and package structure
- [ ] Create the configuration repository
- [ ] Create the Angular application

<a id="us-07"></a>

### US-07: Request and approve the organizer role

As a **customer**, I want **to request the organizer role and have an administrator review it**, so that **only approved accounts can publish events**.

**Priority:** Should · **Use cases:** UC-08, UC-13 · **Business rules:** BR-13 · **Depends on:** US-05

**Acceptance criteria**

- [ ] A customer can have only one pending request
- [ ] Only an administrator can approve or reject it
- [ ] Approval adds the ORGANIZER role to the next access token
- [ ] A processed request cannot be processed again (409)

**Technical tasks**

- [ ] Implement the request and decision endpoints
- [ ] Write authorization tests
- [ ] Build the request form and the review page

<a id="us-08"></a>

### US-08: Create and publish an event

As an **organizer**, I want **to create, edit and publish an event with ticket categories**, so that **customers can discover it**.

**Priority:** Must · **Use cases:** UC-09, UC-10 · **Business rules:** BR-09, BR-11 · **Depends on:** US-05

**Acceptance criteria**

- [ ] Until US-07 is delivered, a demo organizer account can be provided by seed data
- [ ] A new event is a DRAFT
- [ ] Only the owner can edit or publish it
- [ ] Publication requires complete data and a future date
- [ ] An outdated version is refused with 412

**Technical tasks**

- [ ] Create the event model and event_db migration
- [ ] Implement create, update and publication endpoints
- [ ] Write ownership and validation tests
- [ ] Build the organizer pages

<a id="us-09"></a>

### US-09: Browse published events

As a **visitor**, I want **to list, search and open published events**, so that **I can choose an event**.

**Priority:** Must · **Use cases:** UC-01 · **Business rules:** BR-10 · **Depends on:** US-08

**Acceptance criteria**

- [ ] Only published events appear in the list
- [ ] Lists are paginated and searchable
- [ ] A draft of another user returns 404

**Technical tasks**

- [ ] Implement list and detail endpoints
- [ ] Build the catalogue and detail pages
- [ ] Write tests

<a id="us-10"></a>

### US-10: Hold tickets without overselling

As a **customer**, I want **to hold tickets for ten minutes**, so that **nobody takes my seats while I finish my booking**.

**Priority:** Must · **Use cases:** UC-04 · **Business rules:** BR-01, BR-02, BR-03, BR-04, BR-05 · **Depends on:** US-08

**Acceptance criteria**

- [ ] A hold covers 1 to 4 tickets of one category
- [ ] Event details show the remaining tickets through gateway composition
- [ ] Insufficient stock returns 409
- [ ] Concurrent requests never exceed capacity
- [ ] A second active hold is refused
- [ ] A repeated request with the same Idempotency-Key creates no second booking
- [ ] The booking history is recorded as events from the first version

**Technical tasks**

- [ ] Design stock, booking event store and outbox tables
- [ ] Provide the event data to booking-service (temporary synchronization until Kafka)
- [ ] Implement the atomic reservation
- [ ] Write a concurrency integration test
- [ ] Build the hold screen with countdown

<a id="us-11"></a>

### US-11: Expire unpaid holds

As a **customer**, I want **unfinished holds to expire automatically**, so that **unused tickets become available again**.

**Priority:** Must · **Use cases:** UC-14 · **Business rules:** BR-02 · **Depends on:** US-10

**Acceptance criteria**

- [ ] An overdue hold becomes EXPIRED and its tickets are released
- [ ] Running the job twice releases nothing twice
- [ ] A concurrent cancellation or confirmation stays consistent

**Technical tasks**

- [ ] Implement the scheduled job
- [ ] Add optimistic locking
- [ ] Write time and concurrency tests

<a id="us-12"></a>

### US-12: Manage my bookings

As a **customer**, I want **to see my bookings and cancel a hold or a free booking**, so that **I stay in control of my seats**.

**Priority:** Should · **Use cases:** UC-06, UC-07 · **Business rules:** BR-06, BR-08 · **Depends on:** US-10

**Acceptance criteria**

- [ ] A free booking is confirmed at checkout
- [ ] A customer sees only their own bookings
- [ ] Cancelling releases the tickets
- [ ] Cancellation is refused after the event starts

**Technical tasks**

- [ ] Implement list, detail, history, free checkout and cancellation
- [ ] Build the My bookings page
- [ ] Write ownership tests

<a id="us-13"></a>

### US-13: Run the application with containers

As a **developer**, I want **to start the whole application with one command**, so that **it runs the same way on any machine**.

**Priority:** Must · **Use cases:** - · **Business rules:** - · **Depends on:** US-06

**Acceptance criteria**

- [ ] Images use multi-stage builds and run as a non-root user
- [ ] compose.yaml defines isolated networks and persistent volumes
- [ ] .env.example lists variables and contains no secret
- [ ] Only the web entry point is published

**Technical tasks**

- [ ] Write the Dockerfiles
- [ ] Write compose.yaml and .env.example
- [ ] Test a clean start

<a id="us-14"></a>

### US-14: Verify every change with continuous integration

As a **developer**, I want **automated checks on every push and pull request to main**, so that **defects are detected early**.

**Priority:** Must · **Use cases:** - · **Business rules:** - · **Depends on:** US-13

**Acceptance criteria**

- [ ] Code and Dockerfiles are linted
- [ ] Unit and integration tests run
- [ ] Images are published to GHCR with a version or commit tag
- [ ] A failing check fails the workflow

**Technical tasks**

- [ ] Write ci.yml
- [ ] Configure linters
- [ ] Publish images only from trusted events

## M3 - Booking Events and Infrastructure as Code

<a id="us-18"></a>

### US-18: Provision the infrastructure with Terraform

As an **operator**, I want **to create and destroy the Azure infrastructure from code**, so that **environments are reproducible and costs are controlled**.

**Priority:** Must · **Use cases:** - · **Business rules:** - · **Depends on:** US-13, cloud quota check

**Acceptance criteria**

- [ ] Modules cover network, compute and persistence
- [ ] Remote state with locking is configured
- [ ] No state or tfvars file is committed
- [ ] A drift experiment and a destroy run are documented with evidence

**Technical tasks**

- [ ] Check quota and budget
- [ ] Write the Terraform modules
- [ ] Configure the remote state
- [ ] Run and document the drift experiment

## M4 - Resilience, Delivery and Security

<a id="us-15"></a>

### US-15: Pay for a booking

As a **customer**, I want **to pay for my held tickets with a simulated payment**, so that **my booking is confirmed**.

**Priority:** Must · **Use cases:** UC-05 · **Business rules:** BR-07, BR-14 · **Depends on:** US-10

**Acceptance criteria**

- [ ] Checkout returns 202 and the booking becomes PAYMENT_PENDING
- [ ] Success confirms the booking and refusal releases the tickets
- [ ] A redelivered message causes no second charge
- [ ] No card data is requested or stored

**Technical tasks**

- [ ] Add Kafka and the topics
- [ ] Implement payment-service and the provider simulator
- [ ] Implement the saga, outbox and idempotent consumers
- [ ] Write failure and duplicate-message tests

<a id="us-16"></a>

### US-16: Refund a payment

As a **customer**, I want **to be refunded when I cancel or when my payment succeeds too late**, so that **I never pay for a seat I do not get**.

**Priority:** Must · **Use cases:** UC-07, UC-15 · **Business rules:** BR-07, BR-08 · **Depends on:** US-15

**Acceptance criteria**

- [ ] Cancelling a paid booking leads to REFUND_PENDING then REFUNDED
- [ ] A late successful payment is refunded
- [ ] A payment is refunded only once
- [ ] A failed refund stays pending and is retried

**Technical tasks**

- [ ] Implement the refund command and events
- [ ] Write late-success and retry tests
- [ ] Show refund status in the interface

<a id="us-17"></a>

### US-17: Cancel an event

As an **organizer**, I want **to cancel my published event**, so that **customers are informed in their bookings and refunded**.

**Priority:** Should · **Use cases:** UC-11 · **Business rules:** BR-09, BR-12 · **Depends on:** US-16

**Acceptance criteria**

- [ ] Only the owner can cancel an event that has not started
- [ ] Sales are closed and active bookings are cancelled
- [ ] Every paid booking is refunded
- [ ] A booking made before propagation is also handled

**Technical tasks**

- [ ] Publish EventPublished, EventUpdated and EventCancelled through the outbox
- [ ] Replace the temporary synchronization with Kafka consumers
- [ ] Write end-to-end tests

<a id="us-19"></a>

### US-19: Deploy automatically

As an **operator**, I want **a successful CI run on main to deploy the new images**, so that **releases are repeatable**.

**Priority:** Must · **Use cases:** - · **Business rules:** - · **Depends on:** US-14, US-18

**Acceptance criteria**

- [ ] cd.yml runs only after CI succeeds on main
- [ ] terraform plan -detailed-exitcode runs before deployment
- [ ] Credentials come from GitHub Secrets or federation
- [ ] The deployed region is in the European Union

**Technical tasks**

- [ ] Write cd.yml
- [ ] Create a least-privilege deployment identity
- [ ] Document rollback

<a id="us-20"></a>

### US-20: Stay usable when a dependency fails

As a **customer**, I want **clear and fast behaviour when payment or availability fails**, so that **one failure does not block the whole platform**.

**Priority:** Should · **Use cases:** UC-01, UC-05 · **Business rules:** - · **Depends on:** US-15

**Acceptance criteria**

- [ ] The circuit breaker opens after repeated technical failures
- [ ] A declined payment does not count as a technical failure
- [ ] If availability fails, event details show it as unknown
- [ ] An unknown payment outcome is queried before any retry

**Technical tasks**

- [ ] Configure timeouts, retries and circuit breakers
- [ ] Add dead-letter handling
- [ ] Write failure tests

<a id="us-21"></a>

### US-21: Protect the platform

As an **operator**, I want **security controls on authentication, network and delivery**, so that **user accounts and infrastructure are protected**.

**Priority:** Must · **Use cases:** UC-02, UC-03 · **Business rules:** - · **Depends on:** US-19

**Acceptance criteria**

- [ ] Sign in, registration and booking are rate limited
- [ ] Only ports 80 and 443 serve public application traffic
- [ ] HTTPS is used
- [ ] Dependencies and images are scanned

**Technical tasks**

- [ ] Add rate limiting
- [ ] Configure TLS and network rules
- [ ] Add scanning to the pipeline
- [ ] Review logs for secrets

## M5 - Advanced Patterns, Observability and Release

<a id="us-22"></a>

### US-22: Follow sales with read models

As an **organizer**, I want **to see held and confirmed tickets and revenue per category**, so that **I can monitor my event**.

**Priority:** Could · **Use cases:** UC-12, UC-06 · **Business rules:** BR-09 · **Depends on:** US-15

**Acceptance criteria**

- [ ] Only the owner sees the figures
- [ ] Read models are built from booking events
- [ ] They can be rebuilt from the event store
- [ ] Eventual consistency is explained in the interface

**Technical tasks**

- [ ] Publish booking events
- [ ] Implement the projections (CQRS)
- [ ] Build the sales page
- [ ] Test a projection rebuild

<a id="us-23"></a>

### US-23: Observe the platform

As an **operator**, I want **health checks, JSON logs and metrics**, so that **I can detect and diagnose problems**.

**Priority:** Must · **Use cases:** - · **Business rules:** - · **Depends on:** US-19

**Acceptance criteria**

- [ ] Health endpoints report dependency failures
- [ ] Logs are JSON on standard output with a correlation ID
- [ ] Prometheus collects metrics and a dashboard shows them
- [ ] Telemetry of payment-service passes through the sidecar

**Technical tasks**

- [ ] Complete the health checks
- [ ] Configure structured logs
- [ ] Add Prometheus and Grafana
- [ ] Add the OpenTelemetry Collector sidecar

<a id="us-24"></a>

### US-24: Measure behaviour under load

As an **operator**, I want **load test results**, so that **I know the limits of the architecture**.

**Priority:** Must · **Use cases:** - · **Business rules:** - · **Depends on:** US-23

**Acceptance criteria**

- [ ] Requests per second, p95, p99 and error rate are reported
- [ ] The test scenario and environment are documented
- [ ] No overselling occurs during the booking load test

**Technical tasks**

- [ ] Choose an open-source tool
- [ ] Write the scenarios
- [ ] Analyse the bottlenecks

<a id="us-25"></a>

### US-25: Publish the final release

As a **reviewer**, I want **a final release with up-to-date documentation and a public link**, so that **I can assess the finished project**.

**Priority:** Must · **Use cases:** - · **Business rules:** - · **Depends on:** US-23, US-24

**Acceptance criteria**

- [ ] The README describes the delivered system
- [ ] The public link works at delivery time
- [ ] GitHub Release v1.0.0 exists

**Technical tasks**

- [ ] Update the documentation
- [ ] Create the tag and release
- [ ] Submit the delivery
