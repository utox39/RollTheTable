package model.dao;

import db.DatabaseConnectionPool;
import model.bean.AddressBean;
import model.bean.AdminBean;
import model.bean.CustomerBean;
import model.bean.InvoiceBean;
import model.bean.OrdersBean;
import model.bean.PaymentMethodBean;
import model.bean.ProductBean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

class DaoReadOperationsTest {
    private MockedStatic<DatabaseConnectionPool> connectionPool;

    @AfterEach
    void tearDown() {
        if (connectionPool != null) {
            connectionPool.close();
            connectionPool = null;
        }
    }

    @Test
    void productDaoMapsRetrievedProductAndCatalogLists() throws Exception {
        ProductBean byId = productRow();
        ProductBean discounted = productRow();
        ProductBean latest = productRow();

        assertEquals("17", byId.getProductId());
        assertEquals("Book", byId.getName());
        assertEquals(ProductBean.SaleStatus.ON_SALE, byId.getSalesStatus());

        List<ProductBean> all = productDaoWithRow(productRow()).doRetriveAll();
        assertEquals(1, all.size());
        assertEquals("Book", all.get(0).getName());

        List<ProductBean> discounts = productDaoWithRow(discounted).retrieveDiscountedProducts();
        assertEquals(1, discounts.size());
        assertEquals(20, discounts.get(0).getDiscount());

        List<ProductBean> latestProducts = productDaoWithRow(latest).retrieveLatestProducts();
        assertEquals(1, latestProducts.size());
        assertEquals(17, Integer.parseInt(latestProducts.get(0).getProductId()));
    }

    @Test
    void productDaoMapsMostPurchasedProductIds() throws Exception {
        Connection connection = mock(Connection.class);
        PreparedStatement idsStatement = mock(PreparedStatement.class);
        PreparedStatement productStatement = mock(PreparedStatement.class);
        ResultSet idRows = rows(true, false);
        ResultSet productRows = rows(true, false);
        productFields(productRows);
        when(connection.prepareStatement(anyString())).thenReturn(idsStatement, productStatement);
        when(idsStatement.executeQuery()).thenReturn(idRows);
        when(idRows.getInt("product_id")).thenReturn(17);
        when(productStatement.executeQuery()).thenReturn(productRows);
        setConnection(connection);

        List<ProductBean> result = new ProductDAO().retrieveMostPurchasedProducts();
        assertEquals(1, result.size());
        assertEquals("17", result.get(0).getProductId());
    }

    @Test
    void productDaoSearchesAndMapsProductNames() throws Exception {
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        ResultSet results = rows(true, false);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(results);
        when(results.getInt("product_id")).thenReturn(17);
        when(results.getString("name")).thenReturn("Book");
        setConnection(connection);

        List<ProductBean> resultsList = new ProductDAO().searchProduct("book");

        assertEquals(1, resultsList.size());
        assertEquals("17", resultsList.get(0).getProductId());
        assertEquals("Book", resultsList.get(0).getName());
    }

    @Test
    void customerDaoMapsCustomerAndAuthenticatesMatchingPassword() throws Exception {
        Connection connection = mock(Connection.class);
        PreparedStatement authStatement = mock(PreparedStatement.class);
        PreparedStatement customerStatement = mock(PreparedStatement.class);
        ResultSet authRows = rows(true, false);
        ResultSet customerRows = rows(true, false);
        when(connection.prepareStatement(anyString())).thenReturn(authStatement, customerStatement);
        when(authStatement.executeQuery()).thenReturn(authRows);
        when(customerStatement.executeQuery()).thenReturn(customerRows);
        when(authRows.getInt("customer_id")).thenReturn(7);
        when(authRows.getString("psw_hash")).thenReturn("hash");
        customerFields(customerRows);
        setConnection(connection);

        CustomerBean authenticated = new CustomerDAO().authenticate("ada", "hash");
        assertNotNull(authenticated);
        assertEquals(7, authenticated.getCustomerId());
        assertEquals("Ada", authenticated.getName());
        assertEquals("ada@example.test", authenticated.getEmail());
    }

