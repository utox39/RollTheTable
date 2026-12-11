# RollTheTable

## Performance benchmarks

See [benchmarking.md](reports/benchmarking.md) for the JMH benchmark scope, execution
commands, JU2JMH conversion, AMBER setup, and recorded results.

After changing Maven source roots or dependencies, reload the Maven project in
IntelliJ. The `src/test/java` and `src/benchmarks` folders are test sources;
enable the `jmh` Maven profile in IntelliJ to get JMH annotation processing.
Enable `amber` only after installing AMBER's extended JMH artifact locally.
