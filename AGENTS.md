# Repository Instructions

- Read the [project proposal](docs/project-proposal.md) for the project's goals and scope.
- The project uses [docs/diagrams.drawio](docs/diagrams.drawio) for the use case diagram, sequence diagrams, and class diagram.
- Format all commit messages according to the [Conventional Commits 1.0.0 specification](https://www.conventionalcommits.org/en/v1.0.0/#specification).

## Build and run

- Use JDK 17 or later. From the repository root, run `./run.sh` on macOS or Linux, or `.\run.bat` on Windows. Both scripts compile for Java 17 into `out/` using the bundled FlatLaf JAR, then launch the Swing app.

## Source layout

- [Main.java](src/equipmentdesk/Main.java) initializes the Swing app and wires the controllers to shared application data and storage.
- In `src/equipmentdesk/`, `ui/` contains the Swing windows and components, `controller/` exposes application operations to the UI, `domain/` defines the lending model, and `storage/` contains `AppData` and `DataStore`.
- The app opens to the sign-in screen. Authentication, lending workflows, and persistence still contain TODO stubs.
