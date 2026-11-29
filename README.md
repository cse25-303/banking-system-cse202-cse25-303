# Banking System (CSE202 Object Oriented Analysis & Design with Java)

Student: Oteng Monameng, ID CSE25-303. A JavaFX banking application with a Java core model, controllers and an H2 database accessed through JDBC.

## Run it in GitHub Codespaces

1. On the repository page click **Code**, then **Codespaces**, then **Create codespace on main**. The first build takes a few minutes.
2. If VS Code shows *Restricted Mode*, click **Manage** and **Trust**.
3. Open the **Ports** tab at the bottom, find port **6080** (Desktop), and click the globe icon to open it in the browser. Click **Connect** and enter the password `bank123`. A small desktop appears.
4. In the VS Code **Terminal**, run:

```
bash scripts/run.sh
```

5. The login window opens on the desktop tab. On first launch the database is created and **10 sample customers are inserted automatically**.

| Role | Username | Password |
| --- | --- | --- |
| Administrator | `admin` | `admin123` |
| Individual customer | `kabo`, `naledi`, `tshepo`, `lesedi`, `mpho`, `onalenna` | `pass123` |
| Business customer | `kgalagadi_traders`, `delta_logistics`, `okavango_tours`, `baobab_foods` | `pass123` |

New customers can also register themselves with the **Register** button on the login screen.

If the window does not appear, run `echo $DISPLAY` (it should print `:1`) and start the command again with the desktop tab open.

## Run the tests

```
bash scripts/test.sh
```

This runs two integration tests. Every line should say PASS.

- `IntegrationTest`: controllers, core model, JDBC and database (38 checks, no screens).
- `GuiIntegrationTest`: types into the real JavaFX screens, clicks the buttons, then checks the database (28 checks, needs the desktop from step 3).

To insert the sample customers again at any time: `bash scripts/seed.sh` (it skips customers that already exist).

## Project structure

| Package | Layer | Classes |
| --- | --- | --- |
| `bank` | Core domain model | `User`, `Customer`, `IndividualCustomer`, `BusinessCustomer`, `Administrator`, `Account`, `SavingsAccount`, `InvestmentAccount`, `ChequeAccount`, `InterestBearing`, `Transaction`, enums |
| `bank.controller` | Controllers | `LoginController`, `AccountController`, `CustomerController`, `InterestController` |
| `bank.dao` | Data access (JDBC) | `Database`, `UserDAO`, `AccountDAO`, `TransactionDAO`, `SampleData` |
| `bank.ui` | Boundary (JavaFX) | `MainApp`, `LoginView`, `RegistrationView`, `AccountView`, `AdminView` |

The database schema is in `docs/schema.sql` and is created by `bank.dao.Database`. The database file is stored in the `data/` folder.

## Account rules

- **Savings:** opening deposit above 0, no withdrawals, 0.05% interest each month.
- **Investment:** opening deposit of at least BWP 500.00, deposits and withdrawals, 5% interest each month.
- **Cheque:** for employed individuals (employer name and address required), deposits and withdrawals, no interest. Business customers cannot open one.
