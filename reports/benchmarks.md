# JMH benchmark report

## What is measured

These are microbenchmarks of selected Java methods, not end-to-end web
application or database performance tests.

| Benchmark | Operation | Input cases |
|---|---|---|
| `benchmarks.model.bean.CartBeanBenchmark.addExistingProduct` | Adds a product whose ID is already in the cart; measures the cart scan and quantity increment | Cart sizes 10, 100, and 1,000 |
| `benchmarks.util.HashUtilBenchmark.digest` | Converts a string to UTF-8 and computes its SHA-256 digest | ASCII strings of 32, 1,024, and 65,536 characters |
| `benchmarks.util.HashUtilBenchmark.hashToHexString` | Converts a byte array to a lowercase hexadecimal string | Byte arrays of 32, 1,024, and 65,536 bytes |

Each benchmark class uses `@State(Scope.Thread)`: each JMH worker thread gets
its own benchmark state. `@Setup(Level.Trial)` prepares the input before that
thread's trial, outside the timed benchmark method. JMH invokes each benchmark
method repeatedly during warmup and measurement.

The cart setup creates the cart once per trial. Every measured call then adds
the same existing product, incrementing its quantity. `CartBean.add` scans the
entire map even after finding a match, so the benchmark varies cart size rather
than match position. It is single-threaded by default and does not measure
concurrent cart access.

In `HashUtilBenchmark`, `inputBytes` is used as the string's character count for
`digest`; the string contains only ASCII `x` characters, so its UTF-8 byte
length is equal to that count. The same parameter sets the byte-array length
used by `hashToHexString`.

## Execution pipeline

```text
benchmark method
  × each combination of @Param values
    × each fork (separate JVM run)
      × each worker thread
        → @Setup(Level.Trial) once for that thread's trial
        → warmup iterations: call benchmark many times, results discarded
        → measurement iterations: call benchmark many times and record results
```

Parameter combinations multiply the number of cases; they do not create
threads. With the current benchmarks there are 3 CartBean cases and 6 HashUtil
cases (2 methods × 3 input sizes), for 9 cases total. JMH's default settings
use 5 forks, 5 warmup iterations of 10 seconds, and 5 measurement iterations
of 10 seconds. That is why a full default run can take many minutes.

## Running the benchmarks

Run one class, for example CartBean:

```bash
mvn -Pjmh test-compile exec:exec \
  -Dexec.executable=java \
  -Dexec.args="-classpath %classpath org.openjdk.jmh.Main benchmarks.model.bean.CartBeanBenchmark"
```

Run all benchmark classes with a quicker exploratory configuration:

```bash
mvn -Pjmh test-compile exec:exec \
  -Dexec.executable=java \
  -Dexec.args="-classpath %classpath org.openjdk.jmh.Main .*Benchmark.* -f 1 -wi 1 -w 1s -i 2 -r 1s"
```

The all-benchmarks command above ran in about 30 seconds in the recorded run.
This configuration uses one fork, one 1-second warmup iteration, and two
1-second measurement iterations. It is useful for exploration, but less
reliable than JMH defaults for comparisons.

Flag summary:

- `-Pjmh` enables the Maven profile that adds `src/benchmarks` to test
  compilation and enables JMH annotation processing.
- `test-compile` compiles application and test sources; it does not run JUnit
  tests.
- `exec:exec` launches an external process.
- `-Dexec.executable=java` chooses the Java executable.
- `-Dexec.args="..."` supplies Java's arguments.
- `-classpath %classpath` supplies compiled classes and dependencies; Maven
  substitutes `%classpath`.
- `org.openjdk.jmh.Main` starts the JMH command-line runner.
- `benchmarks.model.bean.CartBeanBenchmark` selects one benchmark class;
  `.*Benchmark.*` selects all benchmark classes.
- `-prof gc` can be added to the JMH arguments to report allocation and
  garbage-collection metrics.

To ask JMH to report average time per operation instead of throughput, add
`-bm avgt -tu ns` to the JMH arguments. For example:

```bash
mvn -Pjmh test-compile exec:exec \
  -Dexec.executable=java \
  -Dexec.args="-classpath %classpath org.openjdk.jmh.Main .*Benchmark.* -bm avgt -tu ns -f 1 -wi 1 -w 1s -i 2 -r 1s"
```

## Recorded results

The following quick runs were performed with JMH 1.37 on GraalVM/OpenJDK
25.0.2, using one fork, one 1-second warmup iteration, and two 1-second
measurement iterations. The throughput and average-time tables are from
separate runs; compare values within a table rather than treating the two runs
as identical measurements.

### Throughput run

Mode `thrpt` reports operations per second; higher is more throughput.

| Benchmark | Parameters | Throughput |
|---|---|---:|
| CartBean `addExistingProduct` | cart size 10 | 7,290,748 ops/s |
| CartBean `addExistingProduct` | cart size 100 | 1,519,459 ops/s |
| CartBean `addExistingProduct` | cart size 1,000 | 121,645 ops/s |
| HashUtil `digest` | input size 32 | 12,285,086 ops/s |
| HashUtil `digest` | input size 1,024 | 1,983,966 ops/s |
| HashUtil `digest` | input size 65,536 | 33,601 ops/s |
| HashUtil `hashToHexString` | input size 32 bytes | 3,204,878 ops/s |
| HashUtil `hashToHexString` | input size 1,024 bytes | 122,884 ops/s |
| HashUtil `hashToHexString` | input size 65,536 bytes | 2,230 ops/s |

### Average-time run

Mode `avgt` reports average time per operation; lower is faster.

| Benchmark | Parameters | Average time |
|---|---|---:|
| CartBean `addExistingProduct` | cart size 10 | 136.001 ns/op |
| CartBean `addExistingProduct` | cart size 100 | 668.921 ns/op |
| CartBean `addExistingProduct` | cart size 1,000 | 8,262.653 ns/op |
| HashUtil `digest` | input size 32 | 79.541 ns/op |
| HashUtil `digest` | input size 1,024 | 504.845 ns/op |
| HashUtil `digest` | input size 65,536 | 29,853.060 ns/op |
| HashUtil `hashToHexString` | input size 32 bytes | 315.585 ns/op |
| HashUtil `hashToHexString` | input size 1,024 bytes | 8,286.066 ns/op |
| HashUtil `hashToHexString` | input size 65,536 bytes | 461,801.367 ns/op |

## Interpretation and limitations

The recorded cart results show throughput falling as cart size grows, which is
consistent with `CartBean.add` scanning the cart entries. Larger inputs also
take longer in both HashUtil methods, as expected for hashing and converting
more data. These microbenchmark results do not establish the impact on
application response times.

The quick runs have only two measured iterations and one fork, so they provide
limited statistical confidence. They are useful for checking that the
benchmarks work and for an initial sense of scaling, not as definitive
performance claims. For more dependable comparisons, use the same JDK and
machine conditions, let JMH's default warmup/measurement/forks run, and compare
the same benchmark mode. Use `-prof gc` when allocation behavior is relevant.
