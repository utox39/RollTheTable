package model.bean;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BeanPropertiesTest {
    @Test
    void customerBeanStoresAndReturnsEveryProperty() {
        CustomerBean customer = new CustomerBean();
        customer.setCustomerId(12);
        customer.setName("Ada");
        customer.setSurname("Lovelace");
        customer.setUsername("ada");
        customer.setEmail("ada@example.test");
        customer.setPhone("123456789");
        customer.setPswHash("hashed");

        assertEquals(12, customer.getCustomerId());
        assertEquals("Ada", customer.getName());
        assertEquals("Lovelace", customer.getSurname());
        assertEquals("ada", customer.getUsername());
        assertEquals("ada@example.test", customer.getEmail());
        assertEquals("123456789", customer.getPhone());
        assertEquals("hashed", customer.getPswHash());
    }

    @Test
    void addressBeanStoresAndReturnsEveryProperty() {
        AddressBean address = new AddressBean();
        address.setAddressId(1);
        address.setCustomerId(2);
        address.setName("Ada");
        address.setSurname("Lovelace");
        address.setPostcode("00100");
        address.setCity("Roma");
        address.setProvince("RM");
        address.setCountry("Italia");
        address.setStreetName("Via Roma");
        address.setStreetNumber("10");
        address.setNotes("Interno 3");
        address.setType("shipping");

        assertEquals(1, address.getAddressId());
        assertEquals(2, address.getCustomerId());
        assertEquals("Ada", address.getName());
        assertEquals("Lovelace", address.getSurname());
        assertEquals("00100", address.getPostcode());
        assertEquals("Roma", address.getCity());
        assertEquals("RM", address.getProvince());
        assertEquals("Italia", address.getCountry());
        assertEquals("Via Roma", address.getStreetName());
        assertEquals("10", address.getStreetNumber());
        assertEquals("Interno 3", address.getNotes());
        assertEquals("shipping", address.getType());
        assertTrue(address.toString().contains("Via Roma"));
    }

    @Test
    void adminBeanStoresAndReturnsEveryProperty() {
        AdminBean admin = new AdminBean();
        admin.setAdminId(3);
        admin.setUsername("root");
        admin.setEmail("root@example.test");
        admin.setPswHash("hashed");

        assertEquals(3, admin.getAdminId());
        assertEquals("root", admin.getUsername());
        assertEquals("root@example.test", admin.getEmail());
        assertEquals("hashed", admin.getPswHash());
        assertTrue(admin.toString().contains("root"));
    }

    @Test
    void invoiceBeanStoresAndReturnsEveryProperty() {
        InvoiceBean invoice = new InvoiceBean();
        Date date = Date.valueOf("2026-12-07");
        BigDecimal iva = new BigDecimal("22");
        BigDecimal taxable = new BigDecimal("100.00");
        BigDecimal tax = new BigDecimal("22.00");
        invoice.setInvoiceId(4);
        invoice.setCustomerId(5);
        invoice.setPurchaseId(6);
        invoice.setInvoiceDate(date);
        invoice.setIva(iva);
        invoice.setTaxable(taxable);
        invoice.setTax(tax);
        invoice.setNotes("paid");
        invoice.setClientName("Ada Lovelace");
        invoice.setClientAddress("Via Roma 10");
        invoice.setClientVat("IT123");

        assertEquals(4, invoice.getInvoiceId());
        assertEquals(5, invoice.getCustomerId());
        assertEquals(6, invoice.getPurchaseId());
        assertSame(date, invoice.getInvoiceDate());
        assertSame(iva, invoice.getIva());
        assertSame(taxable, invoice.getTaxable());
        assertSame(tax, invoice.getTax());
        assertEquals("paid", invoice.getNotes());
        assertEquals("Ada Lovelace", invoice.getClientName());
        assertEquals("Via Roma 10", invoice.getClientAddress());
        assertEquals("IT123", invoice.getClientVat());
    }

    @Test
    void paymentMethodBeanStoresAndReturnsEveryProperty() {
        PaymentMethodBean payment = new PaymentMethodBean();
        Date expiry = Date.valueOf("2028-04-01");
        payment.setPaymentMethodId(7);
        payment.setCustomerId(8);
        payment.setCardNumber("4111111111111111");
        payment.setOwner("Ada Lovelace");
        payment.setExpireDate(expiry);

        assertEquals(7, payment.getPaymentMethodId());
        assertEquals(8, payment.getCustomerId());
        assertEquals("4111111111111111", payment.getCardNumber());
        assertEquals("Ada Lovelace", payment.getOwner());
        assertSame(expiry, payment.getExpireDate());
    }

    @Test
    void productBeanStoresAndReturnsEveryProperty() {
        ProductBean product = new ProductBean();
        product.setProductId("42");
        product.setName("Book");
        product.setPurchasePrice(4.5);
        product.setIva(22);
        product.setSalePrice(9.99);
        product.setImagesPath("/images/book.jpg");
        product.setDescription("A book");
        product.setVendor("Publisher");
        product.setStockQuantity(10);
        product.setDiscount(15);
        product.setCategory("Books");
        product.setMinimumAge(12);
        product.setBarcode("123456789");
        product.setSalesStatus(ProductBean.SaleStatus.ON_SALE);

        assertEquals("42", product.getProductId());
        assertEquals("Book", product.getName());
        assertEquals(4.5, product.getPurchasePrice());
        assertEquals(22, product.getIva());
        assertEquals(9.99, product.getSalePrice());
        assertEquals("/images/book.jpg", product.getImagesPath());
        assertEquals("A book", product.getDescription());
        assertEquals("Publisher", product.getVendor());
        assertEquals(10, product.getStockQuantity());
        assertEquals(15, product.getDiscount());
        assertEquals("Books", product.getCategory());
        assertEquals(12, product.getMinimumAge());
        assertEquals("123456789", product.getBarcode());
        assertEquals(ProductBean.SaleStatus.ON_SALE, product.getSalesStatus());
        assertTrue(product.toString().contains("salesStatus=ON_SALE"));
        assertEquals(4, ProductBean.SaleStatus.values().length);
    }
}
