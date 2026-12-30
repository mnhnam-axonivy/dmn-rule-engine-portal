# DMN Rule Engine

*[Deutsche Version](README_DE.md)*

Keep the business rules of your processes in [DMN](https://www.omg.org/dmn/) decision tables, as `.dmn` files of your Axon Ivy project. The DMN engine of Apache KIE evaluates them inside the Axon Ivy Engine, so there is nothing else to install or run.

- **Business Rule element:** a process element that evaluates a decision with your process data and writes the result back.
- **Java API:** `RuleEngine.evaluate` evaluates a decision from your own code.
- **Rule dashboard:** see the DMN rules of your application and what each rule decides, and change a rule at runtime in the DMN editor of Apache KIE, with versions you activate and roll back, also in the Axon Ivy Portal.
- **Clear errors:** every error is a BPMN error whose code starts with `rule:engine`, so one error boundary event catches all of them.

## Demo

The demo pages are in English, German, French, Spanish and Japanese.

### Invoice discount

Start **Rule Engine Demo: invoice discount**. It shows an invoice with six lines, whose discounts are decided by the table of `dmn/invoice-discount.dmn`. Change the invoice and click **Apply rules** to see the discounts, the total and the rule that decided.

Try these:

1. **Customer tier:** change Silver to Gold. The discount goes from 2 % to 5 %, and the special discount from 0.5 % for the 4 categories to 1 % for the 3 accessory lines.
2. **Categories:** move a line to another category. With fewer accessory lines or fewer categories, another rule decides the special discount.
3. **Order amount:** change the laptops from 4 to 5. The order amount goes from 9,200 to 10,400, and a Silver customer gets 4 % instead of 2 %.
4. **The table:** change `dmn/invoice-discount.dmn` in the Designer and click **Apply rules** again. The next evaluation uses the changed file.

How the demo is built:

- The callable sub-process `InvoicePricing`, `price(Invoice)`, sums the lines into the order amount, runs a Business Rule element with **Inputs from** and **Results to** both set to `in.invoice`, and applies the discounts. If the rules fail, it returns the error in `errorCode` and `errorMessage`.
- The table `invoice_discount` has 16 rules and the hit policy FIRST: the first rule that matches decides. Two of its columns compute their value from the lines of the invoice, in FEEL: `count(invoice.lines[category = "Accessories"])` and `count(distinct values(invoice.lines.category))`.

### An error of the rules

Start **Rule Engine Demo: an error of the rules** and click **Next**. The Gold invoice matches two rules of `dmn/invoice-discount-unique.dmn`, a copy of the table with the hit policy UNIQUE, so the rules cannot decide. The Business Rule element throws `rule:engine:dmn:evaluation_failed`, its error boundary event catches it, and a task asks a person to approve or reject the invoice. If you change the customer tier before you click **Next**, the rules decide and no task is created.

The error boundary event catches only `rule:engine:dmn:evaluation_failed`. Other errors, such as a missing DMN file, are faults of the process and are not handled there.

## Setup

### Install

Install the product from the Market. It adds the connector `dmn-rule-engine` to your project as a dependency, and can import the demo project `dmn-rule-engine-demo` and the dashboard `dmn-rule-engine-dashboard`. The connector has no variables.

### Add a DMN file

Put your model directly into the `dmn` folder of your project, as `dmn/<model>.dmn`. The name of the file is the name of the model. Edit it with a DMN editor, for example the DMN editor of Apache KIE.

- The DMN files of the projects your project requires count too, also of packed projects (`.iar`).
- If two files have the same name, the one of your own project wins over the one of a required project. Between two required projects, the first in the order of Axon Ivy wins.

### Use a decision in a process

1. Add a **Program** element and choose the Java class `com.axonivy.utils.dmn.rule.engine.BusinessRuleElement`.
2. In its mask, set:
   - **Decision:** each decision of the DMN files is listed as `model › decision`. A file the DMN engine cannot read is marked with ⚠️, and the element gives the reason when it runs.
   - **Inputs from:** the object the inputs come from: an Axon Ivy data class such as `in.invoice`, or a value for a decision with a single input. Objects of plain Java classes are not supported.
   - **Results to:** the object the result goes to: an Axon Ivy data class, or a field for a result that is a single value.

Fields are matched by name:

- **Inputs:** each input of the decision reads the field with its name, for example the input `orderAmount` reads `in.invoice.orderAmount`. A decision with a single input may read the object itself, for example `in.customer.age`.
- **Results:** the result fills the field named like the decision. Otherwise, a structure fills the fields named like its components. Otherwise, the result is written to the object itself.
- Fields are read through their getters, so an empty number stays empty (`null`).

### Errors

Catch the errors with an error boundary event. The code `rule:engine` catches all of them, and the message of the error gives the cause.

| Error code | Raised when |
| --- | --- |
| `rule:engine:mapping` | No decision is chosen, the object of the inputs or of the results is missing, a field is missing, or a value doesn't fit its type. |
| `rule:engine:dmn:model_not_found` | The project has no DMN file with the name of the model. |
| `rule:engine:dmn:invalid_model` | The DMN engine cannot read the model. |
| `rule:engine:dmn:decision_not_found` | The model has no such decision. The message lists its decisions. |
| `rule:engine:dmn:evaluation_failed` | The decision failed, for example because two rules of a UNIQUE table match. |
| `rule:engine:dmn` | The DMN engine failed for another reason. |

### Evaluate a decision in Java

```java
EvaluateResponse response = RuleEngine.evaluate("discount", "discount",
    Map.of("purchaseAmount", 1200, "type", "Gold", "country", "DE"));
response.result();     // 15
response.messages();   // warnings of the engine, for example that no rule matched
```

- The model is a DMN file of the project, as for the Business Rule element. Only the decision you ask for and the decisions it needs are evaluated.
- An error is a `RuleEngineException`, whose `code()` is `MODEL_NOT_FOUND`, `INVALID_MODEL`, `DECISION_NOT_FOUND` or `EVALUATION_FAILED`.

### Manage the rules of an application

The project `dmn-rule-engine-dashboard` is a dashboard for the rules of an application. With it, you change a rule on a running Axon Ivy Engine, without deploying its project again.

1. Deploy the project to the application of the projects whose rules it manages.
2. Give the role `DMN_RULE_ADMIN` to the users who may see and change the rules.
3. Start **Rule dashboard**.

- The dashboard lists every `.dmn` file of the projects of the application, with its project, its decisions and the version that is live. The list can be filtered by name, sorted and refreshed.
- A click on a rule shows its details: each decision with its inputs and their types, and the type of its result.
- A file the DMN engine cannot read is marked in the list, with the reason.
- **View** shows the decision table of a rule in the DMN editor of Apache KIE, read-only. **Close** shows the list again.
- **Edit** opens a rule in the editor. **Check** lets the DMN engine check the rule, without saving it. **Save as draft** stores a new version, with a description if you give one. The processes keep using the live version.
- A rule with errors is not saved, and neither is a rule without a change.
- The details of a rule list its versions, the newest first: version, status, source (project or Portal), author, creation time and description. The `.dmn` file of the project is the first version, and the live one. **View** and **Edit** open any version.
- **Activate** makes a version live and retires the one that was live. The processes use the live version from their next evaluation. The details show who made a version live, and when. **Save and activate** in the editor does both steps.
- A version cannot go live if it changes the fields that the processes map, compared with the `.dmn` file of the project: a decision added or removed; an input or the result of a decision added, removed or of another type; a new input of the model that no decision needs. Such a version stays a draft, and the dashboard lists what it changes.
- **Roll back** in the details makes the version live again that was live before the live one, from the next evaluation on. The details show who rolled back, and when. Without an earlier live version, the dashboard says so. A version that changes the fields is not made live again.
- Once you activated a version or rolled back, the live version stays live when its project is deployed again: a changed `.dmn` file is a new version, for you to activate.
- The versions are files of the application, in the folder `dmn-rule-engine` of its files.
- The Axon Ivy Portal of this repository shows the dashboard in its **Admin Settings**, in the tab **Rule Management**, to an administrator who has the role `DMN_RULE_ADMIN`.

### Supported types

| DMN | Process data |
| --- | --- |
| string | String |
| boolean | Boolean, boolean |
| number | Number, Integer, Long, Short, Byte, Double, Float, BigDecimal, BigInteger and their primitive types |
| date | `java.time.LocalDate` |
| time | `java.time.LocalTime` |
| date and time | `java.time.LocalDateTime` |
| structure (a type with components) | A data class: each component is the field with its name |
| list (a type that is a collection) | A List of Axon Ivy or a `java.util.List` of one of these types. An input may also be an array. |

- A type defined in the model counts as the basic type it builds on, for example `tAmount` on number.
- Dates and times go to the engine as ISO text: `2026-01-15`, `10:30:00`, `2026-01-15T10:30:00`. The type must match: a date doesn't fit a date and time.
- A data class sends only the components the model declares; its other fields stay out. A structure in a result becomes a new object of the data class of the field, also nested and in lists.
- Other types are refused. In the model, for example durations and `Any`, also when the value or the list is empty. In the process data, for example enums, the Axon Ivy types `Date`, `Time` and `DateTime`, and `java.util.Date`.

### Known limits

- A call to the DMN engine has no time limit yet, and failed calls are not logged.
- Results are not checked strictly yet: a decimal for a whole-number field is cut off (3.7 becomes 3), and a number for a date field becomes a date.
- The Axon Ivy types `Date`, `Time` and `DateTime` and `java.util.Date` are not supported yet.
- Without the dashboard, the rules change with the project: on an Axon Ivy Engine, deploy the project again to change a rule. In the Designer, the next evaluation uses the saved file.
- Each evaluation reads and compiles the model again, and the Business Rule element compiles it twice.
- Only the files directly in the `dmn` folder are found, not those in its subfolders.
- Only Axon Ivy data classes are supported for the inputs and results, not objects of plain Java classes.
- A model that imports another DMN file is refused with `rule:engine:dmn:invalid_model`.
- The dashboard tells the rules apart by the name of the model: if two projects of an application have a DMN file of the same name, it shows the one of the first project, and both projects decide with the version you activate.
- The dashboard has no approval step: a user with the role `DMN_RULE_ADMIN` activates a version or rolls back alone.
- The dashboard names the changed fields of a version in English.
