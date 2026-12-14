# Time Evaluation Engine

A small Java backend that evaluates attendance data with **configurable rules** and produces **wages**.
A wage is a named duration in minutes, for example `DAILY_OT = 120` on 2026-12-07.

Rules are formulas in a YAML file, similar to spreadsheet formulas:

```yaml
- name: DAILY_OT
  level: DAY
  formula: above(ATTENDANCE, expectedDuration)
```

Users define and combine rules **without changing Java code**. All five required scenarios are pure configuration
(see [The five scenarios](#the-five-scenarios-as-configuration)).

---

## Quick start

Requirements: **Java 21** and **Maven 3.6.3 or newer** (tested with Java 21 and Maven 3.9.9).

```bash
mvn package
java -jar target/time-evaluation-engine-1.0-SNAPSHOT.jar examples/rules-scenario-5.yaml examples/input-example-a.yaml
```

`mvn package` also runs all tests. The second command prints, for the spec's Example A:

```text
Rules (all values below are hours:minutes)
  ATTENDANCE       DAY    duration(attendance)
  DAILY_OT         DAY    onWeekdays(above(ATTENDANCE, 8h), MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY)
  WEEK_ATTENDANCE  WEEK   sum(ATTENDANCE)
  WEEK_OVER_40H    WEEK   above(WEEK_ATTENDANCE, 40h)
  WEEK_DAILY_OT    WEEK   sum(DAILY_OT)
  WEEKLY_OT        WEEK   above(WEEK_OVER_40H, WEEK_DAILY_OT)
  MONTH_DAILY_OT   MONTH  sum(DAILY_OT)
  MONTH_WEEKLY_OT  MONTH  sum(WEEKLY_OT)

DAY             ATTENDANCE  DAILY_OT
2026-12-07 Mon       10:00      2:00
2026-12-08 Tue       10:00      2:00
2026-12-09 Wed        8:00      0:00
2026-12-10 Thu        8:00      0:00
2026-12-11 Fri        6:00      0:00
2026-12-12 Sat        0:00      0:00
2026-12-13 Sun        0:00      0:00

WEEK                   WEEK_ATTENDANCE  WEEK_OVER_40H  WEEK_DAILY_OT  WEEKLY_OT
2026-12-07/2026-12-13            42:00           2:00           4:00       0:00

MONTH    MONTH_DAILY_OT  MONTH_WEEKLY_OT
2026-12            4:00             0:00
```

The rules are listed first with their formulas, so every value can be traced back to how it was calculated.
Wrong input or rules stop the program with one clear line that names the file, for example
`input.yaml: Input error on 2026-12-07: weekday is SUNDAY but the date is a MONDAY` (exit code 1).

### Example files

| Rules | Input | Shows |
|-------|-------|-------|
| `examples/rules-scenarios-1-4.yaml` | `examples/input-scenarios-1-4.yaml` | Scenarios 1-4, plus weekly and monthly totals. Two weeks around Easter 2026; each day tests one case. |
| `examples/rules-scenario-5.yaml` | `examples/input-example-a.yaml` | Scenario 5, the spec's Example A |
| `examples/rules-scenario-5.yaml` | `examples/input-example-b.yaml` | Scenario 5, the spec's Example B |
| `examples/rules-more-examples.yaml` | `examples/input-more-examples.yaml` | Beyond the spec: night work, weekend work, and two wages combined with `add`. Christmas week 2026 with shift work. |

---

## The five scenarios as configuration

| # | Scenario | Rules |
|---|----------|-------|
| 1 | Attendance duration, gaps excluded | `ATTENDANCE = duration(attendance)` |
| 2 | Daily overtime above the expected duration, never below 0 | `DAILY_OT = above(ATTENDANCE, expectedDuration)` |
| 3 | Attendance outside the expected window | `OUTSIDE_WINDOW = duration(intersect(attendance, outside(expectedWindow)))` |
| 4 | Sunday and holiday work; a Sunday holiday gives only holiday work | `HOLIDAY_WORK = onHoliday(ATTENDANCE)`<br>`SUNDAY_WORK = notHoliday(onWeekdays(ATTENDANCE, SUNDAY))` |
| 5 | Weekly overtime reduced by daily overtime; daily overtime unchanged | see below |

Scenario 5 uses the spec's configuration: daily overtime above 8h on Monday to Friday only, weekly overtime above 40h
on all seven days.

```text
DAILY_OT        DAY   onWeekdays(above(ATTENDANCE, 8h), MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY)
WEEK_ATTENDANCE WEEK  sum(ATTENDANCE)
WEEK_OVER_40H   WEEK  above(WEEK_ATTENDANCE, 40h)          weekly overtime before reconciliation
WEEK_DAILY_OT   WEEK  sum(DAILY_OT)                         daily overtime already counted this week
WEEKLY_OT       WEEK  above(WEEK_OVER_40H, WEEK_DAILY_OT)   what is left, never below 0
```

| | Week total | Daily OT | Above 40h | Weekly OT after reconciliation |
|---|---|---|---|---|
| Example A (10, 10, 8, 8, 6, 0, 0) | 42h | **4h** | 2h | max(0, 2 - 4) = **0h** |
| Example B (9, 9, 8, 8, 8, 4, 0) | 46h | **2h** | 6h | 6 - 2 = **4h** |

Both results match the spec exactly and are checked by `Scenario5Test`.

### Beyond the five scenarios

Other common rules are configuration too (`examples/rules-more-examples.yaml`, checked by `MoreExamplesTest`):

```text
NIGHT_WORK              DAY  duration(intersect(attendance, between(20:00, 06:00)))   between() wraps around midnight
WEEKEND_WORK            DAY  onWeekdays(ATTENDANCE, SATURDAY, SUNDAY)
SUNDAY_OR_HOLIDAY_WORK  DAY  add(SUNDAY_WORK, HOLIDAY_WORK)
```

---

## Writing rules

```yaml
wages:
  - name: ATTENDANCE         # letters, digits and _
    level: DAY               # DAY, WEEK or MONTH
    formula: duration(attendance)

  - name: DAILY_OT
    level: DAY
    formula: above(ATTENDANCE, expectedDuration)

  - name: WEEK_DAILY_OT
    level: WEEK
    formula: sum(DAILY_OT)
```

- **Formulas** combine operators, numbers and wage names. Numbers are minutes: `480`, or `8h` (hours), or `30m`.
  Clock times such as `22:00` are only used by `between`.
- **Using other wages:**
  - A rule can use a wage of the **same level that is defined above it**.
  - A WEEK or MONTH rule uses a lower-level wage through `sum(WAGE)`. That wage may be defined anywhere in the file.
- **Two kinds of values:** *time sets* (minutes within one day, like `attendance`) and *minutes*.
  A wage must give minutes, so wrap time sets in `duration(...)`.
- **Mistakes are found when the file is loaded**, before anything is calculated. The error names the rule:
  - `Rule error in X: '480' gives minutes, but a time set is needed here`
  - `Rule error in WEEK_TOTAL: ATTENDANCE is a DAY wage; use sum(ATTENDANCE) to add it up in a WEEK rule`
- **Quoting:** in one-line YAML style (`{ name: X, formula: ... }`) a formula must be quoted, because of the commas inside it.

### Operators

| Operator | Gives | Meaning | Used in |
|----------|-------|---------|---------|
| `attendance` | time set | the minutes worked on the day | DAY |
| `expectedWindow` | time set | the expected working window (empty on days off) | DAY |
| `outside(t)` | time set | every minute of the day that is not in `t` | DAY |
| `intersect(a, b)` | time set | the minutes in both `a` and `b` | DAY |
| `between(start, end)` | time set | a fixed window, e.g. `between(06:00, 08:00)`; if `end` is before `start` it wraps around midnight: `between(22:00, 06:00)` is 00:00-06:00 plus 22:00-24:00 | DAY |
| `duration(t)` | minutes | the length of a time set; gaps are not counted | DAY |
| `expectedDuration` | minutes | the expected working minutes of the day | DAY |
| `add(a, b, ...)` | minutes | `a + b + ...` | all |
| `subtract(a, b)` | minutes | `a - b` (can be negative) | all |
| `atLeastZero(m)` | minutes | `max(0, m)` | all |
| `above(m, threshold)` | minutes | `max(0, m - threshold)` | all |
| `onWeekdays(m, MONDAY, ...)` | minutes | `m` on the listed weekdays, otherwise 0 | DAY |
| `onHoliday(m)` | minutes | `m` on public holidays, otherwise 0 | DAY |
| `notHoliday(m)` | minutes | `m` on other days, 0 on public holidays | DAY |
| `sum(WAGE)` | minutes | adds up a lower-level wage over the week or month | WEEK, MONTH |

---

## Input format

The two lists from the spec: day information and attendance intervals. JSON works too (JSON is valid YAML).

```yaml
days:
  - { date: 2026-12-07, weekday: MONDAY, expectedMinutes: 480, expectedWindow: { start: "08:00", end: "17:00" } }
  - { date: 2026-12-13, weekday: SUNDAY, holiday: false, expectedMinutes: 0 }
attendance:
  - { date: 2026-12-07, start: "08:00", end: "12:00" }
  - { date: 2026-12-07, start: "12:30", end: "17:30" }
```

| Field | Required | Notes |
|-------|----------|-------|
| `date` | yes | `YYYY-MM-DD` |
| `weekday` | no | If given, it must match the date. |
| `holiday` | no | Default `false`. |
| `expectedMinutes` | yes | The expected working duration; `0` on days off. |
| `expectedWindow` | no | `{ start, end }`. Leave it out on days off. |
| attendance `date`, `start`, `end` | yes | Times are `HH:mm`; `24:00` is the end of the day. A day can have several intervals. |

Unknown fields are rejected, so a typo such as `expectedMinute` fails instead of being ignored.

**Output periods** use ISO format: `2026-12-07` (day), `2026-12-07/2026-12-13` (week, Monday to Sunday), `2026-12` (month).

---

## Design

```text
src/main/java/de/thetnaingsoe/timeeval/
  time/      Interval, TimeSet       the minute math for one day: union, intersect, complement, minus, duration
  input/     Day, InputLoader        reads and checks the attendance and day information
  engine/    RuleLoader              reads the rules and turns each formula into a function, checking everything
             FormulaParser, Node     formula text -> tree of names
             ExpressionBuilder       name -> number, operator or wage; checks kinds of values and levels
             Evaluator, Scope        runs DAY rules, then WEEK, then MONTH
             Operator, OperatorRegistry
  engine/operators/                  15 operators, one small class each
  Main, Report                       command line and printout
```

**How a formula runs.** `above(ATTENDANCE, 8h)` is parsed into a tree: `above` with the arguments `ATTENDANCE`
and `8h`. The builder looks up every name:
- a **number** (`8h` is 480 minutes)
- an **operator** (`above`)
- a **wage** (`ATTENDANCE`)

Each one becomes a small function. All checks happen here, once, when the rules are loaded. The evaluator then
calls the functions:
1. For each day, it runs the DAY rules in file order.
2. For each week (Monday to Sunday), it runs the WEEK rules on that week's day results.
3. For each month, it runs the MONTH rules on that month's days and weeks.

**Adding an operator** is the only reason to change engine code: write one class and add one line to
`OperatorRegistry.standard()`. For example:

```java
/** atLeastZero(value): the value, or 0 if the value is negative. */
public final class AtLeastZero implements Operator {

    @Override
    public String name() {
        return "atLeastZero";
    }

    @Override
    public Expression build(List<Node> args, ExpressionBuilder builder) {
        expectArgCount(args, 1);
        MinutesExpression value = builder.buildMinutes(args.get(0));
        return (MinutesExpression) scope -> Math.max(0, value.evaluate(scope));
    }
}
```

Dependencies: only Jackson (YAML) at runtime and JUnit 5 for tests. The maven-shade-plugin builds the runnable jar.

---

## Assumptions

- **From the spec:**
  - one employee
  - valid, non-overlapping intervals within a single day, at minute precision
  - complete evaluation periods
  - weeks run Monday to Sunday
- **Days with nothing expected** (weekends, holidays): `expectedMinutes` is 0 and there is no window. All work on
  such a day then counts as daily overtime (scenario 2) and as outside the window (scenario 3). This is the literal
  reading of the spec, with no special case in code. A company that wants something else filters in the config,
  e.g. `onWeekdays(above(ATTENDANCE, expectedDuration), MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY)`.
- **The daily overtime threshold is configurable:**
  - scenario 2 uses the day's expected duration (`rules-scenarios-1-4.yaml`)
  - scenario 5 uses a fixed 8h on Monday to Friday, as the spec asks (`rules-scenario-5.yaml`)
- **The date decides the weekday.** A `weekday` in the input that contradicts the date is an error, not silently
  ignored. Attendance on a date without day information is also an error.
- **Month boundary:** a day's wages belong to its own month. A week's wages belong to the month that contains the
  week's **Sunday**: weekly overtime is only known when the week ends, so it is booked when the week closes.
  - Example: the week Mon 2026-11-30 to Sun 2026-12-06.
  - The daily values of 30 November count in November.
  - The weekly values count in December.
  - Every minute is booked exactly once.
- **Reconciliation:** `WEEKLY_OT = max(0, max(0, week total - 40h) - sum of daily OT)`. Daily overtime is never
  changed.

## Trade-offs

- **A small formula language instead of nested YAML.**
  - Benefit: formulas stay readable for the people configuring rules.
  - Cost: a parser. Its grammar is one line, `node = word [ "(" node { "," node } ")" ]`, and it is fully tested.
- **Rules run in file order.** A rule can only use same-level wages defined above it.
  - Benefit: circular references are impossible by design, so no cycle detection is needed.
  - Cost: users must order their rules.
- **`sum` takes only a wage name, not a formula.** To sum something filtered, define it as a DAY wage first (e.g.
  `SATURDAY_WORK`), then sum it. This keeps the level checks simple, and the named wage also shows up in the output.
- **Strict loading.** Any inconsistency in the input or rules stops the program with a clear message, instead of
  guessing. Silently wrong numbers are worse than an error.
- **Week and month rules see only results.** WEEK and MONTH rules work on the lower level's results, not on raw
  attendance. Each level does one simple thing.

## Not done

- **A deeper trace.** Today the report shows every rule's formula, and intermediate values can be named as wages.
  It does not print the value of every sub-expression.
- **Order-independent rules.** A topological sort in the loader would let rules be in any order; the evaluator
  would not change.
- **More than one employee**, or different rule sets per employee group.
- **Intervals across midnight** in the input. The spec assumes intervals within one day, so a night shift is
  entered as two intervals, one on each day (see `input-more-examples.yaml`). The loader could split them automatically.
- **Fractional hours** in formulas (`38.5h`). Use minutes instead (`2310`).
- **Checks for incomplete periods.** A partial week or month is evaluated with the days it has.
- **Machine-readable output** (JSON or CSV) for other systems.

## Tests

`mvn test` runs 110 tests:

| Test class | What it covers |
|------------|----------------|
| `TimeSetTest` | Interval math: gaps, overlaps, empty sets, cutting to a window, `HH:mm` times |
| `InputLoaderTest` | Reading input, defaults, and every input error (wrong weekday, unknown date, typos, ...) |
| `FormulaParserTest` | Formula syntax and syntax errors with positions |
| `RuleEngineTest` | Every DAY operator on a workday and a holiday; every rule error |
| `AggregationTest` | WEEK and MONTH rules, `sum`, the month boundary, level errors |
| `Scenarios1To4Test` | Scenarios 1-4 end to end, on the example files |
| `Scenario5Test` | Scenario 5 with the spec's Examples A and B, in hours |
| `MoreExamplesTest` | Night work, weekend work and `add`, on the extra example files |
| `ReportTest`, `MainTest` | The printout, exit codes and error messages |
