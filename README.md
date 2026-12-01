# REFOOD

REFOOD is a console-based Community Food Rescue and Redistribution Management System for **CC 204 Data Structures and Algorithms** and **CIT 207 Object-Oriented Programming**. It connects surplus food from registered donors with local pantries and charities. The program shows current stock and uses expiry and request order to decide what to distribute first.

Records and distribution history are stored in memory for the current session. Each launch starts with empty collections.

## Setup and run

Install a **JDK 17 or newer** and make sure `java` and `javac` are on your PATH. REFOOD uses standard Java for console input, dates, quantities, collections, and sorting. No external dependencies, database, or configuration are required.

Run these commands in PowerShell from the repository root. The temporary build folder keeps generated class files out of the source directory.

```powershell
java -version
javac -version
$build = Join-Path $env:TEMP ('REFOOD-build-' + [guid]::NewGuid())
New-Item -ItemType Directory -Path $build | Out-Null
$sources = (Get-ChildItem G.D/refoodsystem/*.java).FullName
javac --release 17 -Xlint:all -d $build $sources
if ($LASTEXITCODE -eq 0) { java -cp $build Main }
```

## Project structure

All Java files are under [G.D/refoodsystem](G.D/refoodsystem/). `Main.java` runs the console menus. `DonationManager.java` and `RecipientManager.java` own the main collections and CRUD operations. The organization, food, donation, request, and distribution classes model the records. `MatchingEngine.java`, `SortingManager.java`, and `ReportManager.java` handle allocation, ordering, and summaries. This README contains the class diagrams and demonstration guide.

## Menu guide

| Menu | How to use it |
| --- | --- |
| **1 Donors** | Register one organization. Enter categories such as `1,2,3` for Bakery, Grocery, and Restaurant. The organization receives one ID and uses it for all donations. |
| **2 Recipients** | Register a pantry or a charity. Enter the organization name, contact number, and the name of the person to ask for. |
| **3 Donations** | Select a donor, choose perishable or nonperishable, and enter one batch's food name, positive quantity, unit, and expiration date in `MM/DD/YYYY` format, such as `05/17/2028`. |
| **4 Food requests** | Select the recipient, pick a product from the available-food list, and enter the quantity. The selection supplies the food name and unit. |
| **5 Match donations to requests** | Allocate eligible stock to compatible requests. The results include the new distribution records. |
| **6 Sorted views** | Show the same records in entry order and sorted order. Donation keys are expiry and food name. Request keys are date and ID. |
| **7 Summary report** | Show record counts, eligible stock, outstanding requests, and allocated quantities by unit, followed by distribution history. |
| **0 Exit** | End the session. Inside a record submenu, `0` returns to the main menu. |

Each record submenu offers **Create**, **List**, **Find**, **Update**, and **Delete**. The ID prompt shows a summary of the choices and names the record type. Enter `0` to go back from numbered selection prompts. Type `:back` at a text, quantity, or date prompt to return to field selection during an update or cancel an unfinished creation. Donors and recipients each reject duplicate organization names paired with the same contact number. Use the existing ID to edit that registration.

### Update a record

1. Choose **Update** and enter the record's ID.
2. Select a field from the update menu. The menu shows the current values, including any changes you have already staged.
3. Enter a new value. Type **YES** to stage the validated change, or **NO** to return to field selection without applying it. For example, choose **Contact person** on a recipient to change whom to call.
4. Select another field, choose `0` to save the full draft, or choose `9` to cancel and discard all staged changes.

On a food request, the selected food supplies both name and unit. When the requested amount exceeds the stock for a different product, reduce the quantity before switching products. For deletions, type **YES** to confirm or **NO** to go back.

### Expiration dates

Enter a real calendar date in `MM/DD/YYYY` format. New or changed expiration dates must be today or later. **Remaining Shelf Life** shows the actual number of days, **Expires today** at zero, or how many days ago a batch expired. Previously recorded batches can expire as time passes. They stay visible in **Donations** and are excluded from matching, the request picker, and available stock totals.

Remove a donor's donations or a recipient's requests before deleting the organization. A request that has received an allocation is locked for edits so it cannot regain previously fulfilled quantity. It can still be read or deleted from active requests. Distribution history remains available after a source record is deleted.

## How the system works

