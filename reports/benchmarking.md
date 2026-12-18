# Benchmarking report

## Scope

These are Java microbenchmarks, not measurements of HTTP request latency or
database performance. The app remains Docker-deployed; run JMH with Maven,
without adding benchmarks to the runtime WAR.

| Component and methods | Why selected |
|---|---|
| `CartBean.addExistingProduct`; `CartBeanOperationsBenchmark` (`addAndRemoveNewProduct`, `replaceExistingQuantity`, `removeAndReinsertExistingProduct`, `decreaseAndRestoreQuantity`, `formatCart`) | Cart work may scale with item count. Sizes 10, 100, and 1,000 are used; composite operations restore state so the cart remains comparable across invocations. |
| `HashUtil.digest`, `hashToHexString` | Isolated utility operations; input sizes 32, 1,024, and 65,536 show the effect of input length. |
| `OrdersBean.replacePurchaseInfo` | Measures replacing purchase information in the order map with 10, 100, and 1,000 other items. |
| `PaymentMethodJsonBenchmark.deserializePaymentMethod` | Measures the application’s Jackson mapping and expiry-date conversion using a reused mapper. |
| `InvoicePDFGeneratorBenchmark.generateInvoicePDF` | Measures PDF generation for invoices with 1, 10, and 25 product lines. It supplies customer data directly, excluding DAO/database lookup from the timed operation. |
| `HashUtilTest_JU5Benchmark` (four generated test methods) | Demonstrates JU2JMH conversion. These wrapper benchmarks run the JUnit platform and assertions, so their scores are not comparable to direct method benchmarks. |

## Configuration and running

Run the normal benchmarks and JUnit tests with one Maven command:

```bash
mvn -Pjmh verify
```

This writes `../target/jmh-results.json`. Direct benchmarks use thread-local
state, average time, and short exploratory settings (one fork, one 1-second
warmup, two 1-second measurements). Their annotations also define longer
warmup and measurement settings. The recorded run used JMH 1.37 on JDK
27.0.1.1. Maven compiles and runs the checked-in `HashUtilTest_JU5Benchmark`
like the other benchmarks; no Gradle build is required in this repository.
Regenerating that wrapper is a separate, optional JU2JMH conversion task that
requires the external JU2JMH Gradle project.

The final submission checklist does not list JPT separately. The guide's
section 4.4 names JPT as a runtime requirement when actually running AMBER's
dynamic halt. The optional `amber` Maven profile selects its OSCNN benchmark;
running it needs AMBER's locally installed extended JMH JAR and JPT available
at `localhost:5001`. Standard JMH results below do not use AMBER.

## Results and analysis

The measured scores are average time per operation; lower is faster. Rounded
values from the short run:

| Benchmark | Input | Result |
|---|---:|---:|
| Cart add existing product | 10 / 100 / 1,000 items | 61 ns / 544 ns / 6.96 us |
| Cart format (`toString`) | 10 / 100 / 1,000 items | 1.23 us / 13.2 us / 126 us |
| SHA-256 digest | 32 / 1,024 / 65,536 bytes | 90 ns / 526 ns / 31.8 us |
| Hex conversion | 32 / 1,024 / 65,536 bytes | 116 ns / 2.97 us / 158 us |
| Replace order purchase info | 10 / 100 / 1,000 other items | 11.1 ns / 11.0 ns / 11.1 ns |
| Deserialize payment method JSON | fixed payload | 0.699 us |

Cart add/remove/quantity operations and formatting get slower as the cart grows;
this is consistent with scanning entries and rendering more data. Hashing and
hex conversion scale with input length. Order-map replacement stayed roughly
constant for these sizes. No optimization was made: these
numbers are a baseline, not evidence of an improvement. The short run and
single fork are exploratory; repeat on the same idle machine with
the configured defaults before drawing fine-grained comparisons.

The invoice PDF benchmark was added after this recorded run, so its scores are
not included here. Its product-line sizes are kept within the current
single-page layout.

At 1,000 cart items, the measured composite add/remove, replace, remove/reinsert,
and decrement/restore operations took about 6.92, 8.67, 12.4, and 14.9 us,
respectively. JU2JMH wrappers reported about 4.3–4.7 thousand test runs/s;
that rate mainly reflects JUnit launcher overhead.

## Limitations

JU2JMH's wrapper times JUnit discovery, execution, and assertions in addition to
the test logic, so it only demonstrates conversion and is not used to identify
bottlenecks. DAO timings would include MySQL/container and network effects;
controller behavior should be measured with HTTP load tests. AMBER compilation
is configured, but its dynamic-halt run requires the separate JPT model service.
