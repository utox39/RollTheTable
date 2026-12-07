package model.dao;

import db.DatabaseConnectionPool;
import model.bean.AddressBean;
import model.bean.CartBean;
import model.bean.CustomerBean;
import model.bean.InvoiceBean;
import model.bean.OrdersBean;
import model.bean.PaymentMethodBean;
import model.bean.ProductBean;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.sql.Connection;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class DaoPreparationFailureTest {
    @Test
    void daosReleaseConnectionsWhenStatementPreparationFails() throws Exception {
        Connection connection = mock(Connection.class);
        when(connection.prepareStatement(anyString()))
                .thenThrow(new SQLException("statement preparation failed"));
        when(connection.prepareStatement(anyString(), org.mockito.ArgumentMatchers.anyInt()))
                .thenThrow(new SQLException("statement preparation failed"));

        try (MockedStatic<DatabaseConnectionPool> pool = mockStatic(DatabaseConnectionPool.class)) {
            pool.when(DatabaseConnectionPool::getConnection).thenReturn(connection);

            assertThrows(SQLException.class, () -> new CartDAO().addToCart(
                    new CustomerBean(), new CartBean()));
            assertThrows(SQLException.class, () -> new CartDAO().retrieveCart(new CustomerBean()));
            assertThrows(SQLException.class, () -> new CartDAO().removeFromCart(
                    new CartBean(), product()));
            assertThrows(SQLException.class, () -> new CartDAO().doUpdateQuantity(
                    new CartBean(), product(), 1));
            assertThrows(SQLException.class, () -> new CartDAO().clearCart(1));
            assertThrows(SQLException.class, () -> new AdminDAO().doRetriveById(1));
            assertThrows(SQLException.class, () -> new AdminDAO().authenticate("admin", "hash"));
            assertThrows(SQLException.class, () -> new ProductDAO().searchProduct("book"));
            assertThrows(SQLException.class, () -> new ProductDAO().doRetrieveById("1"));
            assertThrows(SQLException.class, () -> new ProductDAO().doRetriveAll());
            assertThrows(SQLException.class, () -> new ProductDAO().doSave(new ProductBean()));
            assertThrows(SQLException.class, () -> new ProductDAO().doUpdate(new ProductBean(), 1));
            assertThrows(SQLException.class, () -> new ProductDAO().doDelete(1));
            assertThrows(SQLException.class, () -> new ProductDAO().retrieveLatestProducts());
            assertThrows(SQLException.class, () -> new ProductDAO().retrieveDiscountedProducts());
            assertThrows(SQLException.class, () -> new ProductDAO().retrieveMostPurchasedProducts());
            assertThrows(SQLException.class, () -> new PaymentMethodDAO().doRetriveById(1));
            assertThrows(SQLException.class, () -> new PaymentMethodDAO().doRetrieveAllByCustomerId(1));
            assertThrows(SQLException.class, () -> new PaymentMethodDAO().doSave(new PaymentMethodBean()));
            assertThrows(SQLException.class, () -> new AddressDAO().doRetrieveById(1));
            assertThrows(SQLException.class, () -> new AddressDAO().doRetrieveAllByCustomerId(1));
            assertThrows(SQLException.class, () -> new AddressDAO().doSave(new AddressBean()));
            assertThrows(SQLException.class, () -> new CustomerDAO().doRetrieveAll());
            assertThrows(SQLException.class, () -> new CustomerDAO().doRetriveById(1));
            assertThrows(SQLException.class, () -> new CustomerDAO().doSave(new CustomerBean()));
            assertThrows(SQLException.class, () -> new CustomerDAO().doUpdate(new CustomerBean()));
            assertThrows(SQLException.class, () -> new CustomerDAO().authenticate("customer", "hash"));
            assertThrows(SQLException.class, () -> new CustomerDAO().doesCredentialExists("customer"));
            assertThrows(SQLException.class, () -> new InvoiceDAO().doGetInvoiceById(1));
            assertThrows(SQLException.class, () -> new InvoiceDAO().doSave(new InvoiceBean()));
            assertThrows(SQLException.class, () -> new OrdersDAO().doRetriveById(1));
            assertThrows(SQLException.class, () -> new OrdersDAO().doSave(new OrdersBean()));
            assertThrows(SQLException.class, () -> new OrdersDAO().doRetrieveAll());
            assertThrows(SQLException.class, () -> new OrdersDAO().doRetrieveAllByCustomerId(1));
            assertThrows(SQLException.class, () -> new OrdersDAO().doRetrieveOrdersByDateRange(
                    java.sql.Date.valueOf("2026-01-01"), java.sql.Date.valueOf("2026-01-31")));
        }
    }

    private ProductBean product() {
        ProductBean product = new ProductBean();
        product.setProductId("1");
        return product;
    }
}
