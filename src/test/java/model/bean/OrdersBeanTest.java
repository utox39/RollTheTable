package model.bean;

import org.junit.jupiter.api.Test;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class OrdersBeanTest {
    @Test
    void addProductsStoresPurchaseQuantityAndPrice() {
        OrdersBean order = new OrdersBean();
        ProductBean product = new ProductBean();
        product.setProductId("book-1");

        order.addProducts(product, 2, 12.50);

        OrdersBean.PurchaseInfo purchaseInfo = order.getProducts().get(product);
        assertNotNull(purchaseInfo);
        assertEquals(2, purchaseInfo.getQuantity());
        assertEquals(12.50, purchaseInfo.getPriceAtPurchase());
    }

    @Test
    void orderStoresAndReturnsAllProperties() {
        OrdersBean order = new OrdersBean();
        Date purchaseDate = new Date();
        order.setOrderId(1);
        order.setCustomerId(2);
        order.setPaymentMethodId(3);
        order.setShippingAddressId(4);
        order.setBillingAddressId(5);
        order.setPurchaseDate(purchaseDate);
        order.setShippingPrice(6.75);

        assertEquals(1, order.getOrderId());
        assertEquals(2, order.getCustomerId());
        assertEquals(3, order.getPaymentMethodId());
        assertEquals(4, order.getShippingAddressId());
        assertEquals(5, order.getBillingAddressId());
        assertSame(purchaseDate, order.getPurchaseDate());
        assertEquals(6.75, order.getShippingPrice());
    }

    @Test
    void purchaseInfoCanUpdateQuantityAndPrice() {
        OrdersBean.PurchaseInfo info = new OrdersBean().new PurchaseInfo(1, 0.0);

        info.setQuantity(5);
        info.setPriceAtPurchase(12.25);

        assertEquals(5, info.getQuantity());
        assertEquals(12.25, info.getPriceAtPurchase());
    }
}
