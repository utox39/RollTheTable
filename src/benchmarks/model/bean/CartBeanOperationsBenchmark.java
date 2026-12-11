package benchmarks.model.bean;

import model.bean.CartBean;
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
public class CartBeanOperationsBenchmark {
    @Param({"10", "100", "1000"})
    public int cartSize;

    private CartBean cart;
    private ProductBean target;
    private ProductBean newProduct;

    @Setup(Level.Trial)
    public void setUp() {
        cart = new CartBean();
        for (int i = 0; i < cartSize; i++) {
            ProductBean product = product("product-" + i);
            cart.add(product, 2);
        }
        for (ProductBean product : cart.getCart().keySet()) {
            target = product;
        }
        newProduct = product("new-product");
    }

    @Benchmark
    public void addAndRemoveNewProduct() {
        cart.add(newProduct, 3);
        cart.remove(newProduct);
    }

    @Benchmark
    public void replaceExistingQuantity() {
        cart.add(target, 3);
    }

    @Benchmark
    public void removeAndReinsertExistingProduct() {
        cart.remove(target);
        cart.add(target, 2);
    }

    @Benchmark
    public void decreaseAndRestoreQuantity() {
        cart.decreaseQuantity(target);
        cart.add(target, 2);
    }

    @Benchmark
    public String formatCart() {
        return cart.toString();
    }

    private ProductBean product(String id) {
        ProductBean product = new ProductBean();
        product.setProductId(id);
        return product;
    }
}
