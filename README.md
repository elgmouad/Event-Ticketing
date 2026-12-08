# Event Ticketing Platform

A cloud-native application to publish university events and conferences and to book tickets for them.

> **Project status:** Milestone 1, definition and design. This document describes the **target** system. No application code exists yet.
>
> Course project for *Cloud Computing: Fundamentals and Infrastructure*, Master's Degree in Computer Engineering, University of Granada.

## Table of Contents

- [1. Domain Description](#1-domain-description)
  - [1.1 Context](#11-context)
  - [1.2 Problem](#12-problem)
  - [1.3 Proposed Solution](#13-proposed-solution)
  - [1.4 Scope](#14-scope)
  - [1.5 Project Objectives](#15-project-objectives)
  - [1.6 Target Users and Value](#16-target-users-and-value)
  - [1.7 Core Business Capabilities](#17-core-business-capabilities)
- [2. Business Context](#2-business-context)
  - [2.1 System Context Diagram](#21-system-context-diagram)
  - [2.2 Actors](#22-actors)
  - [2.3 Business Rules](#23-business-rules)
  - [2.4 Business Logic: Booking Lifecycle](#24-business-logic-booking-lifecycle)
- [3. Use Cases](#3-use-cases)
  - [3.1 Use Case Diagram](#31-use-case-diagram)
  - [3.2 Use Case Overview](#32-use-case-overview)
  - [3.3 Use Case Descriptions](#33-use-case-descriptions)
- [4. Business Processes (BPMN)](#4-business-processes-bpmn)
  - [4.1 Notation](#41-notation)
  - [4.2 Ticket Booking and Payment](#42-ticket-booking-and-payment)
  - [4.3 Event Cancellation](#43-event-cancellation)
- [5. NIST SP 800-145 Analysis](#5-nist-sp-800-145-analysis)
  - [5.1 Essential Characteristics](#51-essential-characteristics)
  - [5.2 Service and Deployment Models](#52-service-and-deployment-models)
  - [5.3 How Elasticity Will Be Evaluated](#53-how-elasticity-will-be-evaluated)
- [6. NIST SP 500-292 Reference Architecture](#6-nist-sp-500-292-reference-architecture)
  - [6.1 Actor Mapping](#61-actor-mapping)
  - [6.2 Shared Responsibility (IaaS)](#62-shared-responsibility-iaas)
  - [6.3 Economic Impact](#63-economic-impact)
- [7. Architecture](#7-architecture)
  - [7.1 Component Diagram](#71-component-diagram)
  - [7.2 Architecture Overview](#72-architecture-overview)
  - [7.3 Cloud Design Patterns](#73-cloud-design-patterns)
  - [7.4 Gateway Routing](#74-gateway-routing)
- [8. Control Plane](#8-control-plane)
  - [8.1 Control Plane Diagram](#81-control-plane-diagram)
  - [8.2 Plane Responsibilities](#82-plane-responsibilities)
  - [8.3 Configuration and Secrets](#83-configuration-and-secrets)
- [9. Main Flows](#9-main-flows)
  - [9.1 Booking and Payment (happy path)](#91-booking-and-payment-happy-path)
  - [9.2 Compensation](#92-compensation)
  - [9.3 Event Publication and Cancellation](#93-event-publication-and-cancellation)
  - [9.4 Authentication](#94-authentication)
- [10. Component Catalogue and Communication](#10-component-catalogue-and-communication)
  - [10.1 Component Catalogue](#101-component-catalogue)
  - [10.2 Communication Protocols](#102-communication-protocols)
  - [10.3 Kafka Topics](#103-kafka-topics)
- [11. Resilience and Security](#11-resilience-and-security)
  - [11.1 Resilience](#111-resilience)
  - [11.2 Security](#112-security)
- [12. Architecture Decisions](#12-architecture-decisions)
  - [12.1 Decision Records](#121-decision-records)
  - [12.2 Key Decisions Explained](#122-key-decisions-explained)
- [13. REST API Specification](#13-rest-api-specification)
  - [13.1 Conventions](#131-conventions)
  - [13.2 Response Codes Used](#132-response-codes-used)
  - [13.3 Authentication API (`auth-service`)](#133-authentication-api-auth-service)
  - [13.4 Event API (`event-service`)](#134-event-api-event-service)
  - [13.5 Booking API (`booking-service`)](#135-booking-api-booking-service)
  - [13.6 Payment Interface (`payment-service`)](#136-payment-interface-payment-service)
  - [13.7 Operational Endpoints](#137-operational-endpoints)
- [14. Project Management](#14-project-management)
  - [14.1 Milestones](#141-milestones)
  - [14.2 Branching Strategy](#142-branching-strategy)
  - [14.3 Commit Convention](#143-commit-convention)
  - [14.4 Work Tracking](#144-work-tracking)
  - [14.5 Repository Layout](#145-repository-layout)
  - [14.6 Local Environment](#146-local-environment)

## 1. Domain Description

### 1.1 Context

Universities, departments and student associations organize conferences, workshops and hackathons. Capacity is limited, and demand is often concentrated in a short period after registration opens.

### 1.2 Problem

The project addresses the following problem scenario:

| Pain point | Consequence |
|---|---|
| Registrations handled with forms and spreadsheets | Capacity can be exceeded when people register at the same time |
| Seats kept for people who never complete payment | Other people cannot book seats that are in fact free |
| Payment and registration tracked separately | Paid without a seat, or a seat without payment |
| Demand peaks when registration opens | A single, fixed-size application slows down or fails |
| No reliable history of changes | Disputes are hard to investigate |

### 1.3 Proposed Solution

A web platform where organizers publish events with limited ticket categories, and customers hold and book tickets:

- **No overselling:** stock is reserved atomically.
- **Temporary holds:** tickets are held for 10 minutes, then released automatically.
- **Consistent outcome:** booking and payment are coordinated with compensating actions, including refunds.
- **Traceability:** every change of a booking is recorded as an immutable event.
- **Independent scaling:** services are designed to be scaled separately.

Payments are **simulated**. The platform never collects card or bank data.

### 1.4 Scope

| First release (MVP) | Later, outside the MVP |
|---|---|
| Browse and search published events | Entrance check-in and QR codes |
| Registration, sign in, role-based access | Email verification and password reset |
| Ticket hold, simulated checkout, booking history | User notifications |
| Customer cancellation and simulated refund | Self-service account deletion |
| Event creation, publication, cancellation, sales view | Administration supervision screens |
| Organizer approval by an administrator | Seat maps and real payment gateway |

Health checks, structured logs and security controls are engineering requirements and are not removed by this scope.

### 1.5 Project Objectives

| Type | Objective |
|---|---|
| Business | Sell or distribute limited seats fairly and without overselling |
| Business | Give customers and organizers a clear and consistent booking status |
| Technical | Build independently deployable services with explicit data ownership |
| Technical | Practise resilience, event-driven integration and observability |
| Operational | Reproduce the infrastructure and the delivery process from code |

### 1.6 Target Users and Value

| User | Value delivered |
|---|---|
| Customer | A seat is guaranteed while the hold is valid, and the booking status is always visible |
| Organizer | Capacity is enforced automatically and sales can be followed per category |
| Administrator | Only approved accounts can publish events |

### 1.7 Core Business Capabilities

| Capability | Owning service |
|---|---|
| Identity and access | `auth-service` |
| Event catalogue and lifecycle | `event-service` |
| Inventory and bookings | `booking-service` |
| Payments and refunds | `payment-service` |

## 2. Business Context

### 2.1 System Context Diagram

![System context diagram](docs/img/01-system-context.svg)

Editable source: [`context_and_actors.py`](docs/diagram/src/context_and_actors.py)

The diagram shows the platform as a single system, the people who use it and the external system it depends on. The payment provider is external from a business point of view and is replaced by a simulator in this project.

### 2.2 Actors

![Actors diagram](docs/img/02-actors.svg)

Editable source: [`context_and_actors.py`](docs/diagram/src/context_and_actors.py)

The diagram uses UML **generalization**: an Organizer is also a Customer. **Account Holder** is an abstract actor that groups every actor owning an account.

| Actor | Type | Description | Main goals |
|---|---|---|---|
| **Account Holder** | Abstract | Any actor with an account: Customer, Organizer or Administrator | Sign in and sign out |
| **Visitor** | Primary, anonymous | Not signed in | Discover events, create an account |
| **Customer** | Primary | Registered attendee | Book tickets, pay, manage bookings |
| **Organizer** | Primary | Approved event owner | Publish events, follow sales |
| **Administrator** | Primary | Platform administrator, created at installation | Control who may organize events |
| **Payment Provider** | Secondary, external | Simulated payment system | Approve, decline and refund payments |
| **Scheduler** | Internal, time-triggered | Background job | Expire holds that were not completed |

Roles are cumulative: every registered account has the `CUSTOMER` role, and approval **adds** the `ORGANIZER` role. An organizer therefore keeps their own bookings. The administrator account is separate and has only the `ADMIN` role.

### 2.3 Business Rules

| ID | Rule |
|---|---|
| BR-01 | For each ticket category, held plus confirmed tickets never exceed capacity. |
| BR-02 | A hold lasts 10 minutes. An unconfirmed booking then expires and its tickets are released. |
| BR-03 | A booking covers one ticket category and 1 to 4 tickets. |
| BR-04 | A customer has at most one active hold (`HELD` or `PAYMENT_PENDING`). |
| BR-05 | The price is copied into the booking when the hold is created. Later price changes do not affect it. |
| BR-06 | A free booking is confirmed without calling the payment service. |
| BR-07 | A payment that succeeds after the booking expired or was cancelled is refunded. |
| BR-08 | A customer may cancel a confirmed booking until the event starts. Paid bookings are refunded. |
| BR-09 | Only the owning organizer may change, publish or cancel an event. |
| BR-10 | Only published events can be booked. |
| BR-11 | After publication, a ticket category cannot be removed and its capacity can only increase. |
| BR-12 | Cancelling an event closes sales, cancels its bookings and refunds paid ones. |
| BR-13 | Only an administrator can approve an organizer request. |
| BR-14 | A payment request is processed at most once from a business point of view, even if its message is delivered again. |

### 2.4 Business Logic: Booking Lifecycle

![Booking lifecycle](docs/img/03-booking-lifecycle.svg)

Editable source: [`booking_lifecycle.py`](docs/diagram/src/booking_lifecycle.py)

#### How to Read the Diagram

Start at the black dot and follow transition **1**. The numbers identify transitions; a booking follows only one path, not all numbers in sequence.

| Typical scenario | Path |
|---|---|
| Paid booking, success | 1 → 2 → 3 |
| Free booking | 1 → 4 |
| Payment declined | 1 → 2 → 5 |
| Provider unavailable, then successful retry | 1 → 2 → 6 → 2 → 3 |
| Hold never completed | 1 → 7 |
| Payment succeeds too late | 1 → 2 → 8 → 13 → 15 |
| Paid booking cancelled | 1 → 2 → 3 → 12 → 15 |

#### Transitions

| No. | From → To | Trigger | Effect on tickets | Rule / use case |
|---|---|---|---|---|
| 1 | Start → `HELD` | Customer holds tickets | Reserved | BR-01, UC-04 |
| 2 | `HELD` → `PAYMENT_PENDING` | Checkout of a paid booking | Still reserved | UC-05 |
| 3 | `PAYMENT_PENDING` → `CONFIRMED` | Payment succeeded in time | Sold | UC-05 |
| 4 | `HELD` → `CONFIRMED` | Checkout of a free booking | Sold | BR-06 |
| 5 | `PAYMENT_PENDING` → `REJECTED` | Payment declined | Released | UC-05 |
| 6 | `PAYMENT_PENDING` → `HELD` | Provider unavailable, no charge, hold still valid | Still reserved | UC-05 |
| 7 | `HELD` → `EXPIRED` | Hold deadline reached | Released | BR-02, UC-14 |
| 8 | `PAYMENT_PENDING` → `EXPIRED` | Hold deadline reached | Released | BR-02, UC-14 |
| 9 | `HELD` → `CANCELLED` | Customer or event cancellation | Released | UC-07, UC-11 |
| 10 | `PAYMENT_PENDING` → `CANCELLED` | Event cancelled | Released | BR-12 |
| 11 | `CONFIRMED` → `CANCELLED` | Free booking cancelled | Released | UC-07, UC-11 |
| 12 | `CONFIRMED` → `REFUND_PENDING` | Paid booking cancelled | Released | BR-08, BR-12 |
| 13 | `EXPIRED` → `REFUND_PENDING` | Late payment success | Already released | BR-07, UC-15 |
| 14 | `CANCELLED` → `REFUND_PENDING` | Late payment success | Already released | BR-07, UC-15 |
| 15 | `REFUND_PENDING` → `REFUNDED` | Refund completed | No change | UC-15 |

#### States

| State | Meaning | Tickets reserved? |
|---|---|---|
| `HELD` | Waiting for checkout | Yes |
| `PAYMENT_PENDING` | Payment in progress | Yes |
| `CONFIRMED` | Booking is valid | Yes |
| `REJECTED` | Payment declined | No |
| `EXPIRED` | Hold time elapsed | No |
| `CANCELLED` | Cancelled by the customer or by the platform | No |
| `REFUND_PENDING` | Refund requested | No |
| `REFUNDED` | Refund completed | No |

`EXPIRED` and `CANCELLED` are final unless a late payment success arrives, which starts a refund.

## 3. Use Cases

### 3.1 Use Case Diagram

![UML use case diagram](docs/img/04-use-cases.svg)

Editable source: [`use_cases.py`](docs/diagram/src/use_cases.py)

#### Notation and Relationships

| Element | Meaning in this diagram |
|---|---|
| Stick figure | Actor, outside the system boundary |
| Ellipse | Use case, inside the system boundary |
| Solid line | Association between an actor and a use case |
| Solid line with hollow triangle | Actor generalization: Organizer specializes Customer; Customer and Administrator specialize Account Holder |
| Dashed arrow `«extend»` | **UC-15 Refund a payment** adds conditional behaviour to UC-05, UC-07 and UC-11. The arrow points to the base use case |

Authentication is a **precondition** of protected use cases, so it is not drawn as an `«include»` of each of them.

### 3.2 Use Case Overview

| ID | Use case | Primary actor | Goal |
|---|---|---|---|
| UC-01 | Browse events | Visitor, Customer | Find an event |
| UC-02 | Register | Visitor | Obtain an account |
| UC-03 | Sign in and sign out | Account Holder | Open or close a session |
| UC-04 | Hold tickets | Customer | Reserve tickets temporarily |
| UC-05 | Check out | Customer | Confirm a booking |
| UC-06 | View my bookings | Customer | Follow own bookings |
| UC-07 | Cancel a booking | Customer | Give tickets back |
| UC-08 | Request organizer role | Customer | Become an organizer |
| UC-09 | Create or edit an event | Organizer | Prepare an event |
| UC-10 | Publish an event | Organizer | Open an event for booking |
| UC-11 | Cancel an event | Organizer | Stop an event |
| UC-12 | Follow sales | Organizer | Monitor an event |
| UC-13 | Review organizer requests | Administrator | Control who organizes |
| UC-14 | Expire unpaid holds | Scheduler | Return unused tickets to stock |
| UC-15 | Refund a payment | Extension; Payment Provider as secondary actor | Return a simulated payment |

### 3.3 Use Case Descriptions

#### UC-01 Browse events
- **Actors:** Visitor, Customer
- **Preconditions:** None
- **Main flow:** The actor lists published events, searches or filters them, and opens one to see its details, ticket categories and availability.
- **Alternative flows:** No result: an empty list is shown. Availability cannot be obtained: event details are shown and availability is marked as unknown.
- **Postconditions:** No data is changed.

#### UC-02 Register
- **Actor:** Visitor
- **Preconditions:** The email address is not already registered.
- **Main flow:** The visitor provides name, email and password. The system validates them and creates a `CUSTOMER` account.
- **Alternative flows:** Invalid data or unavailable email: registration is refused with an explanation.
- **Postconditions:** The account exists. The password is stored only as a salted hash.

#### UC-03 Sign in and sign out
- **Actor:** Account Holder (Customer, Organizer, Administrator)
- **Preconditions:** An active account exists.
- **Main flow:** The user submits credentials and receives a session. On sign out, the refresh token is revoked.
- **Alternative flows:** Wrong credentials: a generic error is returned. Too many attempts: further attempts are temporarily limited.
- **Postconditions:** A session is created or revoked.

#### UC-04 Hold tickets
- **Actor:** Customer
- **Preconditions:** Signed in; the event is published; no other active hold (BR-04).
- **Main flow:** The customer selects a category and a quantity. The system reserves the tickets for 10 minutes.
- **Alternative flows:** Not enough tickets: the request is refused. Simultaneous requests: only those that fit the remaining stock succeed (BR-01).
- **Postconditions:** A booking exists in `HELD`.

#### UC-05 Check out
- **Actors:** Customer, Payment Provider
- **Preconditions:** The customer owns a `HELD` booking that has not expired.
- **Main flow:** The customer starts checkout. A paid booking is processed asynchronously and becomes `CONFIRMED` when payment succeeds. A free booking is confirmed immediately.
- **Alternative flows:** Declined: `REJECTED`, tickets released. Provider unavailable with no charge made: back to `HELD`, the customer may retry. Late success: refund (BR-07).
- **Postconditions:** The booking reaches a consistent state.

#### UC-06 View my bookings
- **Actor:** Customer
- **Preconditions:** Signed in.
- **Main flow:** The customer lists their bookings and opens one to see status and history.
- **Alternative flows:** Access to another customer's booking is refused.
- **Postconditions:** No data is changed.

#### UC-07 Cancel a booking
- **Actors:** Customer, Payment Provider
- **Preconditions:** The customer owns a `HELD` or `CONFIRMED` booking; the event has not started.
- **Main flow:** The customer cancels. Tickets are released. A paid, confirmed booking is refunded (extension UC-15).
- **Alternative flows:** Cancellation is not allowed while payment is pending or after the event starts. A failed refund stays pending and is retried.
- **Postconditions:** The tickets are available again.

#### UC-08 Request organizer role
- **Actor:** Customer
- **Preconditions:** Signed in, no pending request.
- **Main flow:** The customer submits a request with a short justification.
- **Alternative flows:** A second pending request is refused.
- **Postconditions:** The request is `PENDING`.

#### UC-09 Create or edit an event
- **Actor:** Organizer
- **Preconditions:** Signed in as organizer; for editing, owner of an event that is not cancelled.
- **Main flow:** The organizer enters title, description, type, venue, start date and ticket categories. A new event is a `DRAFT`.
- **Alternative flows:** Invalid data or a change that breaks BR-11 is refused. A concurrent edit is detected and must be retried.
- **Postconditions:** The event is saved.

#### UC-10 Publish an event
- **Actor:** Organizer
- **Preconditions:** Owner of a complete `DRAFT` event with a future date.
- **Main flow:** The organizer publishes the event. Ticket inventory is then created asynchronously.
- **Alternative flows:** Until inventory exists, availability is shown as unknown and booking is not possible.
- **Postconditions:** The event is `PUBLISHED` and visible.

#### UC-11 Cancel an event
- **Actors:** Organizer, Payment Provider
- **Preconditions:** Owner of a published event that has not started.
- **Main flow:** The organizer confirms. Sales are closed, bookings are cancelled and paid ones are refunded (BR-12).
- **Alternative flows:** Refunds that fail are retried and remain visible as pending. A booking made before the cancellation reaches the booking service is also cancelled.
- **Postconditions:** The event is `CANCELLED`.

#### UC-12 Follow sales
- **Actor:** Organizer
- **Preconditions:** Owner of the event.
- **Main flow:** The organizer sees held and confirmed tickets and simulated revenue per category.
- **Alternative flows:** Figures may be a few seconds behind the latest changes.
- **Postconditions:** No data is changed.

#### UC-13 Review organizer requests
- **Actor:** Administrator
- **Preconditions:** Signed in as administrator.
- **Main flow:** The administrator approves or rejects a pending request. On approval, the `ORGANIZER` role is added and applies to the next access token issued.
- **Alternative flows:** An already processed request cannot be processed again.
- **Postconditions:** The decision is recorded.

#### UC-14 Expire unpaid holds
- **Actor:** Scheduler
- **Preconditions:** A `HELD` or `PAYMENT_PENDING` booking has reached its deadline.
- **Main flow:** The scheduler marks the booking `EXPIRED` and releases its tickets.
- **Alternative flows:** The booking was confirmed or cancelled at the same moment: the concurrent update is detected and nothing is released twice.
- **Postconditions:** The tickets are available again.

#### UC-15 Refund a payment
- **Actor:** Payment Provider (secondary)
- **Type:** Extension of UC-05, UC-07 and UC-11
- **Conditions:** Payment succeeds after the booking expired or was cancelled; a paid booking is cancelled; or a cancelled event has paid bookings.
- **Main flow:** The booking enters `REFUND_PENDING`. The payment service requests a refund once per payment and the booking becomes `REFUNDED`.
- **Alternative flows:** If the refund fails, the booking stays `REFUND_PENDING` and the operation is retried with the same idempotency key.
- **Postconditions:** The simulated amount is refunded exactly once from a business point of view.

## 4. Business Processes (BPMN)

### 4.1 Notation

The processes follow **BPMN 2.0**. The `.bpmn` files are the editable models and can be opened in [bpmn.io](https://demo.bpmn.io) or Camunda Modeler. They are documentation models, not executable ones.

| Symbol | Meaning |
|---|---|
| Pool | One participant. A collapsed pool hides its internal process |
| Solid arrow | Sequence flow inside one participant |
| Dashed arrow | Message flow between participants |
| Diamond with `X` | Exclusive decision or merge |
| Diamond with pentagon | Event-based gateway: the first event that occurs wins |
| Envelope / clock | Message event / timer event |

### 4.2 Ticket Booking and Payment

![BPMN ticket booking and payment](docs/img/11-bpmn-booking.svg)

BPMN model: [`11-bpmn-booking.bpmn`](docs/diagram/11-bpmn-booking.bpmn). The diagram is wide: open the image to zoom.

| Step | Participant | Description |
|---|---|---|
| 1 | booking-service | Reserve tickets, or refuse the request if stock is insufficient |
| 2 | booking-service | Wait for checkout **or** the hold deadline |
| 3 | booking-service | A free booking is confirmed; a paid booking requests payment |
| 4 | payment-service | Charge with an idempotency key; while the outcome is unknown, query its status |
| 5 | booking-service | Wait for the result **or** the same hold deadline |
| 6 | booking-service | Approved: confirm. Declined: reject. Unavailable without charge: allow a retry |
| 7 | both | After expiry, a late successful charge is refunded |

This process focuses on checkout. Cancellation by the customer is described in UC-07, and event cancellation in the next process.

### 4.3 Event Cancellation

![BPMN event cancellation](docs/img/12-bpmn-event-cancellation.svg)

BPMN model: [`12-bpmn-event-cancellation.bpmn`](docs/diagram/12-bpmn-event-cancellation.bpmn)

1. `event-service` checks ownership and start date, then marks the event `CANCELLED`.
2. `EventCancelled` is delivered through Kafka.
3. `booking-service` closes sales and handles every active booking in a **multi-instance** sub-process.
4. Paid, confirmed bookings enter `REFUND_PENDING`. Other active bookings become `CANCELLED`; a later payment success is refunded.
5. Refunds complete asynchronously, as shown by transition 15 of the booking lifecycle.

## 5. NIST SP 800-145 Analysis

Reference: [NIST SP 800-145, The NIST Definition of Cloud Computing](https://csrc.nist.gov/pubs/sp/800/145/final).

A distinction matters here: some characteristics are provided by the **cloud platform** (Microsoft Azure), others must be designed into **our application**. Running containers in the cloud does not provide them automatically.

### 5.1 Essential Characteristics

| Characteristic | Why the solution needs it | What the cloud platform provides | What the project does | Current limitation |
|---|---|---|---|---|
| **On-demand self-service** | Environments are created for work sessions and demos | Resources can be provisioned through portal, CLI or API without provider staff | Terraform declares and creates the infrastructure | Subject to subscription policy, region and quota |
| **Broad network access** | Customers and organizers use their own devices | Public networking over standard protocols | HTTPS web application and REST API; responsive interface | Needs a public address and a TLS certificate |
| **Resource pooling** | A student project cannot own hardware | Physical compute, storage and network are shared between tenants and assigned dynamically | Uses virtualized resources in an EU region | We do not control physical placement inside the region |
| **Rapid elasticity** | Demand rises sharply when registration opens | VM sizes and instance counts can be changed on request | Stateless request handling prepares horizontal scaling; Kafka absorbs bursts of asynchronous work | **A single VM with Docker Compose has no automatic elasticity.** Scaling is manual and limited by the VM; resizing causes downtime |
| **Measured service** | The budget is limited | Usage is metered and costs are reported | Cost review and budget alerts; application metrics with Prometheus | Cost data can be delayed; a budget alert does not by itself stop spending |

### 5.2 Service and Deployment Models

| Level | Model | Explanation |
|---|---|---|
| Azure to the project team | **IaaS** | We rent a virtual machine, disks and network, and manage the operating system and containers |
| Platform to its end users | **SaaS** | Users access the application through a browser without managing infrastructure |
| Deployment | **Public cloud** | Planned on Azure in a European Union region |

### 5.3 How Elasticity Will Be Evaluated

Load tests in Milestone 5 will measure throughput, p95 and p99 latency, error rate and resource usage. The results will show where the single-VM design stops scaling.

## 6. NIST SP 500-292 Reference Architecture

Reference: [NIST SP 500-292, NIST Cloud Computing Reference Architecture](https://www.nist.gov/publications/nist-cloud-computing-reference-architecture).

### 6.1 Actor Mapping

The course statement names the roles Consumer, Provider, Broker, Auditor and *Operator*. The NIST document names five actors, and the one that corresponds to the network operator is the **Cloud Carrier**. This mapping is used below.

| NIST actor | In this project | Responsibilities |
|---|---|---|
| **Cloud Consumer** | The project team as consumer of Azure IaaS. Organizers and customers as consumers of the platform | Use services, configure what they control, pay or consume budget |
| **Cloud Provider** | Microsoft Azure for IaaS. The project team for the ticketing SaaS. GitHub for repository, CI/CD and registry services | Operate the offered service and meet its terms |
| **Cloud Carrier** (*Operator*) | Internet service providers and network operators between users and the Azure region | Provide connectivity and transport |
| **Cloud Broker** | **None.** Services are consumed directly | A broker could aggregate or arbitrate between providers in a future multi-cloud scenario |
| **Cloud Auditor** | **No auditor is engaged.** Azure is assessed by independent third parties at provider level | Assess security, privacy and performance independently. Academic grading is not a cloud audit, and provider certifications do not certify our application |

### 6.2 Shared Responsibility (IaaS)

| Azure | Project team |
|---|---|
| Data centers, hardware, physical network, virtualization | Operating system patching, network rules, identities and keys, containers, application code, data |

### 6.3 Economic Impact

| Aspect | Impact |
|---|---|
| **CapEx to OpEx** | No hardware purchase; cost follows resource usage |
| **Available budget** | 90 USD Azure for Students credit shown in the portal on 26 November 2026 |
| **Candidate VM** | `D4as_v4` (4 vCPU, 16 GiB), Belgium Central: 151.84 USD per month shown in the portal on 26 November 2026. **Quota not yet verified** |
| **Always on** | The compute price alone would use 90 USD in about 18 days |
| **On demand** | 40 hours cost about 8.32 USD of compute (730-hour month) |
| **Other costs** | Disks, public IP address and data transfer are billed separately. Disks and addresses can cost money while the VM is deallocated |
| **For organizers** | A shared platform avoids each organizer running a separate system. No saving has been measured |
| **Lock-in** | Containers, Kafka and PostgreSQL are portable. Terraform code for Azure resources would need rewriting for another provider |

**Cost controls:** deallocate the VM after each session, destroy unused infrastructure with Terraform, configure budget alerts and review costs weekly.

## 7. Architecture

### 7.1 Component Diagram

![Component diagram](docs/img/05-components.svg)

Editable source: [`components.py`](docs/diagram/src/components.py).

The diagram is organized in layers: edge, domain services, persistence and messaging, with the control and observability planes on the side. To stay readable, configuration, registration and metrics links are drawn once for all services.

### 7.2 Architecture Overview

The system follows a **microservices architecture** organized around business capabilities.

- **Edge:** the web application is the only public entry point. Nginx terminates TLS, serves Angular and forwards `/api` to the API gateway.
- **Synchronous communication:** REST for requests that need an immediate answer.
- **Asynchronous communication:** Kafka for business processes that cross services.
- **Data ownership:** a service reads and writes only its own database. The four databases run on one PostgreSQL server with separate credentials. This gives logical isolation, not failure isolation.
- **Local autonomy:** `booking-service` keeps the event data it needs (capacity, price, owner, start date), received from events. Creating a hold does not call `event-service`.

Each domain service uses a simple layered package structure:

```text
api/  dto/  service/  repository/  model/  mapper/  exception/  config/  messaging/
```

Packages are added only when needed. `booking-service` also separates its command side and query side.

### 7.3 Cloud Design Patterns

| Pattern | Problem solved | Where it is applied | Phase |
|---|---|---|---|
| **API Gateway** | Clients should not know internal services | `api-gateway` | Core |
| **Database per Service** | Shared schemas couple services | `auth`, `event`, `booking`, `payment` | Core |
| **Externalized Configuration** | Configuration changes without rebuilding images | `config-service` with a separate Git repository | Core |
| **Service Discovery** | Services locate each other by logical name | `discovery-service` | Core |
| **Publish-Subscribe** | Producers should not depend on consumers | Kafka topics | Events |
| **Saga (orchestration)** | No distributed transaction across booking and payment | `booking-service` is the orchestrator | Events |
| **Transactional Outbox** | A database write and a message publication must not diverge | `event`, `booking`, `payment` | Events |
| **Idempotent Consumer** | Kafka may deliver a message again | All consumers | Events |
| **API Composition** | One screen needs data owned by two services | Event details in `api-gateway` | Core |
| **Circuit Breaker** | A failing dependency must not exhaust callers | `payment-service` to provider; composition calls in the gateway | Resilience |
| **CQRS** | Booking rules and read screens have different needs | `booking-service` | Advanced |
| **Event Sourcing** | The full booking history must be kept | Booking aggregate only | Advanced, modelled from the start |
| **Sidecar** | Telemetry handling is kept outside business code | OpenTelemetry Collector next to `payment-service` | Advanced |

#### CQRS and Event Sourcing boundaries

- The **command side** appends booking events to an event store.
- Ticket stock is a transactional table in the same database. **Stock update, event append and outbox record are committed in one local transaction.** A conditional update prevents overselling.
- The **query side** builds read models (my bookings, availability, sales). They are **eventually consistent** and are never used to decide whether stock exists.
- Event sourcing is limited to bookings. The other services use ordinary persistence.

### 7.4 Gateway Routing

Paths are shown without the `/api/v1` prefix. The most specific route is evaluated first.

| Priority | Path | Target |
|---|---|---|
| 1 | `/events/{id}/details` | Composition inside `api-gateway` |
| 2 | `/organizer/events/{eventId}/sales` | `booking-service` |
| 3 | `/auth/**`, `/admin/**` | `auth-service` |
| 4 | `/events/**`, `/organizer/events` | `event-service` |
| 5 | `/bookings/**`, `/availability/**` | `booking-service` |

## 8. Control Plane

### 8.1 Control Plane Diagram

![Control plane diagram](docs/img/06-control-plane.svg)

Editable source: [`control_plane.py`](docs/diagram/src/control_plane.py)

### 8.2 Plane Responsibilities

In this document, the **data plane** carries business requests and events. The other planes configure, deliver and observe it.

| Plane | Components | Responsibility |
|---|---|---|
| **Runtime control** | `config-service`, `discovery-service`, configuration repository | Provide configuration and service locations |
| **Delivery** | GitHub, GitHub Actions, container registry, Terraform | Build, test, publish, provision and deploy |
| **Observability** | Health endpoints, JSON logs, Prometheus, Grafana, OpenTelemetry Collector | Show the state and behaviour of the system |

### 8.3 Configuration and Secrets

Secrets are **never** stored in the configuration repository. They are injected at deployment time. Services fail at startup if mandatory configuration is missing.

## 9. Main Flows

### 9.1 Booking and Payment (happy path)

![Booking and payment flow](docs/img/07-flow-booking-payment.svg)

Source: [`07-flow-booking-payment.mmd`](docs/diagram/07-flow-booking-payment.mmd)

1. The customer requests tickets. `booking-service` reserves stock and records the event in one transaction.
2. The customer starts checkout and immediately receives `202 Accepted`.
3. The payment request is published through the outbox.
4. `payment-service` charges the provider using an idempotency key.
5. The result returns as an event and the booking is confirmed.
6. The web application polls the booking until its status changes.

### 9.2 Compensation

![Compensation flow](docs/img/08-flow-compensation.svg)

Source: [`08-flow-compensation.mmd`](docs/diagram/08-flow-compensation.mmd)

A saga does not roll back. It applies **compensating actions**: release stock or request a refund. If the provider outcome is **unknown** (for example a timeout after the request was sent), the payment is not reported as unavailable and is not blindly retried: `payment-service` first queries the provider with the same idempotency key.

### 9.3 Event Publication and Cancellation

![Event publication and cancellation flow](docs/img/09-flow-event-publication.svg)

Source: [`09-flow-event-publication.mmd`](docs/diagram/09-flow-event-publication.mmd)

Publication and cancellation propagate asynchronously, so other services converge after a short delay.

### 9.4 Authentication

![Authentication flow](docs/img/10-flow-authentication.svg)

Source: [`10-flow-authentication.mmd`](docs/diagram/10-flow-authentication.mmd)

`auth-service` signs short-lived access tokens with a private key. Each service verifies them with the public key and applies its own role and ownership checks.

## 10. Component Catalogue and Communication

### 10.1 Component Catalogue

| Component | Technology (proposed) | Port (proposed) | Role in the application | Owns data |
|---|---|---|---|---|
| `web-app` | Angular, Nginx | 443, 80 (public) | User interface, TLS termination, reverse proxy | None |
| `api-gateway` | Spring Cloud Gateway | 8080 | Routing, first token check, rate limiting, CORS policy, event details composition | None |
| `auth-service` | Spring Boot, Spring Security | 8081 | Accounts, credentials, tokens, roles, organizer requests | `auth_db`: users, refresh tokens, requests |
| `event-service` | Spring Boot | 8082 | Event catalogue and lifecycle `DRAFT`, `PUBLISHED`, `CANCELLED` | `event_db`: events, categories, outbox |
| `booking-service` | Spring Boot | 8083 | Stock, holds, expiry, booking lifecycle, saga, read models | `booking_db`: event store, inventory, projections, outbox |
| `payment-service` | Spring Boot, Resilience4j | 8084 | Simulated charges and refunds, idempotency | `payment_db`: payments, refunds, outbox, processed messages |
| Payment provider simulator | Small stub application | 8090 | Reproduces approval, refusal, delay and failure | Simulated provider state |
| `config-service` | Spring Cloud Config Server | 8888 | Centralized configuration from Git | Configuration repository |
| `discovery-service` | Netflix Eureka | 8761 | Service registry | In-memory registry |
| Apache Kafka | KRaft mode | 9092 | Durable event transport | Topic logs |
| PostgreSQL | PostgreSQL | 5432 | Persistence on a persistent volume | Four logical databases |
| Prometheus and Grafana | Open source | 9090, 3000 | Metrics collection and dashboards | Metric series, dashboards |
| OpenTelemetry Collector | OpenTelemetry | 4318 | Sidecar that receives the telemetry of `payment-service` | None |

### 10.2 Communication Protocols

| From | To | Protocol | Style | Notes |
|---|---|---|---|---|
| Browser | `web-app` | HTTPS | Synchronous | Only public application traffic (ports 80 for redirect, 443) |
| `web-app` | `api-gateway` | HTTP/REST, JSON | Synchronous | Private network |
| `api-gateway` | Domain services | HTTP/REST, JSON | Synchronous | Access token forwarded |
| Services | `discovery-service` | HTTP | Synchronous | Registration and lookup |
| Services | `config-service` | HTTP | Synchronous | At startup; protected on the private network |
| Services | PostgreSQL | PostgreSQL protocol, JDBC | Synchronous | One credential per service |
| `event`, `booking`, `payment` | Kafka | Kafka protocol, JSON | Asynchronous | At-least-once delivery |
| `payment-service` | Provider simulator | HTTP/REST | Synchronous | Timeout, circuit breaker, idempotency key |
| Prometheus | Services | HTTP | Pull | Private metrics endpoint |

Traffic inside the single-host Docker networks is not encrypted in the first release. This is an accepted, documented risk.

### 10.3 Kafka Topics

| Topic | Producer | Consumer | Messages | Key |
|---|---|---|---|---|
| `event.lifecycle.v1` | `event-service` | `booking-service` | `EventPublished`, `EventUpdated`, `EventCancelled` | `eventId` |
| `payment.commands.v1` | `booking-service` | `payment-service` | `PaymentRequested`, `RefundRequested` | `bookingId` |
| `payment.events.v1` | `payment-service` | `booking-service` | `PaymentSucceeded`, `PaymentFailed`, `PaymentUnavailable`, `PaymentRefunded` | `bookingId` |
| `booking.events.v1` | `booking-service` | `booking-service` projections; future consumers | Booking lifecycle events | `bookingId` |

Message envelope:

```json
{
  "messageId": "5f0c2a9e-7d1b-4c59-9a43-0c2f4b1d8e11",
  "type": "PaymentRequested",
  "version": 1,
  "occurredAt": "2027-01-10T09:15:00Z",
  "correlationId": "b7e1c0d4-11aa-4f0e-9d52-2a6f8c3e9b77",
  "payload": { "bookingId": "8d3a...", "amount": "30.00", "currency": "EUR" }
}
```

Identifiers are abbreviated in the examples. Ordering is relied upon only within one partition, that is, for one key in one topic. Messages that repeatedly fail go to a dead-letter topic.

## 11. Resilience and Security

These are design requirements. They will be verified by tests as they are implemented.

### 11.1 Resilience

| Failure | Mechanism | Expected behaviour |
|---|---|---|
| Two customers request the last ticket | Conditional stock update in a transaction | Only one succeeds |
| Provider is slow or down | Timeout, bounded retry with backoff, circuit breaker | Fast failure; the hold remains until expiry |
| Provider outcome unknown | Idempotency key and status query | No double charge; payment stays pending until resolved |
| Message delivered twice | Idempotent consumer | No repeated business effect |
| Kafka unavailable | Transactional outbox | Changes are kept and published later |
| Invalid message | Bounded retries and dead-letter topic | Other messages continue |
| Payment succeeds too late | Compensating refund | No ticket, money refunded (simulated) |
| `booking-service` unavailable on event page | Circuit breaker and fallback in composition | Event shown, availability unknown |
| Service crashes | Health checks and container restart policy | Container restarted; an unhealthy state alone is not enough to restart it in Docker Compose |
| VM or disk failure | Backups and infrastructure as code | **Outage.** A single VM is a single point of failure; no high availability |

Circuit breaker states: **closed** (calls pass), **open** (calls fail immediately), **half-open** (limited trial calls). Thresholds will be set and justified through tests. A declined payment is a business result, not a technical failure.

The expiry job is safe to run again. Expiry and confirmation of the same booking are serialized with optimistic locking.

### 11.2 Security

| Area | Control |
|---|---|
| Passwords | Salted adaptive hashing (BCrypt or Argon2id) |
| Access tokens | Short-lived JWT signed with an asymmetric key; signature, issuer, audience and expiry verified by each service |
| Refresh tokens | `HttpOnly`, `Secure`, `SameSite` cookie; rotation and revocation; only a hash stored |
| CSRF | Protection on cookie-based refresh and logout endpoints |
| Role changes | The new role appears in the next access token; revoking access takes effect when the current token expires |
| Authorization | Role **and** resource ownership checked in the service, not only in the gateway |
| Abuse | Rate limiting on sign in, registration and booking |
| Input | Server-side validation and parameterized queries |
| Network | Only web ports are public; administration access restricted; databases, Kafka and internal tools are not exposed |
| Secrets | Not in Git; GitHub Secrets for pipelines; injected at runtime |
| CI/CD identity | Least privilege; short-lived federated credentials preferred if the subscription allows them |
| Supply chain | Dependency and image scanning; minimal non-root images |
| Logging | Structured JSON with correlation ID; no passwords, tokens or unnecessary personal data |
| Privacy (GDPR) | Data minimization, synthetic data for demos, EU region. Choosing an EU region **alone does not make the application GDPR compliant**; external services also need review |

## 12. Architecture Decisions

### 12.1 Decision Records

Each record states the decision, the alternative and the trade-off. **Accepted** means approved by the developer. **Proposed** means open to discussion before the related part is implemented.

| ID | Status | Decision | Alternative | Rationale | Trade-off |
|---|---|---|---|---|---|
| ADR-001 | Accepted | Microservices by business capability | Modular monolith | Meets learning goals and allows independent deployment | More operational complexity; a monolith would be simpler for one developer |
| ADR-002 | Accepted | Java 25 with Spring Boot REST APIs; Angular | Other stacks | Chosen by the developer | JVM memory usage on a small VM |
| ADR-003 | Accepted | One repository for application, infrastructure and documentation; a separate repository for configuration | One repository per service | Single delivery URL and simpler CI | Pipelines need path filtering |
| ADR-004 | Accepted | Own `auth-service` with Spring Security | Keycloak or another identity provider | Learning objective | Security-critical code; a mature identity provider is the safer production choice |
| ADR-005 | Accepted | Eureka for service discovery | Docker DNS only | Practise the discovery pattern | Partly redundant with Compose DNS; extra memory |
| ADR-006 | Accepted | Spring Cloud Config with a Git repository | Environment variables only | Versioned centralized configuration | Extra startup dependency |
| ADR-007 | Proposed | Apache Kafka | RabbitMQ | Retained, replayable event log and publish-subscribe | Higher resource usage and learning effort |
| ADR-008 | Proposed | Orchestrated saga in `booking-service` | Choreography | The workflow is visible in one place | The orchestrator holds more logic |
| ADR-009 | Proposed | Transactional outbox and idempotent consumers | Direct publication | Avoids lost updates between database and broker | More tables and a relay process |
| ADR-010 | Proposed | CQRS and event sourcing for bookings only | Apply everywhere, or not at all | Booking history has business value | Eventual consistency and event versioning |
| ADR-011 | Accepted | PostgreSQL, one logical database per service | Managed or separate servers | Fits the budget | Shared failure and resource domain |
| ADR-012 | Accepted | Docker Compose on one Azure VM, provisioned with Terraform | AKS or another orchestrator | Affordable and understandable | No automatic elasticity or high availability |
| ADR-013 | Proposed | Prometheus and Grafana; JSON logs | Managed monitoring | Open source and portable | Self-operated, uses VM resources |
| ADR-014 | Proposed | OpenTelemetry Collector as sidecar | Direct export | Demonstrates the sidecar pattern | One more container for one service |

### 12.2 Key Decisions Explained

#### Service Boundaries (ADR-001, ADR-011)
Boundaries follow **bounded contexts**: identity, event catalogue, booking and payment. Each service is the single writer of its data. Cross-service queries use **API composition** or a local **replica** built from events, never a shared table.

#### Distributed Consistency (ADR-008, ADR-009)
A two-phase commit is avoided. The system combines **local ACID transactions**, an **orchestrated saga** with compensating actions, a **transactional outbox** and **idempotent consumers**. Delivery is **at-least-once**, and the overall model is **eventual consistency**. Ticket stock is the exception that needs **strong consistency**, so it stays inside one service and one database.

#### Command and Query Separation (ADR-010)
The booking aggregate is the **consistency boundary**. Its events are the source of truth for booking history; **projections** can be rebuilt from them. Event schemas are **versioned**. The cost is extra complexity and temporarily stale read models.

#### Deployment Target (ADR-012)
One virtual machine keeps cost and operations understandable. It is a **single point of failure**. Stateless services and externalized state keep a later move to a container orchestrator possible, but that migration would still require work.

#### Edge and Security (ADR-004)
The gateway handles **cross-cutting concerns** such as routing and rate limiting. Services still enforce authorization themselves (**defence in depth**). Asymmetric token signatures let services verify tokens without holding the signing key.

## 13. REST API Specification

### 13.1 Conventions

- Base path: `/api/v1`. JSON in requests and responses.
- Authentication: `Authorization: Bearer <access token>`.
- Identifiers are UUIDs, abbreviated below. Dates use ISO 8601 in UTC. Money is a decimal string with a currency code.
- Lists are paginated with `page` and `size`.
- Errors use [Problem Details, RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) (`application/problem+json`).

```json
{
  "type": "urn:event-ticketing:problem:insufficient-stock",
  "title": "Not enough tickets",
  "status": 409,
  "detail": "Only 1 ticket is left in this category.",
  "instance": "/api/v1/bookings",
  "correlationId": "b7e1c0d4-11aa-4f0e-9d52-2a6f8c3e9b77"
}
```

### 13.2 Response Codes Used

| Code | Meaning | Example in this application |
|---|---|---|
| `200 OK` | Successful read or action | `GET /events/{id}` |
| `201 Created` | Resource created (`Location` header) | `POST /bookings` |
| `202 Accepted` | Accepted, completes asynchronously | `POST /bookings/{id}/checkout` for a paid booking |
| `204 No Content` | Success without a body | `POST /auth/logout` |
| `400 Bad Request` | Invalid data (validation) | `POST /events` without `title` |
| `401 Unauthorized` | Missing or invalid authentication | `GET /bookings` without an access token |
| `403 Forbidden` | Role not allowed | A customer calls `POST /events` |
| `404 Not Found` | Missing resource, or owned by someone else | `GET /bookings/{id}` of another customer |
| `409 Conflict` | Conflict with a state or business rule | `POST /bookings` when not enough tickets are left |
| `412 Precondition Failed` | Outdated resource version | `PUT /events/{id}` with an old `If-Match` value |
| `429 Too Many Requests` | Rate limit exceeded (gateway) | Repeated `POST /auth/login` attempts |
| `500 Internal Server Error` | Unexpected error | Unhandled server failure |
| `503 Service Unavailable` | Required service unavailable | `GET /events/{id}/details` while `event-service` is down |

Any endpoint may return 500. Protected endpoints may return 401 and 403. The endpoint tables list the codes specific to each operation.

### 13.3 Authentication API (`auth-service`)

| Method and path | Access | Success | Errors |
|---|---|---|---|
| `POST /auth/register` | Public | 201 | 400, 409, 429 |
| `POST /auth/login` | Public | 200 | 400, 401, 429 |
| `POST /auth/refresh` | Refresh cookie and CSRF token | 200 | 401, 403 |
| `POST /auth/logout` | Refresh cookie and CSRF token | 204 | 403 |
| `GET /auth/me` | Signed in | 200 | 401 |
| `POST /auth/organizer-requests` | Customer | 201 | 400, 409 |
| `GET /admin/organizer-requests?status=PENDING` | Admin | 200 | 400 |
| `POST /admin/organizer-requests/{id}/decision` | Admin | 200 | 400, 404, 409 |

`GET /.well-known/jwks.json` publishes the public keys for services on the private network.

```json
POST /api/v1/auth/register
{ "name": "Sara Demo", "email": "sara@demo.test", "password": "<password>" }

201 Created
{ "id": "1a2b...", "name": "Sara Demo", "email": "sara@demo.test", "roles": ["CUSTOMER"] }
```

```json
POST /api/v1/auth/login
{ "email": "sara@demo.test", "password": "<password>" }

200 OK
{ "accessToken": "<jwt>", "tokenType": "Bearer", "expiresIn": 900 }
```

```json
POST /api/v1/admin/organizer-requests/{id}/decision
{ "decision": "APPROVE" }
```

### 13.4 Event API (`event-service`)

| Method and path | Access | Success | Errors |
|---|---|---|---|
| `GET /events?q=&type=&page=&size=` | Public | 200 | 400 |
| `GET /events/{id}` | Public for published or cancelled; owner for drafts | 200 | 404 |
| `GET /events/{id}/details` | Same as above; composed by the gateway | 200 | 404, 503 |
| `GET /organizer/events` | Organizer | 200 | |
| `POST /events` | Organizer | 201 | 400 |
| `PUT /events/{id}` with `If-Match` | Owner | 200 | 400, 404, 409, 412 |
| `POST /events/{id}/publication` | Owner | 200 | 404, 409 |
| `POST /events/{id}/cancellation` | Owner | 202 | 404, 409 |

```json
POST /api/v1/events
{
  "title": "Cloud Native Day",
  "description": "Containers, IaC and observability.",
  "type": "CONFERENCE",
  "venue": "Auditorium A",
  "startsAt": "2027-01-12T08:00:00Z",
  "ticketCategories": [
    { "name": "Student", "price": "5.00", "currency": "EUR", "capacity": 120 }
  ]
}

201 Created
{
  "id": "3c4d...",
  "status": "DRAFT",
  "version": 1,
  "title": "Cloud Native Day",
  "ticketCategories": [ { "id": "9e8f...", "name": "Student", "price": "5.00", "currency": "EUR", "capacity": 120 } ]
}
```

The success response is abbreviated. Composed event details:

```json
200 OK
{
  "event": { "id": "3c4d...", "title": "Cloud Native Day", "status": "PUBLISHED" },
  "availability": {
    "status": "AVAILABLE",
    "categories": [ { "categoryId": "9e8f...", "available": 33 } ]
  }
}
```

If only availability fails, the response is still 200 with `"availability": { "status": "UNKNOWN", "categories": [] }`. If the event itself cannot be read, the response is 503.

### 13.5 Booking API (`booking-service`)

| Method and path | Access | Success | Errors |
|---|---|---|---|
| `GET /availability/events/{eventId}` | Public | 200 | 404 |
| `POST /bookings` with `Idempotency-Key` | Customer | 201 | 400, 404, 409, 429 |
| `GET /bookings` | Customer, own bookings | 200 | |
| `GET /bookings/{id}` | Owner | 200 | 404 |
| `GET /bookings/{id}/history` | Owner | 200 | 404 |
| `POST /bookings/{id}/checkout` with `Idempotency-Key` | Owner | 200 (free) or 202 (paid) | 400, 404, 409 |
| `POST /bookings/{id}/cancellation` | Owner | 200 or 202 (refund) | 404, 409 |
| `GET /organizer/events/{eventId}/sales` | Owning organizer | 200 | 404 |

```json
POST /api/v1/bookings
{ "eventId": "3c4d...", "categoryId": "9e8f...", "quantity": 2 }

201 Created
{
  "id": "8d3a...",
  "status": "HELD",
  "quantity": 2,
  "totalAmount": "10.00",
  "currency": "EUR",
  "expiresAt": "2027-01-10T09:25:00Z"
}
```

```json
POST /api/v1/bookings/{id}/checkout
{ "simulationScenario": "APPROVE" }

202 Accepted
{ "id": "8d3a...", "status": "PAYMENT_PENDING" }
```

`simulationScenario` (`APPROVE`, `DECLINE`, `UNAVAILABLE`, `DELAY`) exists only in development and demo environments. A reused `Idempotency-Key` with the same request returns the original result; with a different request it returns 409. Because read models are eventually consistent, `GET /bookings/{id}` immediately after a command reads the command-side state.

### 13.6 Payment Interface (`payment-service`)

`payment-service` has **no public business API**. It receives commands from Kafka. Its health and metrics endpoints are private.

| Provider simulator operation (private) | Success | Errors |
|---|---|---|
| `POST /provider/charges` with `Idempotency-Key` | 201 (approved or declined in the body) | 400, 409, 503 |
| `GET /provider/charges/{idempotencyKey}` | 200 | 404, 503 |
| `POST /provider/charges/{chargeId}/refunds` with `Idempotency-Key` | 201 | 404, 409, 503 |

A 503 from the simulator is defined to mean that no charge was made. A timeout means the outcome is unknown.

### 13.7 Operational Endpoints

Each service exposes private health endpoints (`/actuator/health`, aliased to `/health`) and metrics (`/actuator/prometheus`). Health returns 200 when healthy and 503 otherwise.

## 14. Project Management

### 14.1 Milestones

| Milestone | Goal | Tag |
|---|---|---|
| M1 | Definition, business model and reference architecture | `milestone-1` |
| M2 | Containers, local environment and continuous integration | `milestone-2` |
| M3 | Infrastructure as code and reconciler verification | `milestone-3` |
| M4 | Continuous deployment, reconciliation and security | `milestone-4` |
| M5 | Observability, load testing and final release | `milestone-5`, release `v1.0.0` |

### 14.2 Branching Strategy

Each milestone has an integration branch. From Milestone 2, each user story is developed on its own short-lived branch and reaches the milestone branch through a Pull Request.

```text
main
 └── milestone/m2-core-application
      ├── feature/6-service-foundation   --> Pull Request to the milestone branch
      ├── build/13-containerization      --> Pull Request to the milestone branch
      └── ci/14-continuous-integration   --> Pull Request to the milestone branch

End of milestone: milestone branch --> Pull Request to main
```

Story branches are named `<type>/<issue>-<description>`, with a type such as `feature`, `build`, `ci`, `docs` or `fix`.

#### Story Branches

1. Create the branch from the **updated** milestone branch.
2. Make one commit per logical change.
3. Open a Pull Request whose **base is the milestone branch**, and reference the story with `Refs #<issue>`.
4. Review the changed files and verify the acceptance criteria.
5. Merge with a **merge commit** (no squash).
6. Delete the story branch.

#### Milestone Branches

1. Create the milestone branch from the **updated `main`**, so that it contains all previous milestones.
2. Integrate the story branches into it.
3. At the end of the milestone, open a Pull Request to `main` and merge it with a **merge commit**.
4. Tag `main` with an annotated tag.

Milestone branches are kept as history. `main` always shows the latest accepted milestone. Fixes for a delivered milestone go through a new branch merged into `main`.

#### Continuous Integration

The workflow [`ci.yml`](.github/workflows/ci.yml) is introduced by US-14. Stories merged before it are verified manually, and the workflow then checks their code.

| Event | Branches | Checks | Image publication |
|---|---|---|---|
| Pull Request | Base `main` or `milestone/**` | Yes | No |
| Push, including merges | `main` and `milestone/**` | Yes | Yes, only if all checks pass |

| Job | Content |
|---|---|
| Java (one per service) | Checkstyle, unit and integration tests, packaging |
| Web application | ESLint, Prettier, unit tests, production build |
| Containers | Hadolint on every Dockerfile, Compose file validation |
| System | Builds all images, starts the environment and runs [`smoke-test.sh`](scripts/smoke-test.sh): web page, served configuration, service registration, gateway routing, one database per service and data persistence |
| Publish (push only) | Pushes the images to GitHub Container Registry |

Each job after the first three runs only if the previous checks succeed. Images are named `ghcr.io/elgmouad/event-ticketing-<component>:sha-<commit>`. The workflow uses the temporary `GITHUB_TOKEN`; only the publication job may write packages. The system job needs access to the public configuration repository.

### 14.3 Commit Convention

[Conventional Commits](https://www.conventionalcommits.org/): `<type>(optional scope): <description>`, in English, imperative mood, one logical change per commit.

| Type | Use |
|---|---|
| `feat` | New functionality |
| `fix` | Bug fix |
| `docs` | Documentation |
| `refactor` | Code change without behaviour change |
| `test` | Tests |
| `build`, `ci` | Build system and pipelines |
| `chore` | Repository maintenance |

### 14.4 Work Tracking

User stories are GitHub Issues labelled `user-story`, assigned to a milestone and tracked in the [Event Ticketing Platform project board](https://github.com/users/elgmouad/projects/7). GitHub is the source of truth for progress.

#### Project Views

| View | Layout | Purpose |
|---|---|---|
| `Backlog by Milestone` | Table grouped by milestone | Plan the content and priority of each milestone |
| `Kanban Board` | Board with one column per status | Follow the progress of each story |

#### Workflow

| Status | Meaning |
|---|---|
| Backlog | Planned, not ready to start |
| Ready To Do | Clear, with acceptance criteria and no blocking dependency |
| In Progress | Being worked on |
| Review | Pull Request open, waiting for verification |
| KO | Rejected during review or testing, to be fixed |
| Done | Verified and merged into the milestone branch |

```text
Backlog --> Ready To Do --> In Progress --> Review --> Done
                                ^              |
                                |              v
                                +----- KO <----+
```

Statuses are updated manually. A story Pull Request targets a milestone branch, where closing keywords are ignored, so its issue is **closed manually** after the merge, once all acceptance criteria are verified. The built-in project workflow then moves the closed issue to **Done**. Milestone 1 stories were delivered directly through the milestone Pull Request to `main`.

#### Priorities

The `Priority` field of the project uses MoSCoW values: `Must have`, `Should have` and `Could have`. Excluded items are listed under "Won't Have (This Time)" in the [backlog](docs/backlog/README.md).

#### Definition of Done

A story is **done** when its acceptance criteria are verified, its tasks are checked, relevant tests pass, documentation is updated and its Pull Request is merged into the milestone branch.

Planning documents: [backlog](docs/backlog/README.md), [user stories](docs/backlog/user-stories.md), [user story template](.github/ISSUE_TEMPLATE/user_story.md) and [Pull Request template](.github/PULL_REQUEST_TEMPLATE.md).

### 14.5 Repository Layout

```text
.
├── README.md
├── .github/         Issue and Pull Request templates
├── services/        Spring Boot services and the Maven aggregator (pom.xml)
├── web-app/         Angular application
├── docker/          Files mounted into containers (database initialization)
├── scripts/         Repository automation (GitHub milestones and issues)
├── docs/
│   ├── diagram/     Diagram sources (.bpmn, .mmd, src/*.py)
│   ├── img/         SVG exports
│   └── backlog/     Backlog and user stories
├── infra/           Terraform (network, compute, persistence)
└── (added later)
    └── .github/workflows/   CD pipeline
```

The configuration files served by `config-service` are in a separate repository, [Event-Ticketing-Config](https://github.com/elgmouad/Event-Ticketing-Config).

#### Build and Test

| Part | Folder | Command (Git Bash) |
|---|---|---|
| All services | `services/` | `sh discovery-service/mvnw -B verify` |
| Web application | `web-app/` | `npm ci`, then `npm run lint`, `npm test -- --watch=false` and `npm run build` |

The integration tests start PostgreSQL in a container ([Testcontainers](https://testcontainers.com/)), so Docker must be running.

### 14.6 Local Environment

The whole application runs with Docker Compose.

```bash
cp .env.example .env     # then replace every "change-me" value
docker compose up -d --build --wait
```

Open `http://localhost:8000`. Stop the environment with `docker compose down`. Add `--volumes` only to **delete the database data**.

#### Images

| Image | Build stage | Runtime stage | Runtime user |
|---|---|---|---|
| Java services | `maven:3.9-eclipse-temurin-25-alpine` | `eclipse-temurin:25-jre-alpine`: Java runtime only, without compiler or Maven | `app` (UID 10001) |
| `web-app` | `node:24-alpine` | `nginxinc/nginx-unprivileged:stable-alpine`: static files only, without Node.js | UID 101 |

Dependencies are resolved before the source code is copied, so that Docker can reuse the dependency layer. The Java application is split into layers for the same reason.

#### Networks and Volumes

| Network | Members | Purpose |
|---|---|---|
| `edge` | `web-app`, `api-gateway` | Web entry point |
| `backend` | Gateway, business services, discovery, configuration | Service communication; `config-service` reaches GitHub |
| `data` (internal) | Business services, PostgreSQL | Database access without outbound traffic |

Only `web-app` publishes a port, bound to the local machine by default. For development, `compose.dev.yaml` also publishes discovery (8761) and configuration (8888) on the local machine:

```bash
docker compose -f compose.yaml -f compose.dev.yaml up -d --build --wait
```

The volume `postgres-data` keeps the database data when containers are replaced. At first start, the script in `docker/postgres/init/` creates one database and one account for each business service. Changing a password in `.env` later does not change an account in an existing volume.

#### Booking data

`booking-service` keeps its own copy of the event data that booking needs. Until events arrive through Kafka, it reads them from the public API of `event-service`, with a time limit of two seconds. If `event-service` is down, events that `booking-service` already knows can still be booked. For that period the copy can be out of date.

A scheduled job in `booking-service` searches every 30 seconds for holds older than ten minutes. Each one expires in its own transaction. The version of a booking is unique in the event store: when two changes start from the same state, only one is saved, so tickets are never released twice.

Customers confirm free bookings, cancel bookings and read their history on the page "My bookings". Until payment is added, the checkout of a paid booking answers `409` with the problem type `payment-not-available`.

The stock is reserved with a conditional update, in the same transaction as the booking event, the current state, the idempotency key and the outbox message. The outbox messages are stored now and will be published when Kafka is added.

#### Accounts

`auth-service` creates the first administrator from `ADMIN_EMAIL` and `ADMIN_PASSWORD` when it starts, if no account uses that address. An existing account is never changed. No password is stored in Git.

A customer can ask for the organizer role on the account page. The administrator reviews requests on the page "Organizer requests". The new role is part of the next access token, so signing in again shows it at once.

Access tokens are signed with an RSA key. Without `AUTH_JWT_PRIVATE_KEY`, a temporary key is generated at each start: this is enough for development, but a deployment needs a fixed key. The public key is available to the services at `http://auth-service:8081/.well-known/jwks.json` and is not routed by the gateway.

Rate limiting of sign in and registration (response `429`) is not implemented yet.

