package benchmarks.model.bean;

import model.bean.CartBean;
import model.bean.ProductBean;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;

import java.util.Iterator;

@State(Scope.Thread)
public class CartBeanBenchmark {
    @Param({"10", "100", "1000"})
    public int cartSize;

    private CartBean cart;
    private ProductBean matchingProduct;

    @Setup(Level.Trial)
    public void setUp() {
        cart = new CartBean();
        for (int i = 0; i < cartSize; i++) {
            ProductBean product = new ProductBean();
            product.setProductId("product-" + i);
            cart.add(product);
        }

        Iterator<ProductBean> products = cart.getCart().keySet().iterator();
        matchingProduct = products.next();
    }

    @Benchmark
    public void addExistingProduct() {
        cart.add(matchingProduct);
    }
}