1. `Main` creates a scanner and one instance of each manager. Those instances keep the same collections as the user navigates the menus. Managers assign positive IDs to their records.
2. Each `Donation` links a donor to one distinct `FoodItem` batch. `DonationManager.getAvailableFood()` groups batches whose quantity is positive and whose expiry is today or later. It groups by case-insensitive food name and unit. Bread batches of 12 and 18 pieces appear as one choice for 30 pieces. Bread in kilograms appears separately.
3. The request form uses the catalog to validate the requested amount. A request keeps the chosen name and unit so it can match across batches. Stock is deducted during distribution, so pending requests can compete for the same stock. Existing requests may be kept or reduced when stock has already fallen.
4. `MatchingEngine.matchDonations()` sorts donations by earliest expiry and requests by oldest date with ID as a tie-breaker. It skips unavailable batches, fulfilled requests, and food or unit mismatches. It allocates the smaller of the available and outstanding quantities, updates both balances, and creates a `Distribution`.
5. `ReportManager` reads live balances for the stock and demand totals. It reads allocation records for distributed totals and history. A distribution captures the food, unit, and recipient labels when it is created.

## Java class reference

File names below are relative to `G.D/refoodsystem/`. The code uses private fields. Record IDs are assigned once, while setters and update methods validate editable data.

### Console and CRUD

| File and class | Responsibilities and methods |
| --- | --- |
| `Main.java` · `Main` | `main()` starts the managers and scanner, routes menu choices, catches invalid operations, and exits cleanly if input closes. `donorAction()`, `recipientAction()`, `donationAction()`, and `requestAction()` connect the menus to CRUD. `createDonor()`, `createRecipient()`, `createDonation()`, and `createRequest()` collect validated inputs. `updateDonor()`, `updateRecipient()`, `updateDonation()`, and `updateRequest()` hold changes in a draft and call the relevant manager on save. `showSortedViews()` prints the entry order and sorted order. |
| `DonationManager.java` · `DonationManager` | Holds donor and donation lists and their ID counters. `registerDonor()` adds a donor after `requireUniqueDonor()` checks the organization and contact number. `createDonation()` checks the donor, batch, stock, and expiry before adding the donation. `findDonor()` and `findDonation()` resolve IDs. `displayDonors()` and `displayDonations()` print details. `getDonors()` and `getDonations()` return read-only list snapshots. `updateDonor()` updates the organization in place. `updateDonation()` validates the donor and replacement batch before applying either change. `requireUnsharedBatch()` checks one-batch ownership in the active collection. `deleteDonor()` checks for linked donations, and `deleteDonation()` removes the selected record. `getAvailableFood()` builds the live stock list for requests. |
| `DonationManager.java` · `DonationManager.AvailableFood` | Immutable stock summary for one request option. Its accessors `name()`, `unit()`, and `quantity()` expose the display name, unit, and decimal total across eligible batches. |
| `RecipientManager.java` · `RecipientManager` | Holds recipient and request lists and their ID counters. `registerRecipient()` constructs the selected subtype and checks for duplicates through `requireUniqueRecipient()`. `findRecipient()`, `displayRecipients()`, and `getRecipients()` provide ID lookup, details, and a list snapshot. `updateRecipient()` delegates validation to the model. `deleteRecipient()` checks for linked requests. `createRequest()` records demand for a registered recipient. `findRequest()` and `getRequests()` supply ID lookup and a list snapshot. `updateRequest()` replaces an unallocated request with validated fields while keeping its ID and date. `deleteRequest()` removes it from active demand. |

`Main.selectOrganization()`, `selectDonation()`, and `selectRequest()` print eligible IDs and summaries. `readRecordId()` allows a retry or a return to the menu. `readChoice()`, `readText()`, `readQuantity()`, and `readExpirationDate()` validate inputs. `showUpdateMenu()` displays draft values, and `confirmField()` stages a selected change after confirmation. `confirm()` is shared between field edits and deletion.

### Models

