# Repository Instructions

- Read the [project proposal](docs/project-proposal.md) for the project's goals and scope.
- The project uses [docs/diagrams.drawio](docs/diagrams.drawio) for the use case diagram, sequence diagrams, and class diagram.
- Format all commit messages according to the [Conventional Commits 1.0.0 specification](https://www.conventionalcommits.org/en/v1.0.0/#specification).

## Build and run

- Use JDK 17 or later. From the repository root, run `./run.sh` on macOS or Linux, or `.\run.bat` on Windows. Both scripts compile for Java 17 into `out/` using the bundled FlatLaf JAR, then launch the Swing app.
- After compiling the app, compile the tests with `javac -encoding UTF-8 --release 17 -cp out -d out test/equipmentdesk/*.java test/equipmentdesk/domain/*.java`, then run each one with `java -cp out` followed by `equipmentdesk.AuthenticationTest`, `equipmentdesk.InventoryTest`, `equipmentdesk.LoanTest`, or `equipmentdesk.domain.InventoryDomainTest`. The tests use temporary stores and exercise expected save failures, so logged save warnings are normal.

## Source layout

- [Main.java](src/equipmentdesk/Main.java) initializes the Swing app and wires the controllers to shared application data and storage.
- In `src/equipmentdesk/`, `ui/` contains the Swing windows and components, `controller/` exposes application operations to the UI, `domain/` defines the lending model, and `storage/` contains `AppData` and `DataStore`.
- The first launch prompts for a Staff NetID, full name, and password. Later launches open the sign-in screen. Staff can create accounts from Accounts and share the displayed setup code directly with the account holder.
- Accounts and credential hashes are stored in `${user.home}/.equipmentdesk/accounts.properties`. Inventory, requests, and loans are stored in `${user.home}/.equipmentdesk/inventory.properties`.
