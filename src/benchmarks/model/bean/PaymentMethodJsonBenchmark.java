package benchmarks.model.bean;

import com.fasterxml.jackson.databind.ObjectMapper;
import model.bean.PaymentMethodBean;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 3, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Fork(2)
public class PaymentMethodJsonBenchmark {
    private ObjectMapper objectMapper;
    private String json;

    @Setup(Level.Trial)
    public void setUp() {
        objectMapper = new ObjectMapper();
        json = "{\"paymentMethodId\":12,\"customerId\":34,"
                + "\"cardNumber\":\"4111111111111111\","
                + "\"owner\":\"Test User\",\"expireDate\":\"04/2028\"}";
    }

    @Benchmark
    public PaymentMethodBean deserializePaymentMethod() throws IOException {
        return objectMapper.readValue(json, PaymentMethodBean.class);
    }
}