    @Test
    void customerDaoReturnsNullForPasswordMismatchAndMapsAllCustomers() throws Exception {
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        ResultSet results = rows(true, false);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(results);
        when(results.getInt("customer_id")).thenReturn(7);
        when(results.getString("psw_hash")).thenReturn("actual");
        setConnection(connection);

        assertNull(new CustomerDAO().authenticate("ada", "wrong"));

        ResultSet allRows = rows(true, false);
        Connection allConnection = mock(Connection.class);
        PreparedStatement allStatement = mock(PreparedStatement.class);
        when(allConnection.prepareStatement(anyString())).thenReturn(allStatement);
        when(allStatement.executeQuery()).thenReturn(allRows);
        customerFields(allRows);
        setConnection(allConnection);
        List<CustomerBean> customers = new CustomerDAO().doRetrieveAll();
        assertEquals(1, customers.size());
        assertEquals("Ada", customers.get(0).getName());
        assertNull(customers.get(0).getPswHash());
    }

    @Test
    void adminDaoMapsAndAuthenticatesMatchingAdmin() throws Exception {
        Connection connection = mock(Connection.class);
        PreparedStatement authStatement = mock(PreparedStatement.class);
        PreparedStatement byIdStatement = mock(PreparedStatement.class);
        ResultSet authRows = rows(true, false);
        ResultSet adminRows = rows(true, false);
        when(connection.prepareStatement(anyString())).thenReturn(authStatement, byIdStatement);
        when(authStatement.executeQuery()).thenReturn(authRows);
        when(byIdStatement.executeQuery()).thenReturn(adminRows);
        when(authRows.getInt("admin_id")).thenReturn(3);
        when(authRows.getString("psw_hash")).thenReturn("hash");
        when(adminRows.getString("username")).thenReturn("root");
        when(adminRows.getString("email")).thenReturn("root@example.test");
        when(adminRows.getString("psw_hash")).thenReturn("hash");
        setConnection(connection);

        AdminBean admin = new AdminDAO().authenticate("root", "hash");
        assertNotNull(admin);
        assertEquals(3, admin.getAdminId());
        assertEquals("root", admin.getUsername());
    }

    @Test
    void adminAuthenticationRejectsIncorrectPassword() throws Exception {
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        ResultSet authRows = rows(true, false);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(authRows);
        when(authRows.getString("psw_hash")).thenReturn("actual");
        setConnection(connection);

        assertNull(new AdminDAO().authenticate("root", "wrong"));
    }

    @Test
    void addressDaoMapsSingleAndMultipleAddresses() throws Exception {
        ResultSet single = rows(true, false);
        addressFields(single);
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(single);
        setConnection(connection);

        AddressBean address = new AddressDAO().doRetrieveById(5);
        assertEquals(5, address.getAddressId());
        assertEquals(9, address.getCustomerId());
        assertEquals("Roma", address.getCity());

        ResultSet multiple = rows(true, false);
        addressFields(multiple);
        Connection listConnection = mock(Connection.class);
        PreparedStatement listStatement = mock(PreparedStatement.class);
        when(listConnection.prepareStatement(anyString())).thenReturn(listStatement);
        when(listStatement.executeQuery()).thenReturn(multiple);
        setConnection(listConnection);

        List<AddressBean> addresses = new AddressDAO().doRetrieveAllByCustomerId(9);
        assertEquals(1, addresses.size());
        assertEquals("Via Roma", addresses.get(0).getStreetName());
    }

