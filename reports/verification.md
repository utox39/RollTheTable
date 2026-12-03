# JML verification report

## Scope and setup

Contracts cover the eight model beans in `src/model/bean` (including
`OrdersBean.PurchaseInfo`) plus `HashUtil` and `ExpireDateDeserializer`.
Scope favors stateful classes with inspectable invariants and small utilities
whose input/output behavior is easy to state. DAOs and controllers were left
out because their guarantees depend on JDBC, frameworks and I/O; JSP views
aren't Java classes OpenJML can check.

The Maven `jml` profile runs OpenJML's Extended Static Checking (ESC) against
the bean and utility sources during `verify`. Maven supplies the project dependency
classpath, so no manually assembled `-classpath` is needed. OpenJML must be
installed and accessible on `PATH`, or its executable supplied through
`-Dopenjml.executable=...`.

```bash
mvn -Pjml verify
```

The `jml-rac` profile generates runtime-assertion-instrumented bean classes in
`target/rac-classes`, separate from normal `target/classes` output:

```bash
mvn -Pjml-rac process-classes
```

This instruments the classes; to runtime-verify contracts, execute tests or an
application with `target/rac-classes` before `target/classes` on the runtime
classpath and include the OpenJML runtime. The Docker build runs `mvn package`
without either profile, so it does not run JML checks. Ordinary Java
compilation ignores JML comments.

RAC instrumentation currently warns that it cannot generate runtime checks for
the quantified `CartBean` pre/postconditions. ESC proves these clauses, but
RAC does not check them. The RAC profile generates classes; no test execution
using those instrumented classes is recorded here.

## Contract and proof work

- Most accessor contracts are private: getters specify their result and no assignments; setters specify the field they may change and its resulting value. Private contracts cannot be used by callers in other classes.
- `ProductBean.getProductId()` has a public contract; `spec_public` makes its private field visible to JML specifications without changing Java visibility. This removed the earlier visibility warnings in `CartBean`.
- `CartBean` add, replace, remove and decrement contracts specify the ID-unique, positive-quantity map assumptions and the exact changed quantities/keys; their frame clauses limit writes to the cart map. The implementation guards null/malformed entries and rejects increment overflow. `setCart` requires a non-null map. These preconditions are caller obligations, not automatic validation.
- `OrdersBean.PurchaseInfo` has a public invariant: quantity is positive and purchase price is finite and nonnegative. Its constructor and setters require valid values. `addProducts` requires a product, positive quantity and valid price, then guarantees the map contains matching purchase information. The product map is non-null and exposed to callers.
- `CartBean.getQuantity()` promises a nonnegative result on normal completion. Because the available `Map.size()` specification did not establish that property, a runtime check was added: a negative size now causes `IllegalStateException`. A null cart can still cause `NullPointerException`. This is a Java behavior change for a nonconforming map, not merely a JML annotation.
- `HashUtil` requires non-null inputs; hex conversion promises a non-null string of exactly twice the input length, while its lowercase hex alphabet is exercised by tests. `digest` promises a 32-byte SHA-256 result. It now throws if SHA-256 is unavailable or returns an unexpected size, rather than silently returning an empty array. `ExpireDateDeserializer` requires a parser and promises a non-null result on normal completion; its first-day-of-month result is covered by tests.

## Verification results

The final reported ESC run used OpenJML 21.0.29 and excluded `toString()`:

```bash
mvn -Pjml verify
```

Bean ESC reported **145 valid, 0 invalid, 0 timeouts, 0 errors and 4 skipped**
out of 149 methods. Utility ESC reported **5 valid, 0 invalid, 0 timeouts and
0 errors**. Maven tests reported **16 passed, 0 failed**. The four skipped bean
`toString()` methods remain unverified.
Earlier, `AddressBean` and `ProductBean` versions timed out, while `AdminBean`
and `CartBean` had unproved inherited `Object.toString()` obligations. A
timeout is inconclusive; an unproved obligation does not necessarily mean a
runtime defect.

ESC proves only obligations under these specifications and assumptions, not full application correctness; weak contracts can pass without proving business behavior.