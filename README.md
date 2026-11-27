# Event Ticketing Platform

A cloud-native application to publish university events and conferences and to book tickets for them.

> **Project status:** Milestone 1, definition and design. This document describes the **target** system. No application code exists yet.
>
> Course project for *Cloud Computing: Fundamentals and Infrastructure*, Master's Degree in Computer Engineering, University of Granada.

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

## 2. Business Context

### 2.1 System Context Diagram

![System context diagram](docs/img/01-system-context.svg)

Source: [`01-system-context.mmd`](docs/diagram/01-system-context.mmd)

The diagram shows the platform as a single system, the people who use it and the external system it depends on. The payment provider is external from a business point of view and is replaced by a simulator in this project.

### 2.2 Actors

![Actors diagram](docs/img/02-actors.svg)

Source: [`02-actors.mmd`](docs/diagram/02-actors.mmd)

| Actor | Type | Description | Main goals |
|---|---|---|---|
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

Source: [`03-booking-lifecycle.mmd`](docs/diagram/03-booking-lifecycle.mmd)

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
