# Backlog

> **Status:** draft, to be reviewed before the GitHub Issues are created. Once the Issues exist, GitHub becomes the source of truth for progress; this folder keeps the initial plan.

## Milestones

| Milestone | Stories | Must | Should |
|---|---|---|---|
| M1 - Definition and Architecture | US-01 to US-03 | 3 | 0 |
| M2 - Core Application, Containers and CI | US-04 to US-14 | 11 | 0 |
| M3 - Booking Events and Infrastructure as Code | US-15 to US-18 | 4 | 0 |
| M4 - Resilience, Delivery and Security | US-19 to US-21 | 3 | 0 |
| M5 - Advanced Patterns, Observability and Release | US-22 to US-25 | 3 | 1 |

The distribution of application features across milestones is a **proposal**. The course defines the infrastructure and delivery goals of each milestone, not the order of the features.

## Story Index

| ID | Story | Milestone | Priority | Use cases |
|---|---|---|---|---|
| US-01 | [Document the business domain and use cases](user-stories.md#us-01) | M1 | Must | All (definition) |
| US-02 | [Document the cloud reference architecture](user-stories.md#us-02) | M1 | Must | - |
| US-03 | [Organize the project workflow](user-stories.md#us-03) | M1 | Must | - |
| US-04 | [Register an account](user-stories.md#us-04) | M2 | Must | UC-02 |
| US-05 | [Sign in and sign out](user-stories.md#us-05) | M2 | Must | UC-03 |
| US-06 | [Set up the service foundation](user-stories.md#us-06) | M2 | Must | - |
| US-07 | [Request and approve the organizer role](user-stories.md#us-07) | M2 | Must | UC-08, UC-13 |
| US-08 | [Create and publish an event](user-stories.md#us-08) | M2 | Must | UC-09, UC-10 |
| US-09 | [Browse published events](user-stories.md#us-09) | M2 | Must | UC-01 |
| US-10 | [Hold tickets without overselling](user-stories.md#us-10) | M2 | Must | UC-04 |
| US-11 | [Expire unpaid holds](user-stories.md#us-11) | M2 | Must | UC-14 |
| US-12 | [Manage my bookings](user-stories.md#us-12) | M2 | Must | UC-06, UC-07 |
| US-13 | [Run the application with containers](user-stories.md#us-13) | M2 | Must | - |
| US-14 | [Verify every change with continuous integration](user-stories.md#us-14) | M2 | Must | - |
| US-15 | [Pay for a booking](user-stories.md#us-15) | M3 | Must | UC-05 |
| US-16 | [Refund a payment](user-stories.md#us-16) | M3 | Must | UC-07, UC-15 |
| US-17 | [Cancel an event](user-stories.md#us-17) | M3 | Must | UC-11 |
| US-18 | [Provision the infrastructure with Terraform](user-stories.md#us-18) | M3 | Must | - |
| US-19 | [Deploy automatically](user-stories.md#us-19) | M4 | Must | - |
| US-20 | [Stay usable when a dependency fails](user-stories.md#us-20) | M4 | Must | UC-01, UC-05 |
| US-21 | [Protect the platform](user-stories.md#us-21) | M4 | Must | UC-02, UC-03 |
| US-22 | [Follow sales with read models](user-stories.md#us-22) | M5 | Should | UC-12, UC-06 |
| US-23 | [Observe the platform](user-stories.md#us-23) | M5 | Must | - |
| US-24 | [Measure behaviour under load](user-stories.md#us-24) | M5 | Must | - |
| US-25 | [Publish the final release](user-stories.md#us-25) | M5 | Must | - |

## Priority

| Priority | Meaning |
|---|---|
| Must | Required to deliver the milestone |
| Should | Important; may move if the milestone is at risk |
| Could | Optional |
