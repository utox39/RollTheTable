package model.dao;

import db.DatabaseConnectionPool;
import model.bean.CustomerBean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class DaoEmptyResultTest {
    private Connection connection;
    private PreparedStatement statement;
    private ResultSet resultSet;
    private MockedStatic<DatabaseConnectionPool> connectionPool;

    @BeforeEach
    void setUp() throws Exception {
        connection = mock(Connection.class);
        statement = mock(PreparedStatement.class);
        resultSet = mock(ResultSet.class);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(connection.prepareStatement(anyString(), anyInt())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(false);

        connectionPool = mockStatic(DatabaseConnectionPool.class);
        connectionPool.when(DatabaseConnectionPool::getConnection).thenReturn(connection);
    }

    @AfterEach
    void tearDown() {
        connectionPool.close();
    }

    @Test
    void addressDaoReturnsNullAndEmptyListWhenNoRowsExist() throws Exception {
        AddressDAO dao = new AddressDAO();

        assertNull(dao.doRetrieveById(1));
        assertEquals(0, dao.doRetrieveAllByCustomerId(2).size());
    }

    @Test
    void adminDaoReturnsNullWhenNoMatchingAdminExists() throws Exception {
        assertNull(new AdminDAO().doRetriveById(1));
        assertNull(new AdminDAO().authenticate("missing", "hash"));
    }

    @Test
    void customerDaoReturnsNullAndEmptyListWhenNoRowsExist() throws Exception {
        CustomerDAO dao = new CustomerDAO();

        assertNull(dao.doRetriveById(1));
        assertNull(dao.authenticate("missing", "hash"));
        assertEquals(0, dao.doRetrieveAll().size());
    }

    @Test
    void paymentMethodDaoReturnsNullAndEmptyListWhenNoRowsExist() throws Exception {
        PaymentMethodDAO dao = new PaymentMethodDAO();

        assertNull(dao.doRetriveById(1));
        assertEquals(0, dao.doRetrieveAllByCustomerId(2).size());
    }

    @Test
    void productDaoReturnsNullAndEmptySearchResultsWhenNoRowsExist() throws Exception {
        ProductDAO dao = new ProductDAO();

        assertNull(dao.doRetrieveById("1"));
        assertEquals(0, dao.searchProduct("missing").size());
    }

    @Test
    void cartDaoReturnsNullWhenCustomerHasNoCart() throws Exception {
        CustomerBean customer = new CustomerBean();
        customer.setCustomerId(2);

        assertNull(new CartDAO().retrieveCart(customer));
    }

    @Test
    void ordersDaoReturnsAnEmptyOrderWhenOrderHasNoRows() throws Exception {
        assertEquals(0, new OrdersDAO().doRetriveById(1).getProducts().size());
    }

    @Test
    void invoiceDaoReturnsNullWhenPurchaseHasNoInvoice() throws Exception {
        InvoiceDAO dao = new InvoiceDAO();
        assertNull(dao.doGetInvoiceById(1));
        assertNull(dao.doRetrieveByPurchaseId(1));
    }
}