    @Test
    void paymentMethodDaoMapsSingleAndMultipleCards() throws Exception {
        Date expiry = Date.valueOf("2028-04-01");
        ResultSet single = rows(true, false);
        when(single.getInt("customer_id")).thenReturn(9);
        when(single.getString("card_number")).thenReturn("4111111111111111");
        when(single.getString("owner")).thenReturn("Ada");
        when(single.getDate("expire_date")).thenReturn(expiry);
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(single);
        setConnection(connection);

        PaymentMethodBean payment = new PaymentMethodDAO().doRetriveById(4);
        assertEquals(4, payment.getPaymentMethodId());
        assertEquals(9, payment.getCustomerId());
        assertEquals(expiry, payment.getExpireDate());

        ResultSet multiple = rows(true, false);
        when(multiple.getInt("payment_method_id")).thenReturn(4);
        when(multiple.getString("card_number")).thenReturn("4111111111111111");
        when(multiple.getString("owner")).thenReturn("Ada");
        when(multiple.getDate("expire_date")).thenReturn(expiry);
        Connection listConnection = mock(Connection.class);
        PreparedStatement listStatement = mock(PreparedStatement.class);
        when(listConnection.prepareStatement(anyString())).thenReturn(listStatement);
        when(listStatement.executeQuery()).thenReturn(multiple);
        setConnection(listConnection);

        List<PaymentMethodBean> payments = new PaymentMethodDAO().doRetrieveAllByCustomerId(9);
        assertEquals(1, payments.size());
        assertEquals("Ada", payments.get(0).getOwner());
    }

    @Test
    void invoiceDaoMapsSingleInvoiceAndInvoiceList() throws Exception {
        ResultSet single = rows(true, false);
        invoiceFields(single);
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(single);
        setConnection(connection);

        InvoiceBean invoice = new InvoiceDAO().doGetInvoiceById(12);
        assertEquals(12, invoice.getInvoiceId());
        assertEquals(7, invoice.getCustomerId());
        assertEquals(new BigDecimal("22"), invoice.getIva());

        ResultSet multiple = rows(true, false);
        invoiceFields(multiple);
        Connection listConnection = mock(Connection.class);
        PreparedStatement listStatement = mock(PreparedStatement.class);
        when(listConnection.prepareStatement(anyString())).thenReturn(listStatement);
        when(listStatement.executeQuery()).thenReturn(multiple);
        setConnection(listConnection);
        List<InvoiceBean> invoices = new InvoiceDAO().doGetAllInvoices();
        assertEquals(1, invoices.size());
        assertEquals("invoice note", invoices.get(0).getNotes());
    }

    @Test
    void invoiceDaoFindsInvoiceByPurchaseId() throws Exception {
        ResultSet resultSet = rows(true, false);
        invoiceFields(resultSet);
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(resultSet);
        setConnection(connection);

        InvoiceBean invoice = new InvoiceDAO().doRetrieveByPurchaseId(3);

        assertEquals(12, invoice.getInvoiceId());
        assertEquals(3, invoice.getPurchaseId());
    }

    @Test
    void invoiceDaoClosesResourcesWhenDriverReturnsNullResultSet() throws Exception {
        Connection byIdConnection = mock(Connection.class);
        PreparedStatement byIdStatement = mock(PreparedStatement.class);
        when(byIdConnection.prepareStatement(anyString())).thenReturn(byIdStatement);
        when(byIdStatement.executeQuery()).thenReturn(null);
        setConnection(byIdConnection);

        assertThrows(NullPointerException.class, () -> new InvoiceDAO().doGetInvoiceById(12));
        org.mockito.Mockito.verify(byIdStatement).close();
        connectionPool.verify(() -> DatabaseConnectionPool.releaseConnection(byIdConnection));

        Connection byPurchaseConnection = mock(Connection.class);
        PreparedStatement byPurchaseStatement = mock(PreparedStatement.class);
        when(byPurchaseConnection.prepareStatement(anyString())).thenReturn(byPurchaseStatement);
        when(byPurchaseStatement.executeQuery()).thenReturn(null);
        setConnection(byPurchaseConnection);

        assertThrows(NullPointerException.class, () -> new InvoiceDAO().doRetrieveByPurchaseId(3));
        org.mockito.Mockito.verify(byPurchaseStatement).close();
        connectionPool.verify(() -> DatabaseConnectionPool.releaseConnection(byPurchaseConnection));
    }