| File and class | Responsibilities and methods |
| --- | --- |
| `User.java` · `User` | Abstract base for registered organizations. Holds ID, organization name, and contact number. `getId()`, `getUserName()`, and `getContact()` read them. `setUserName()`, `setContact()`, and `updateDetails()` use `required()` to validate editable fields. `displayInfo()` calls `getIdLabel()` and `getRole()` for the record's labels. `matchesOrganization()` compares the name and contact number to help managers catch duplicate registrations. |
| `Donor.java` · `Donor` | Extends `User` with a set of categories. `getCategories()` returns a read-only copy. `setCategories()` and `updateDetails()` call `checkedCategories()` to require at least one valid category. `getRole()` uses `describeCategories()` to show the selected labels. `getIdLabel()` returns Donor ID. |
| `Donor.java` · `Donor.Category` | Defines the Bakery, Grocery, and Restaurant constants and their display labels. `toString()` returns the label used by donor lists. |
| `Recipient.java` · `Recipient` | Abstract organization subtype that holds a `contactPerson`. `getContactPerson()` reads it. `setContactPerson()` and `updateDetails()` validate it through `checkedContactPerson()`. `displayInfo()` adds it to the organization details. `getIdLabel()` returns Recipient ID. |
| `CommunityPantry.java` · `CommunityPantry` | Option 1 in recipient registration. The constructor forwards the name and contact details to `Recipient`. `getRole()` supplies the pantry role. |
| `CharityOrganization.java` · `CharityOrganization` | Option 2 in recipient registration. Uses the same shared fields and validation. `getRole()` supplies the charity role. |
| `FoodItem.java` · `FoodItem` | Abstract food batch with name, quantity, unit, and expiry. Getters read each field and setters validate it. `getExpiryDate()` returns the parsed date for comparisons. `getExpirationDate()` formats that date for the console. `getStockKey()` and `stockKey()` normalize name and unit for grouping and matching. `parseExpirationDate()` strictly parses the entered date. `formatDate()` applies the shared display format, and `describeShelfLife()` reports the exact difference between today and expiration. `displayInfo()` includes the subtype's `getFoodType()`. |
| `PerishableFood.java` · `PerishableFood` | The perishable subtype used by the donation form. Its constructor uses batch validation inherited from `FoodItem`. `getFoodType()` supplies the perishable label. |
| `NonPerishableFood.java` · `NonPerishableFood` | The shelf-stable subtype. Uses the same batch validation and recorded expiry. `getFoodType()` supplies the nonperishable label. |
| `Donation.java` · `Donation` | Stores ID, donor, and food batch. `getId()`, `getDonor()`, and `getFoodItem()` expose them. The manager uses `setDonor()` and `setFoodItem()` to change links. `getAvailableQuantity()` reads the batch stock, and `isAvailable()` checks stock and expiry. `reduceQuantity()` validates and deducts an allocation. `displayInfo()` shows batch, donor, and remaining stock. |
| `FoodRequest.java` · `FoodRequest` | Holds ID, recipient, food name, unit, date, original demand, outstanding demand, and allocation status. The corresponding getters read them. `reduceRemaining()` validates and deducts delivered stock. `hasAllocations()` tells the manager whether edits are allowed. `displayInfo()` shows the original and outstanding quantities. |
| `Distribution.java` · `Distribution` | Records one allocation with ID, links to its donation and request, quantity, and date. Getters expose those values and the captured unit. `displayInfo()` shows the allocation and the food and recipient labels captured when it was made. |

### Sorting, matching, and reports

| File and class | Responsibilities and methods |
| --- | --- |
| `SortingManager.java` · `SortingManager` | `sortDonationsByExpiry()` compares expiry first and case-insensitive food name second. Equal keys keep their entry order. `sortRequestsByDate()` compares request date first and ID second. Both methods sort a copy and return a read-only view of its order. |
| `MatchingEngine.java` · `MatchingEngine` | Stores the sorting manager, allocation history, and next distribution ID. `matchDonations()` sorts each input list once, checks eligibility and compatibility, updates both balances, and returns the allocations from the current run. `getDistributions()` returns a history snapshot. |
| `ReportManager.java` · `ReportManager` | `generateSummary()` counts organizations and records, and uses `addQuantity()` to accumulate three sets of quantities by unit. `displayDistributions()` prints the history or an empty-history message. |

## UML class diagrams

Hollow triangles point to parent classes. Solid associations show stored relationships. Their multiplicities describe the registered records. Dashed arrows show dependencies.

