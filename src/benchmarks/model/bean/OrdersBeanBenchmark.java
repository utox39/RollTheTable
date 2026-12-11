package benchmarks.model.bean;

import model.bean.OrdersBean;
import model.bean.ProductBean;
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

import java.util.concurrent.TimeUnit;

@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 3, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Fork(2)
public class OrdersBeanBenchmark {
    @Param({"10", "100", "1000"})
    public int existingItems;

    private OrdersBean order;
    private ProductBean newProduct;

    @Setup(Level.Trial)
    public void setUp() {
        order = new OrdersBean();
        for (int i = 0; i < existingItems; i++) {
            ProductBean product = product("product-" + i);
            order.addProducts(product, 1, 1.0);
        }
        newProduct = product("new-product");
        order.addProducts(newProduct, 1, 1.0);
    }

    @Benchmark
    public void replacePurchaseInfo() {
        order.addProducts(newProduct, 2, 12.50);
    }

    private ProductBean product(String id) {
        ProductBean product = new ProductBean();
        product.setProductId(id);
        return product;
    }
}