    @Test
    void invoiceDaoPreservesQueryFailureWhenResultSetCloseAlsoFails() throws Exception {
        ResultSet byIdResult = mock(ResultSet.class);
        when(byIdResult.next()).thenThrow(new SQLException("query failed"));
        doThrow(new SQLException("close failed")).when(byIdResult).close();
        Connection byIdConnection = mock(Connection.class);
        PreparedStatement byIdStatement = mock(PreparedStatement.class);
        when(byIdConnection.prepareStatement(anyString())).thenReturn(byIdStatement);
        when(byIdStatement.executeQuery()).thenReturn(byIdResult);
        setConnection(byIdConnection);

        SQLException byIdFailure = assertThrows(SQLException.class,
                () -> new InvoiceDAO().doGetInvoiceById(12));
        assertEquals("query failed", byIdFailure.getMessage());
        assertEquals(1, byIdFailure.getSuppressed().length);
        org.mockito.Mockito.verify(byIdStatement).close();
        connectionPool.verify(() -> DatabaseConnectionPool.releaseConnection(byIdConnection));

        ResultSet byPurchaseResult = mock(ResultSet.class);
        when(byPurchaseResult.next()).thenThrow(new SQLException("query failed"));
        doThrow(new SQLException("close failed")).when(byPurchaseResult).close();
        Connection byPurchaseConnection = mock(Connection.class);
        PreparedStatement byPurchaseStatement = mock(PreparedStatement.class);
        when(byPurchaseConnection.prepareStatement(anyString())).thenReturn(byPurchaseStatement);
        when(byPurchaseStatement.executeQuery()).thenReturn(byPurchaseResult);
        setConnection(byPurchaseConnection);

        SQLException byPurchaseFailure = assertThrows(SQLException.class,
                () -> new InvoiceDAO().doRetrieveByPurchaseId(3));
        assertEquals("query failed", byPurchaseFailure.getMessage());
        assertEquals(1, byPurchaseFailure.getSuppressed().length);
        org.mockito.Mockito.verify(byPurchaseStatement).close();
        connectionPool.verify(() -> DatabaseConnectionPool.releaseConnection(byPurchaseConnection));
    }

    @Test
    void invoiceDaoClosesResourcesWhenReadingResultSetFails() throws Exception {
        ResultSet byIdResult = mock(ResultSet.class);
        when(byIdResult.next()).thenThrow(new SQLException("query failed"));
        Connection byIdConnection = mock(Connection.class);
        PreparedStatement byIdStatement = mock(PreparedStatement.class);
        when(byIdConnection.prepareStatement(anyString())).thenReturn(byIdStatement);
        when(byIdStatement.executeQuery()).thenReturn(byIdResult);
        setConnection(byIdConnection);

        SQLException byIdFailure = assertThrows(SQLException.class,
                () -> new InvoiceDAO().doGetInvoiceById(12));
        assertEquals("query failed", byIdFailure.getMessage());
        assertEquals(0, byIdFailure.getSuppressed().length);
        org.mockito.Mockito.verify(byIdResult).close();
        org.mockito.Mockito.verify(byIdStatement).close();
        connectionPool.verify(() -> DatabaseConnectionPool.releaseConnection(byIdConnection));

        ResultSet byPurchaseResult = mock(ResultSet.class);
        when(byPurchaseResult.next()).thenThrow(new SQLException("query failed"));
        Connection byPurchaseConnection = mock(Connection.class);
        PreparedStatement byPurchaseStatement = mock(PreparedStatement.class);
        when(byPurchaseConnection.prepareStatement(anyString())).thenReturn(byPurchaseStatement);
        when(byPurchaseStatement.executeQuery()).thenReturn(byPurchaseResult);
        setConnection(byPurchaseConnection);

        SQLException byPurchaseFailure = assertThrows(SQLException.class,
                () -> new InvoiceDAO().doRetrieveByPurchaseId(3));
        assertEquals("query failed", byPurchaseFailure.getMessage());
        assertEquals(0, byPurchaseFailure.getSuppressed().length);
        org.mockito.Mockito.verify(byPurchaseResult).close();
        org.mockito.Mockito.verify(byPurchaseStatement).close();
        connectionPool.verify(() -> DatabaseConnectionPool.releaseConnection(byPurchaseConnection));
    }

