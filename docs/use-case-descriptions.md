# Equipment Management System use case descriptions

The [use case diagram](diagrams/use-case-diagram.png) groups account holders into two roles. Borrowers are students, TAs, or professors. Admins are student workers or staff members.

The **Related use cases** row lists the diagram’s explicit relationships. An `«include»` relationship identifies a required step. An `«extend»` relationship identifies optional behavior.

## Account access

| UC Reference Name/Number | UC-01 — Set up password |
| --- | --- |
| **Overview** | The account holder enters their NetID, the setup code provided by Staff, and a new password. The system verifies the code and saves the password for future sign-ins. |
| **Related use cases** | None |
| **Actors** | Account holder |

| UC Reference Name/Number | UC-02 — Sign in |
| --- | --- |
| **Overview** | The account holder enters their NetID and password. The system verifies the credentials, checks that the account is active, and opens the workspace for the account holder’s role. |
| **Related use cases** | None |
| **Actors** | Account holder |

| UC Reference Name/Number | UC-03 — Sign out |
| --- | --- |
| **Overview** | The account holder signs out. The system ends the session and returns to the sign-in screen. |
| **Related use cases** | None |
| **Actors** | Account holder |

## Borrowing equipment

| UC Reference Name/Number | UC-04 — Search equipment |
| --- | --- |
| **Overview** | The borrower enters all or part of an equipment name. The system displays matching models in the catalog. |
| **Related use cases** | None |
| **Actors** | Borrower |

| UC Reference Name/Number | UC-05 — View equipment availability |
| --- | --- |
| **Overview** | The borrower checks a model in the catalog to see how many units are currently available for checkout. |
| **Related use cases** | None |
| **Actors** | Borrower |

| UC Reference Name/Number | UC-06 — Request checkout |
| --- | --- |
| **Overview** | The borrower requests a unit of a selected model. If a unit is available and the borrower is within their borrowing limit, the system reserves a unit and records a pending request. |
| **Related use cases** | None |
| **Actors** | Borrower |

| UC Reference Name/Number | UC-07 — Extend loan |
| --- | --- |
| **Overview** | The borrower requests more time on an active loan. The system extends the due date if all items pass examination. If any item is damaged or missing, the system closes the loan. |
| **Related use cases** | Includes UC-13 — Confirm equipment examination. |
| **Actors** | Borrower, with an Admin performing the examination |

| UC Reference Name/Number | UC-08 — Return equipment |
| --- | --- |
| **Overview** | The borrower initiates a return and presents the equipment and any borrowed accessories for examination. Once the admin confirms the results, the system closes the loan and updates each item’s status. |
| **Related use cases** | Includes UC-13 — Confirm equipment examination. |
| **Actors** | Borrower, with an Admin performing the examination |

| UC Reference Name/Number | UC-09 — View my requests and loans |
| --- | --- |
| **Overview** | The borrower reviews their checkout requests and loans to check request decisions, loan statuses, and due dates. |
| **Related use cases** | None |
| **Actors** | Borrower |

## Lending counter

| UC Reference Name/Number | UC-10 — Review checkout requests |
| --- | --- |
| **Overview** | The admin reviews a pending request and approves or rejects it. Approval keeps the unit reserved for pickup. Rejection releases the unit for other borrowers. |
| **Related use cases** | None |
| **Actors** | Admin |

| UC Reference Name/Number | UC-11 — Process checkout |
| --- | --- |
| **Overview** | The admin selects an approved request and issues the reserved unit to the borrower. The system records the loan, sets the due date, and marks the issued items as checked out. |
| **Related use cases** | Optionally extended by UC-12 — Include accessories. |
| **Actors** | Admin |

| UC Reference Name/Number | UC-12 — Include accessories |
| --- | --- |
| **Overview** | During device checkout, the admin selects available accessories associated with the device. The system records the selected accessories on the same loan as the device. |
| **Related use cases** | Extends UC-11 — Process checkout. |
| **Actors** | Admin through UC-11 |

| UC Reference Name/Number | UC-13 — Confirm equipment examination |
| --- | --- |
| **Overview** | The admin examines each item on the loan, marks it as available, damaged, or missing, and confirms the results. The system uses those results to complete the extension or return. |
| **Related use cases** | Included by UC-07 — Extend loan and UC-08 — Return equipment. |
| **Actors** | Admin |

## Staff administration

| UC Reference Name/Number | UC-14 — View holder and loan history |
| --- | --- |
| **Overview** | A staff member looks up an item by asset ID to identify its current holder, if any, and review its previous loans. |
| **Related use cases** | None |
| **Actors** | Staff |

| UC Reference Name/Number | UC-15 — Manage inventory |
| --- | --- |
| **Overview** | A staff member adds equipment models, registers individual units by asset ID, links accessories to devices, and updates item statuses. |
| **Related use cases** | None |
| **Actors** | Staff |

| UC Reference Name/Number | UC-16 — Manage accounts |
| --- | --- |
| **Overview** | A staff member reviews existing accounts, creates accounts with assigned roles, or deactivates accounts. For each new account, the system displays a setup code for the staff member to share with the account holder. |
| **Related use cases** | None |
| **Actors** | Staff |

| UC Reference Name/Number | UC-17 — Create initial Staff account |
| --- | --- |
| **Overview** | On first launch, a staff member enters their NetID, full name, and password. The system creates the first Staff account so the staff member can sign in and manage other accounts. |
| **Related use cases** | None |
| **Actors** | Staff |