~~~mermaid
classDiagram
    direction TB
    class User {
        <<abstract>>
        -int id
        -String userName
        -String contact
        +updateDetails(name, contact)
        +getRole() String
        #getIdLabel() String
        +displayInfo()
    }
    class Donor {
        -EnumSet~Category~ categories
        +getCategories() Set
        +setCategories(categories)
        +getRole() String
    }
    class DonorCategory {
        <<enumeration>>
        BAKERY
        GROCERY
        RESTAURANT
        -String label
        +toString() String
    }
    class Recipient {
        <<abstract>>
        -String contactPerson
        +getContactPerson() String
        +setContactPerson(contactPerson)
        +displayInfo()
    }
    class CommunityPantry {
        +getRole() String
    }
    class CharityOrganization {
        +getRole() String
    }
    User <|-- Donor
    User <|-- Recipient
    Recipient <|-- CommunityPantry
    Recipient <|-- CharityOrganization
    Donor ..> DonorCategory : Category enum
~~~

`DonorCategory` in the diagram is the nested type `Donor.Category`.

~~~mermaid
classDiagram
    direction LR
    class Donation {
        -int id
        -Donor donor
        -FoodItem foodItem
        +getAvailableQuantity() double
        +isAvailable(today) boolean
        +reduceQuantity(amount)
    }
    class FoodItem {
        <<abstract>>
        -String name
        -double quantity
        -String unit
        -LocalDate expirationDate
        +getExpiryDate() LocalDate
        +getFoodType() String
        +describeShelfLife() String
    }
    class PerishableFood {
        +getFoodType() String
    }
    class NonPerishableFood {
        +getFoodType() String
    }
    Donation "1" -- "1" FoodItem : food batch
    FoodItem <|-- PerishableFood
    FoodItem <|-- NonPerishableFood
~~~

~~~mermaid
classDiagram
    direction TB
    class FoodRequest {
        -int id
        -Recipient recipient
        -String foodName
        -String unit
        -double quantity
        -LocalDate requestDate
        -double remainingQuantity
        -boolean hasReceivedAllocation
        +getRemainingQuantity() double
        +reduceRemaining(amount)
        +hasAllocations() boolean
    }
    class Distribution {
        -int id
        -Donation donation
        -FoodRequest request
        -double quantity
        -LocalDate distributionDate
        -String foodName
        -String foodUnit
        -String recipientName
        +getQuantity() double
        +displayInfo()
    }
    Donor "1" -- "0..*" Donation : supplies
    Recipient "1" -- "0..*" FoodRequest : submits
    Donation "1" -- "0..*" Distribution : provides stock
    FoodRequest "1" -- "0..*" Distribution : receives stock
~~~

~~~mermaid
classDiagram
    direction TB
    class Main {
        +main(args)$
    }
    class DonationManager {
        -List~Donor~ donors
        -List~Donation~ donations
        -int nextDonorId
        -int nextDonationId
        +registerDonor(name, contact, categories) Donor
        +createDonation(donorId, food) Donation
        +getAvailableFood() List
    }
    class AvailableFood {
        <<record>>
        +name() String
        +unit() String
        +quantity() BigDecimal
    }
    class RecipientManager {
        -List~Recipient~ recipients
        -List~FoodRequest~ requests
        -int nextRecipientId
        -int nextRequestId
        +registerRecipient(type, name, contact, contactPerson) Recipient
        +createRequest(recipientId, food, quantity, unit) FoodRequest
        +updateRequest(id, recipientId, food, quantity, unit)
    }
    class MatchingEngine {
        -List~Distribution~ distributions
        -SortingManager sortingManager
        -int nextDistributionId
        +matchDonations(donations, recipients) List
        +getDistributions() List
    }
    class SortingManager {
        +sortDonationsByExpiry(donations) List
        +sortRequestsByDate(requests) List
    }
    class ReportManager {
        +generateSummary(donations, recipients, distributions) String
        +displayDistributions(distributions)
    }
    Main ..> DonationManager
    Main ..> RecipientManager
    Main ..> MatchingEngine
    Main ..> SortingManager
    Main ..> ReportManager
    DonationManager ..> AvailableFood : creates stock summaries
    MatchingEngine ..> DonationManager
    MatchingEngine ..> RecipientManager
    MatchingEngine --> SortingManager
    ReportManager ..> DonationManager
    ReportManager ..> RecipientManager
~~~

`AvailableFood` is the nested record `DonationManager.AvailableFood`.

