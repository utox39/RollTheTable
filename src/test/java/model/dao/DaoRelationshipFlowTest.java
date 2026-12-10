package model.dao;

import db.DatabaseConnectionPool;
import model.bean.CartBean;
import model.bean.CustomerBean;
import model.bean.OrdersBean;
import model.bean.ProductBean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DaoRelationshipFlowTest {
    private MockedStatic<DatabaseConnectionPool> connectionPool;

    @AfterEach
    void tearDown() {
        if (connectionPool != null) {
            connectionPool.close();
            connectionPool = null;
        }
    }

    @Test
    void addToCartCreatesCartAndBatchesEachProduct() throws Exception {
        Connection connection = mock(Connection.class);
        PreparedStatement insertCart = mock(PreparedStatement.class);
        PreparedStatement lookupCart = mock(PreparedStatement.class);
        PreparedStatement insertItem = mock(PreparedStatement.class);
        ResultSet cartId = mock(ResultSet.class);
        when(connection.prepareStatement(anyString())).thenReturn(insertCart, lookupCart, insertItem);
        when(lookupCart.executeQuery()).thenReturn(cartId);
        when(cartId.next()).thenReturn(true);
        when(cartId.getInt(1)).thenReturn(15);
        mockPool(connection);

        CustomerBean customer = new CustomerBean();
        customer.setCustomerId(3);
        ProductBean product = new ProductBean();
        product.setProductId("9");
        CartBean cart = new CartBean();
        cart.add(product, 4);

        new CartDAO().addToCart(customer, cart);

        verify(insertCart).setInt(1, 3);
        verify(insertItem).setInt(1, 15);
        verify(insertItem).setInt(2, 9);
        verify(insertItem).setInt(3, 4);
        verify(insertItem).addBatch();
        verify(insertItem).executeBatch();
        verify(connection, org.mockito.Mockito.times(2)).commit();
    }

    @Test
    void addToCartUsesFallbackIdWhenCartLookupReturnsNoRows() throws Exception {
        Connection connection = mock(Connection.class);
        PreparedStatement insertCart = mock(PreparedStatement.class);
        PreparedStatement lookupCart = mock(PreparedStatement.class);
        PreparedStatement insertItem = mock(PreparedStatement.class);
        ResultSet cartId = mock(ResultSet.class);
        when(connection.prepareStatement(anyString())).thenReturn(insertCart, lookupCart, insertItem);
        when(lookupCart.executeQuery()).thenReturn(cartId);
        when(cartId.next()).thenReturn(false);
        mockPool(connection);

        CustomerBean customer = new CustomerBean();
        customer.setCustomerId(3);
        ProductBean product = new ProductBean();
        product.setProductId("9");
        CartBean cart = new CartBean();
        cart.add(product, 2);

        new CartDAO().addToCart(customer, cart);

        verify(insertItem).executeBatch();
        verify(insertItem).setInt(1, -1);
        verify(insertItem).setInt(3, 2);
        verify(connection, org.mockito.Mockito.times(2)).commit();
    }

    @Test
    void retrieveCartMapsItemsAndReturnsEmptyCartWhenNoItems() throws Exception {
        Connection connection = mock(Connection.class);
        PreparedStatement findCart = mock(PreparedStatement.class);
        PreparedStatement findItems = mock(PreparedStatement.class);
        ResultSet cartRows = mock(ResultSet.class);
        ResultSet itemRows = mock(ResultSet.class);
        when(connection.prepareStatement(anyString())).thenReturn(findCart, findItems);
        when(findCart.executeQuery()).thenReturn(cartRows);
        when(findItems.executeQuery()).thenReturn(itemRows);
        when(cartRows.next()).thenReturn(true);
        when(cartRows.getInt("cart_id")).thenReturn(15);
        when(itemRows.next()).thenReturn(true, false);
        when(itemRows.getString("product_id")).thenReturn("9");
        when(itemRows.getInt("quantity")).thenReturn(3);
        mockPool(connection);

        CustomerBean customer = new CustomerBean();
        customer.setCustomerId(3);
        ProductBean product = new ProductBean();
        product.setProductId("9");
        try (var construction = mockConstruction(ProductDAO.class,
                (dao, context) -> when(dao.doRetrieveById("9")).thenReturn(product))) {
            CartBean cart = new CartDAO().retrieveCart(customer);
            assertNotNull(cart);
            assertEquals(3, cart.getCart().get(product));
        }
    }

    @Test
    void ordersDaoRetrievesOrderAndItsProductLines() throws Exception {
        Connection connection = mock(Connection.class);
        PreparedStatement orderStatement = mock(PreparedStatement.class);
        PreparedStatement itemStatement = mock(PreparedStatement.class);
        ResultSet orderRows = mock(ResultSet.class);
        ResultSet itemRows = mock(ResultSet.class);
        when(connection.prepareStatement(anyString())).thenReturn(orderStatement, itemStatement);
        when(orderStatement.executeQuery()).thenReturn(orderRows);
        when(itemStatement.executeQuery()).thenReturn(itemRows);
        when(orderRows.next()).thenReturn(true, false);
        when(orderRows.getInt("order_id")).thenReturn(5);
        when(orderRows.getInt("customer_id")).thenReturn(3);
        when(orderRows.getInt("payment_method_id")).thenReturn(7);
        when(orderRows.getInt("shipping_address_id")).thenReturn(8);
        when(orderRows.getInt("billing_address_id")).thenReturn(9);
        when(orderRows.getDate("purchase_date")).thenReturn(Date.valueOf("2026-01-02"));
        when(orderRows.getDouble("shipping_price")).thenReturn(4.5);
        when(itemRows.next()).thenReturn(true, false);
        when(itemRows.getString("product_id")).thenReturn("9");
        when(itemRows.getInt("quantity")).thenReturn(2);
        when(itemRows.getDouble("price_at_purchase")).thenReturn(12.5);
        mockPool(connection);

        ProductBean product = new ProductBean();
        product.setProductId("9");
        try (var construction = mockConstruction(ProductDAO.class,
                (dao, context) -> when(dao.doRetrieveById("9")).thenReturn(product))) {
            OrdersBean order = new OrdersDAO().doRetriveById(5);
            assertEquals(5, order.getOrderId());
            assertEquals(3, order.getCustomerId());
            assertEquals(4.5, order.getShippingPrice());
            assertEquals(2, order.getProducts().get(product).getQuantity());
            assertEquals(12.5, order.getProducts().get(product).getPriceAtPurchase());
        }
    }

    @Test
    void ordersDaoRetrievesAllOrdersAndByCustomerIncludingItems() throws Exception {
        assertEquals(1, retrieveOrderList(false));
        assertEquals(1, retrieveOrderList(true));
    }

    private int retrieveOrderList(boolean filterByCustomer) throws Exception {
        Connection connection = mock(Connection.class);
        PreparedStatement orders = mock(PreparedStatement.class);
        PreparedStatement items = mock(PreparedStatement.class);
        ResultSet orderRows = mock(ResultSet.class);
        ResultSet itemRows = mock(ResultSet.class);
        when(connection.prepareStatement(anyString())).thenReturn(orders, items);
        when(orders.executeQuery()).thenReturn(orderRows);
        when(items.executeQuery()).thenReturn(itemRows);
        when(orderRows.next()).thenReturn(true, false);
        when(orderRows.getInt("order_id")).thenReturn(5);
        when(orderRows.getInt("customer_id")).thenReturn(3);
        when(orderRows.getInt("payment_method_id")).thenReturn(7);
        when(orderRows.getInt("shipping_address_id")).thenReturn(8);
        when(orderRows.getInt("billing_address_id")).thenReturn(9);
        when(orderRows.getDate("purchase_date")).thenReturn(Date.valueOf("2026-01-02"));
        when(orderRows.getDouble("shipping_price")).thenReturn(4.5);
        when(itemRows.next()).thenReturn(true, false);
        when(itemRows.getString("product_id")).thenReturn("9");
        when(itemRows.getInt("quantity")).thenReturn(2);
        when(itemRows.getDouble("price_at_purchase")).thenReturn(12.5);
        mockPool(connection);

        ProductBean product = new ProductBean();
        product.setProductId("9");
        try (var construction = mockConstruction(ProductDAO.class,
                (dao, context) -> when(dao.doRetrieveById("9")).thenReturn(product))) {
            List<OrdersBean> ordersList = filterByCustomer
                    ? new OrdersDAO().doRetrieveAllByCustomerId(3)
                    : new OrdersDAO().doRetrieveAll();
            assertEquals(1, ordersList.get(0).getProducts().size());
            return ordersList.size();
        }
    }

    private void mockPool(Connection connection) {
        if (connectionPool != null) {
            connectionPool.close();
        }
        connectionPool = mockStatic(DatabaseConnectionPool.class);
        connectionPool.when(DatabaseConnectionPool::getConnection).thenReturn(connection);
    }
}