    @Test
    void ordersDaoRetrievesOrderListsAndDateFilteredOrders() throws Exception {
        ResultSet allOrders = rows(false);
        ResultSet customerOrders = rows(false);
        ResultSet dateRows = rows(false);

        assertEquals(0, ordersListResult(allOrders, false));
        assertEquals(0, ordersListResult(customerOrders, true));

        Connection dateConnection = mock(Connection.class);
        PreparedStatement dateStatement = mock(PreparedStatement.class);
        when(dateConnection.prepareStatement(anyString())).thenReturn(dateStatement);
        when(dateStatement.executeQuery()).thenReturn(dateRows);
        setConnection(dateConnection);
        assertEquals(0, new OrdersDAO().doRetrieveOrdersByDateRange(
                Date.valueOf("2026-01-01"), Date.valueOf("2026-12-31")).size());
    }

    @Test
    void ordersDaoLoadsOrdersFoundWithinDateRange() throws Exception {
        Connection connection = mock(Connection.class);
        PreparedStatement dateStatement = mock(PreparedStatement.class);
        PreparedStatement orderStatement = mock(PreparedStatement.class);
        PreparedStatement itemStatement = mock(PreparedStatement.class);
        ResultSet dateRows = rows(true, false);
        ResultSet orderRows = rows(false);
        ResultSet itemRows = rows(false);
        when(connection.prepareStatement(anyString()))
                .thenReturn(dateStatement, orderStatement, itemStatement);
        when(dateStatement.executeQuery()).thenReturn(dateRows);
        when(dateRows.getInt("order_id")).thenReturn(5);
        when(orderStatement.executeQuery()).thenReturn(orderRows);
        when(itemStatement.executeQuery()).thenReturn(itemRows);
        setConnection(connection);

        List<OrdersBean> orders = new OrdersDAO().doRetrieveOrdersByDateRange(
                Date.valueOf("2026-01-01"), Date.valueOf("2026-12-31"));

        assertEquals(1, orders.size());
    }

    private int ordersListResult(ResultSet orderRows, boolean byCustomer) throws Exception {
        Connection connection = mock(Connection.class);
        PreparedStatement orders = mock(PreparedStatement.class);
        PreparedStatement items = mock(PreparedStatement.class);
        ResultSet itemRows = rows(false);
        when(connection.prepareStatement(anyString())).thenReturn(orders, items);
        when(orders.executeQuery()).thenReturn(orderRows);
        when(items.executeQuery()).thenReturn(itemRows);
        setConnection(connection);
        List<OrdersBean> result = byCustomer
                ? new OrdersDAO().doRetrieveAllByCustomerId(2)
                : new OrdersDAO().doRetrieveAll();
        return result.size();
    }

    private ProductDAO productDaoWithRow(ProductBean product) throws Exception {
        ResultSet resultSet = rows(true, false);
        productFields(resultSet);
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(resultSet);
        setConnection(connection);
        return new ProductDAO();
    }

    private void setConnection(Connection connection) throws Exception {
        if (connectionPool != null) {
            connectionPool.close();
        }
        connectionPool = mockStatic(DatabaseConnectionPool.class);
        connectionPool.when(DatabaseConnectionPool::getConnection).thenReturn(connection);
    }