## Data structures

| Structure | What it stores and why |
| --- | --- |
| `LinkedList<Donation>` | Donation batches in entry order. New donations append to the tail. Traversal suits stock checks and eligibility scans, and removing a located item does not shift other elements. ID lookup is a linear scan. |
| `TreeMap<String, Double>` | Three report maps store eligible stock, outstanding demand, and distributed totals by unit. They combine case variations of unit names and keep keys in a predictable order. |
| `LinkedHashMap<List<String>, AvailableFood>` | The stock catalog groups batches by normalized name and unit while keeping the first appearance of each product. It combines stock in one pass through donations. |
| `ArrayList` | Holds donors, recipients, requests, and distribution history in entry order. Used for sorting copies because it provides indexed access. |
| `EnumSet<Donor.Category>` | Holds each donor's distinct categories. It supports the fixed set of enum values and presents them in declaration order. |

The object sorts call `List.sort()` on `ArrayList` copies with two-key comparators. The TreeMaps serve the reports. Use **Before sorting** and **After sorting** to verify that the console displays the same objects in both orders.

## Testing and debugging

The repository has no automated test suite. Run the clean-build commands above, then use this console walkthrough to demonstrate the interactions.

1. Register one donor with all three categories and a recipient with a named contact. Use **Find by ID** to check the summaries. Choose the contact person as the only field to update, confirm with YES, and save with 0. Verify that the number and name stay the same. Then stage a change and cancel with 9 to verify that the saved name remains.
2. Create multiple batches under the same donor. For the primary sort, add a later-expiring batch before an earlier one. For the secondary sort, add same-date products in reverse alphabetical order. Enter two batches of the same name and unit with different capitalization to test stock grouping.
3. Create two requests on the same day. Try requesting more than the available amount, then enter a valid amount. Choose just the quantity field, confirm the change, and then save. Use **Sorted views** to check the two-key comparisons and the before-and-after display.
4. Choose **Match donations to requests**. Check that the earliest eligible batch is used first and that both quantities decrease. Verify the history and totals under **Summary report**. Try editing an allocated request, and run matching again when no compatible stock and demand remain.
5. Test deletion with `NO` and `YES`. Try deleting an organization with linked records first. Try an unknown ID, `NaN`, `0`, a past expiry, or an invalid date such as `02/30/2099` to see the validation messages.

| If you see | Check here |
| --- | --- |
| `javac` is missing or `--release 17` fails | Confirm that the JDK is installed, on PATH, and version 17 or later. |
| `Could not find or load main class Main` | Check compilation and make sure `java -cp` points to the temporary build folder from the setup command. |
| A food is missing from the request menu | Check its expiry and remaining stock. Trace `Main.requestAction()` to `DonationManager.getAvailableFood()` and `Donation.isAvailable()`. |
| An allocation is missing or smaller than expected | Check available quantity, outstanding demand, and earlier requests. Trace `MatchingEngine.matchDonations()` and verify that both names and units match. |
| An edit or deletion is refused | Read the ID summary and the manager's message. Check whether the organization already exists under another ID, has dependent records, or the request has received a distribution. |
| Records disappeared after a restart | The session data is in memory. Use the walkthrough to enter it again. |

## Rubric coverage

| Requirement | Where to demonstrate it |
| --- | --- |
| **CC 204** · Two learned data structures and documentation of their use | Show the donation `LinkedList`, the report `TreeMap`, and the data structures table. |
| **CC 204** · Two-level non-tree object sorting with before and after displays | Run both **Sorted views** and trace the comparators and `List.sort()` in `SortingManager`. |
| **CIT 207** · Encapsulation, inheritance, abstraction, and polymorphism | Show the validated setters and private fields. Trace the abstract types and demonstrate how concrete organizations and food items provide their own display labels. |
| **CIT 207** · One-to-one, one-to-many, and consistent UML | Show the distinct batch per donation, multiple donations under one donor, and multiple requests under one recipient. Compare these links with the UML multiplicities. |
| **Both** · Interactive CRUD, real-world logic, validation, and maintainability | Use the walkthrough to show CRUD, stock selection, partial updates, allocation by expiry and request order, and error handling. |
| **Both** · Presentation, Q&A, and peer and self-evaluation | These are course submission and presentation activities. Use the walkthrough and class reference to prepare. |
