package util;

import model.bean.CustomerBean;
import model.bean.InvoiceBean;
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

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Date;
import java.util.concurrent.TimeUnit;

@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 3, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Fork(2)
public class InvoicePDFGeneratorBenchmark {
    @Param({"1", "10", "25"})
    public int productLines;

    private InvoiceBean invoice;
    private OrdersBean order;
    private CustomerBean customer;

    @Setup(Level.Trial)
    public void setUp() {
        customer = new CustomerBean();
        customer.setName("Ada");
        customer.setSurname("Lovelace");
        customer.setEmail("ada@example.test");
        customer.setPhone("123456789");

        invoice = new InvoiceBean();
        invoice.setPurchaseId(9);
        invoice.setIva(new BigDecimal("22"));

        order = new OrdersBean();
        order.setPurchaseDate(new Date(0));
        for (int i = 0; i < productLines; i++) {
            ProductBean product = new ProductBean();
            product.setProductId("product-" + i);
            product.setName("Benchmark product " + i);
            order.addProducts(product, 2, 12.50);
        }
    }

    @Benchmark
    public ByteArrayOutputStream generateInvoicePDF() throws IOException {
        return InvoicePDFGenerator.generateInvoicePDF(invoice, order, customer);
    }
}
