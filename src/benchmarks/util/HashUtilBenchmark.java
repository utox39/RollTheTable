package benchmarks.util;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import util.HashUtil;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;

@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 3, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Fork(2)
public class HashUtilBenchmark {
    @Param({"32", "1024", "65536"})
    public int inputBytes;

    private String input;
    private byte[] bytes;

    @Setup(Level.Trial)
    public void setUp() {
        input = "x".repeat(inputBytes);
        bytes = new byte[inputBytes];
        Arrays.fill(bytes, (byte) 0x5a);
    }

    @Benchmark
    public byte[] digest() {
        return HashUtil.digest(input);
    }

    @Benchmark
    public String hashToHexString() {
        return HashUtil.hashToHexString(bytes);
    }
}
