package benchmarks.amber;

import model.bean.CartBean;
import model.bean.ProductBean;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.DynamicHalt;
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

import java.util.concurrent.TimeUnit;

@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 3, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 10, time = 3, timeUnit = TimeUnit.SECONDS)
@Fork(2)
@DynamicHalt(model = "oscnn", host = "localhost", port = "5001")
public class AmberCartBeanBenchmark {
    @Param({"10", "100", "1000"})
    public int cartSize;

    private CartBean cart;
    private ProductBean target;

    @Setup(Level.Trial)
    public void setUp() {
        cart = new CartBean();
        for (int i = 0; i < cartSize; i++) {
            ProductBean product = new ProductBean();
            product.setProductId("product-" + i);
            cart.add(product);
        }
        for (ProductBean product : cart.getCart().keySet()) {
            target = product;
        }
    }

    @Benchmark
    public void addExistingProduct() {
        cart.add(target);
    }
}
