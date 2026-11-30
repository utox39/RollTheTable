package benchmarks.util;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import util.HashUtil;

import java.util.Arrays;

@State(Scope.Thread)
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
