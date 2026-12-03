package model.bean;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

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
}
