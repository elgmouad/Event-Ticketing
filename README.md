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
