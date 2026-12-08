# Backlog

> **Status:** initial plan. The user stories are tracked as GitHub Issues in the [Event Ticketing Platform project board](https://github.com/users/elgmouad/projects/7), which is the source of truth for current progress.

## Milestones

| Milestone | Stories | Must | Should | Could |
|---|---|---|---|---|
| M1 - Definition and Architecture | US-01 to US-03 | 3 | 0 | 0 |
| M2 - Core Application, Containers and CI | US-04 to US-14 | 9 | 2 | 0 |
| M3 - Booking Events and Infrastructure as Code | US-18 | 1 | 0 | 0 |
| M4 - Resilience, Delivery and Security | US-15 to US-17, US-19 to US-21 | 4 | 2 | 0 |
| M5 - Advanced Patterns, Observability and Release | US-22 to US-25 | 3 | 0 | 1 |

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
| US-07 | [Request and approve the organizer role](user-stories.md#us-07) | M2 | Should | UC-08, UC-13 |
| US-08 | [Create and publish an event](user-stories.md#us-08) | M2 | Must | UC-09, UC-10 |
| US-09 | [Browse published events](user-stories.md#us-09) | M2 | Must | UC-01 |
| US-10 | [Hold tickets without overselling](user-stories.md#us-10) | M2 | Must | UC-04 |
| US-11 | [Expire unpaid holds](user-stories.md#us-11) | M2 | Must | UC-14 |
| US-12 | [Manage my bookings](user-stories.md#us-12) | M2 | Should | UC-06, UC-07 |
| US-13 | [Run the application with containers](user-stories.md#us-13) | M2 | Must | - |
| US-14 | [Verify every change with continuous integration](user-stories.md#us-14) | M2 | Must | - |
| US-15 | [Pay for a booking](user-stories.md#us-15) | M4 | Must | UC-05 |
| US-16 | [Refund a payment](user-stories.md#us-16) | M4 | Must | UC-07, UC-15 |
| US-17 | [Cancel an event](user-stories.md#us-17) | M4 | Should | UC-11 |
| US-18 | [Provision the infrastructure with Terraform](user-stories.md#us-18) | M3 | Must | - |
| US-19 | [Deploy automatically](user-stories.md#us-19) | M4 | Must | - |
| US-20 | [Stay usable when a dependency fails](user-stories.md#us-20) | M4 | Should | UC-01, UC-05 |
| US-21 | [Protect the platform](user-stories.md#us-21) | M4 | Must | UC-02, UC-03 |
| US-22 | [Follow sales with read models](user-stories.md#us-22) | M5 | Could | UC-12, UC-06 |
| US-23 | [Observe the platform](user-stories.md#us-23) | M5 | Must | - |
| US-24 | [Measure behaviour under load](user-stories.md#us-24) | M5 | Must | - |
| US-25 | [Publish the final release](user-stories.md#us-25) | M5 | Must | - |

## Prioritization (MoSCoW)

Priorities follow the [MoSCoW technique](https://www.agilebusiness.org/?p=1907). Each priority is relative to the milestone of the story.

| Priority | Meaning in this project |
|---|---|
| Must have | The milestone fails without it: course deliverable, essential business flow or its consistency and security |
| Should have | Important but not vital; may move to a later milestone if capacity is short |
| Could have | Desirable; first to be dropped if the schedule is at risk |
| Won't have (this time) | Explicitly outside the first release |

MoSCoW guidance limits Must items by **effort**, commonly to about 60%. Stories are not estimated yet, so this balance cannot be checked. It must be reviewed after estimation, before starting each milestone; large Must stories should then be split.

### Won't Have (This Time)

- Entrance check-in and QR codes
- Email verification and password reset
- User notifications
- Self-service account deletion
- Administration supervision screens
- Seat maps and a real payment gateway
