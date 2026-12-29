# User Registration

## Overview
Creates an inactive account and sends an activation email.
The account becomes active after email verification.

## Register Flow

```mermaid
flowchart TD
    A[POST register] --> K{Is cooldown active for this mail?}
    K -- Yes --> H[Do nothing retun 429]
    K -- No -->B{Is mail already registered}
    B -- Yes --> D{Is user active?}
    B -- No --> C[Save user and save verification token and outbox event]
    D -- Yes --> F[Save account already exists outbox event]
    D -- No --> G[Revoke register tokens, create new token, save outbox event ]
    C -.-> I[(Outbox table)]
    G -.-> I
    F -.-> I
    F --> J[Return generic 202 response with MessageResponse]
    G --> J
    C --> J
    I -.scheduled job.-> O[Kafka]
    O -.consume.-> P{Event Type}
    E -.in-app.-> X[Welcome notification]
    E -.mail.-> W[Welcome mail]
    P -.WELCOME.-> E{Notification Preferences}
    P -.REGISTER_ATTEMPT.-> Q{Notification Preferences}
    P -.REGISTER_VERIFICATION.-> R[Send Activation Email]
    Q -.inn-app.-> S[Create in app notification]
    Q -.email.-> T[Send warning email]
    R -.clicks activation link.-> U[user enters password]
    U --> V{Token and password valid?}
    V -- Yes --> Y[Activate user mark token as used, save welcome outbox event, response status is 204]
    Y -.WELCOME.-> I
    V -- No --> Z[Return generic 401 response with MessageResponse]
```

## API
POST /register

| Status | Meaning |
|---|---|
| 202 | Request accepted, check your email |
| 400 | Validation error |
| 429 | Cooldown active, retry later |

POST /verify

| Status | Meaning                             |
|--------|-------------------------------------|
| 204    | No content, redirect to url from fe |
| 400    | Validation error                    |
| 401    | If authorization fails              |

## Validation

| Field | Rules | Error keys |
|---|---|---|
| name | Required | name.blank.error |
| mail | Required, valid email | mail.blank.error, mail.format.error |
| password | Required; at least 1 lowercase, 1 uppercase, 1 digit, 1 of @$!%*?&# | password.blank.error, password.complexity.error |
| mobileNumber | Required; 10–15 digits, optional leading + | number.blank.error, number.format.error |
| birthDate | Required, in the past, minimum age XX | birthDate.blank.error, birthDate.past.error |


## Verification
1. User opens the link from the email (valid for 24 hours).
2. User enters the password on the verification page.
3. Token must be unexpired, unused and not revoked; password must match.
4. User is activated and the token is marked as used.

## Design Decisions
- Same response for all accepted requests, to prevent email enumeration.
- Cooldown: one request per email every 3 minutes.
- Only the token hash is stored in the verification token table.
- Outbox + Kafka: emails are sent asynchronously and events are not lost.
