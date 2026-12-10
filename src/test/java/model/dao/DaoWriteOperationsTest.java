package model.dao;

import db.DatabaseConnectionPool;
import model.bean.AddressBean;
import model.bean.CartBean;
import model.bean.CustomerBean;
import model.bean.InvoiceBean;
import model.bean.OrdersBean;
import model.bean.PaymentMethodBean;
import model.bean.ProductBean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DaoWriteOperationsTest {
    private Connection connection;
    private PreparedStatement statement;
    private MockedStatic<DatabaseConnectionPool> connectionPool;

    @BeforeEach
    void setUp() throws Exception {
        connection = mock(Connection.class);
        statement = mock(PreparedStatement.class);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(connection.prepareStatement(anyString(), anyInt())).thenReturn(statement);
        connectionPool = mockStatic(DatabaseConnectionPool.class);
        connectionPool.when(DatabaseConnectionPool::getConnection).thenReturn(connection);
    }

    @AfterEach
    void tearDown() {
        connectionPool.close();
    }

    @Test
    void customerDaoSavesAndUpdatesCustomer() throws Exception {
        CustomerBean customer = new CustomerBean();
        customer.setCustomerId(4);
        customer.setName("Ada");
        customer.setSurname("Lovelace");
        customer.setUsername("ada");
        customer.setEmail("ada@example.test");
        customer.setPhone("123");
        customer.setPswHash("hash");
        CustomerDAO dao = new CustomerDAO();

        dao.doSave(customer);
        dao.doUpdate(customer);

        verify(statement, org.mockito.Mockito.times(2)).executeUpdate();
        verify(connection, org.mockito.Mockito.times(2)).commit();
    }

    @Test
    void addressDaoSavesAddress() throws Exception {
        AddressBean address = new AddressBean();
        address.setCustomerId(2);
        address.setName("Ada");
        address.setSurname("Lovelace");
        address.setPostcode("00100");
        address.setCity("Roma");
        address.setProvince("RM");
        address.setCountry("Italia");
        address.setStreetName("Via Roma");
        address.setStreetNumber("1");
        address.setNotes("");
        address.setType("shipping");

        new AddressDAO().doSave(address);

        verify(statement).setString(11, "shipping");
        verify(connection).commit();
    }

    @Test
    void paymentMethodDaoSavesCardWithExpiryDate() throws Exception {
        PaymentMethodBean payment = new PaymentMethodBean();
        payment.setCustomerId(2);
        payment.setCardNumber("4111111111111111");
        payment.setOwner("Ada");
        payment.setExpireDate(new Date(0));

        new PaymentMethodDAO().doSave(payment);

        verify(statement).setDate(4, new java.sql.Date(0));
        verify(connection).commit();
    }

    @Test
    void productDaoSavesUpdatesAndDeletesProduct() throws Exception {
        ProductBean product = new ProductBean();
        product.setName("Book");
        product.setSalesStatus(ProductBean.SaleStatus.ON_SALE);
        ProductDAO dao = new ProductDAO();

        dao.doSave(product);
        dao.doUpdate(product, 9);
        dao.doDelete(9);

        verify(statement, org.mockito.Mockito.times(3)).executeUpdate();
        verify(connection, org.mockito.Mockito.times(3)).commit();
    }

    @Test
    void cartDaoRemovesUpdatesAndClearsCartRows() throws Exception {
        CartBean cart = new CartBean();
        cart.setId(5);
        ProductBean product = new ProductBean();
        product.setProductId("7");
        CartDAO dao = new CartDAO();

        dao.removeFromCart(cart, product);
        dao.doUpdateQuantity(cart, product, 3);
        dao.clearCart(5);

        verify(statement, org.mockito.Mockito.times(3)).executeUpdate();
        verify(connection, org.mockito.Mockito.times(3)).commit();
    }

    @Test
    void invoiceDaoReturnsGeneratedInvoiceId() throws Exception {
        ResultSet keys = mock(ResultSet.class);
        when(statement.getGeneratedKeys()).thenReturn(keys);
        when(keys.next()).thenReturn(true);
        when(keys.getInt(1)).thenReturn(17);
        InvoiceBean invoice = new InvoiceBean();
        invoice.setCustomerId(1);
        invoice.setPurchaseId(2);
        invoice.setIva(new BigDecimal("22"));
        invoice.setTaxable(new BigDecimal("10"));
        invoice.setTax(new BigDecimal("2.2"));

        assertEquals(17, new InvoiceDAO().doSave(invoice));

        verify(connection).commit();
    }

    @Test
    void invoiceDaoReportsMissingGeneratedId() throws Exception {
        ResultSet keys = mock(ResultSet.class);
        when(statement.getGeneratedKeys()).thenReturn(keys);
        when(keys.next()).thenReturn(false);
        InvoiceBean invoice = new InvoiceBean();

        org.junit.jupiter.api.Assertions.assertThrows(
                java.sql.SQLException.class,
                () -> new InvoiceDAO().doSave(invoice)
        );
    }

    @Test
    void ordersDaoReturnsGeneratedOrderId() throws Exception {
        ResultSet keys = mock(ResultSet.class);
        when(statement.getGeneratedKeys()).thenReturn(keys);
        when(keys.next()).thenReturn(true);
        when(keys.getInt(1)).thenReturn(19);
        OrdersBean order = new OrdersBean();
        order.setCustomerId(1);
        order.setPaymentMethodId(2);
        order.setShippingAddressId(3);
        order.setBillingAddressId(4);
        order.setShippingPrice(5);

        assertEquals(19, new OrdersDAO().doSave(order));

        verify(connection).commit();
    }

    @Test
    void ordersDaoSavesProductLinesInBatch() throws Exception {
        PreparedStatement orderStatement = mock(PreparedStatement.class);
        PreparedStatement itemStatement = mock(PreparedStatement.class);
        Connection orderConnection = mock(Connection.class);
        when(orderConnection.prepareStatement(
                anyString(), anyInt())).thenReturn(orderStatement);
        when(orderConnection.prepareStatement(anyString())).thenReturn(itemStatement);
        connectionPool.when(DatabaseConnectionPool::getConnection).thenReturn(orderConnection);
        ResultSet keys = mock(ResultSet.class);
        when(orderStatement.getGeneratedKeys()).thenReturn(keys);
        when(keys.next()).thenReturn(true);
        when(keys.getInt(1)).thenReturn(19);
        OrdersBean order = new OrdersBean();
        ProductBean product = new ProductBean();
        product.setProductId("7");
        order.addProducts(product, 2, 8.5);

        assertEquals(19, new OrdersDAO().doSave(order));

        verify(itemStatement).setInt(1, 19);
        verify(itemStatement).setInt(2, 7);
        verify(itemStatement).setInt(3, 2);
        verify(itemStatement).setDouble(4, 8.5);
        verify(itemStatement).addBatch();
        verify(itemStatement).executeBatch();
    }

    @Test
    void ordersDaoReportsMissingGeneratedId() throws Exception {
        ResultSet keys = mock(ResultSet.class);
        when(statement.getGeneratedKeys()).thenReturn(keys);
        when(keys.next()).thenReturn(false);

        org.junit.jupiter.api.Assertions.assertThrows(
                java.sql.SQLException.class,
                () -> new OrdersDAO().doSave(new OrdersBean())
        );
    }

    @Test
    void customerDaoChecksCredentialExistence() throws Exception {
        ResultSet resultSet = mock(ResultSet.class);
        when(statement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(true);

        assertTrue(new CustomerDAO().doesCredentialExists("ada"));
    }
}