    private ResultSet rows(boolean... nextResults) throws Exception {
        ResultSet resultSet = mock(ResultSet.class);
        when(resultSet.next()).thenReturn(nextResults[0], tail(nextResults));
        return resultSet;
    }

    private Boolean[] tail(boolean[] values) {
        Boolean[] tail = new Boolean[values.length - 1];
        for (int i = 1; i < values.length; i++) {
            tail[i - 1] = values[i];
        }
        return tail;
    }

    private ProductBean productRow() throws Exception {
        ResultSet resultSet = rows(true, false);
        productFields(resultSet);
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(resultSet);
        setConnection(connection);
        return new ProductDAO().doRetrieveById("17");
    }

    private void productFields(ResultSet resultSet) throws Exception {
        when(resultSet.getString("product_id")).thenReturn("17");
        when(resultSet.getString("name")).thenReturn("Book");
        when(resultSet.getString("category")).thenReturn("Books");
        when(resultSet.getDouble("purchase_price")).thenReturn(5.0);
        when(resultSet.getString("barcode")).thenReturn("123");
        when(resultSet.getDouble("sale_price")).thenReturn(10.0);
        when(resultSet.getString("description")).thenReturn("A book");
        when(resultSet.getInt("stock_quantity")).thenReturn(8);
        when(resultSet.getDouble("discount")).thenReturn(20.0);
        when(resultSet.getInt("minimum_age")).thenReturn(0);
        when(resultSet.getString("vendor")).thenReturn("Publisher");
        when(resultSet.getDouble("iva")).thenReturn(22.0);
        when(resultSet.getString("images_path")).thenReturn("/book.jpg");
        when(resultSet.getString("sale_status")).thenReturn("on_sale");
    }

    private void customerFields(ResultSet resultSet) throws Exception {
        when(resultSet.getInt("customer_id")).thenReturn(7);
        when(resultSet.getString("name")).thenReturn("Ada");
        when(resultSet.getString("surname")).thenReturn("Lovelace");
        when(resultSet.getString("username")).thenReturn("ada");
        when(resultSet.getString("email")).thenReturn("ada@example.test");
        when(resultSet.getString("phone")).thenReturn("123456789");
        when(resultSet.getString("psw_hash")).thenReturn("hash");
    }

    private void addressFields(ResultSet resultSet) throws Exception {
        when(resultSet.getInt("customer_id")).thenReturn(9);
        when(resultSet.getInt("address_id")).thenReturn(5);
        when(resultSet.getString("name")).thenReturn("Ada");
        when(resultSet.getString("surname")).thenReturn("Lovelace");
        when(resultSet.getString("postcode")).thenReturn("00100");
        when(resultSet.getString("city")).thenReturn("Roma");
        when(resultSet.getString("province")).thenReturn("RM");
        when(resultSet.getString("country")).thenReturn("Italia");
        when(resultSet.getString("street_name")).thenReturn("Via Roma");
        when(resultSet.getString("street_number")).thenReturn("1");
        when(resultSet.getString("notes")).thenReturn("");
        when(resultSet.getString("type")).thenReturn("shipping");
    }

    private void invoiceFields(ResultSet resultSet) throws Exception {
        when(resultSet.getInt("invoice_id")).thenReturn(12);
        when(resultSet.getInt("customer_id")).thenReturn(7);
        when(resultSet.getInt("purchase_id")).thenReturn(3);
        when(resultSet.getBigDecimal("iva")).thenReturn(new BigDecimal("22"));
        when(resultSet.getString("notes")).thenReturn("invoice note");
        when(resultSet.getBigDecimal("taxable")).thenReturn(new BigDecimal("100"));
        when(resultSet.getBigDecimal("tax")).thenReturn(new BigDecimal("22"));
    }
}
