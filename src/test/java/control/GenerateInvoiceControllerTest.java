package control;

import model.bean.InvoiceBean;
import model.bean.OrdersBean;
import model.dao.InvoiceDAO;
import model.dao.OrdersDAO;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import util.InvoicePDFGenerator;

import javax.servlet.ServletOutputStream;
import javax.servlet.WriteListener;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.sql.SQLException;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GenerateInvoiceControllerTest {
    @Test
    void invoiceLookupReturnsNotFoundWhenInvoiceIsMissing() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getParameter("orderId")).thenReturn("4");

        try (var ignored = mockConstruction(
                InvoiceDAO.class,
                (dao, context) -> when(dao.doRetrieveByPurchaseId(4)).thenReturn(null))) {
            new GenerateInvoiceController().doGet(request, response);
        }

        verify(response).sendError(HttpServletResponse.SC_NOT_FOUND, "No invoice found for order ID: 4");
    }

    @Test
    void invoiceLookupReturnsNotFoundWhenOrderIsMissing() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getParameter("orderId")).thenReturn("4");
        InvoiceBean invoice = new InvoiceBean();

        try (var ignoredInvoices = mockConstruction(
                     InvoiceDAO.class,
                     (dao, context) -> when(dao.doRetrieveByPurchaseId(4)).thenReturn(invoice));
             var ignoredOrders = mockConstruction(
                     OrdersDAO.class,
                     (dao, context) -> when(dao.doRetriveById(4)).thenReturn(null))) {
            new GenerateInvoiceController().doGet(request, response);
        }

        verify(response).sendError(HttpServletResponse.SC_NOT_FOUND, "No order found for ID: 4");
    }

    @Test
    void sessionInvoicePathGeneratesAndWritesPdf() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        OrdersBean order = new OrdersBean();
        order.setOrderId(8);
        InvoiceBean invoice = new InvoiceBean();
        invoice.setInvoiceId(10);
        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        pdf.write(new byte[]{1, 2, 3});
        ByteArrayOutputStream responseBytes = new ByteArrayOutputStream();
        when(request.getParameter("orderId")).thenReturn(null);
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute("orderDetails")).thenReturn(order);
        when(session.getAttribute("invoice")).thenReturn(invoice);
        when(response.getOutputStream()).thenReturn(outputStream(responseBytes));

        try (MockedStatic<InvoicePDFGenerator> generator = mockStatic(InvoicePDFGenerator.class)) {
            generator.when(() -> InvoicePDFGenerator.generateInvoicePDF(invoice, order)).thenReturn(pdf);

            new GenerateInvoiceController().doGet(request, response);

            generator.verify(() -> InvoicePDFGenerator.generateInvoicePDF(invoice, order));
        }

        verify(response).setContentType("application/pdf");
        verify(response).setHeader("Content-Disposition", "attachment; filename=Fattura_10.pdf");
        verify(response).setContentLength(3);
        org.junit.jupiter.api.Assertions.assertArrayEquals(new byte[]{1, 2, 3}, responseBytes.toByteArray());
    }

    @Test
    void sessionInvoiceFetchesInvoiceWhenNotAlreadyStored() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        OrdersBean order = new OrdersBean();
        order.setOrderId(8);
        when(request.getParameter("orderId")).thenReturn("");
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute("orderDetails")).thenReturn(order);
        when(session.getAttribute("invoice")).thenReturn(null);

        try (var ignored = mockConstruction(
                InvoiceDAO.class,
                (dao, context) -> when(dao.doRetrieveByPurchaseId(8)).thenReturn(null))) {
            new GenerateInvoiceController().doGet(request, response);
        }

        verify(response).sendError(HttpServletResponse.SC_NOT_FOUND,
                "No invoice found for this session order.");
    }

    @Test
    void invoiceDatabaseFailureRedirectsToFallback() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getParameter("orderId")).thenReturn("4");

        try (var ignored = mockConstruction(
                InvoiceDAO.class,
                (dao, context) -> when(dao.doRetrieveByPurchaseId(4))
                        .thenThrow(new SQLException("offline")))) {
            new GenerateInvoiceController().doGet(request, response);
        }

        verify(response).setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        verify(response).sendRedirect("views/fallback.jsp");
    }

    private ServletOutputStream outputStream(ByteArrayOutputStream output) {
        return new ServletOutputStream() {
            @Override
            public boolean isReady() {
                return true;
            }

            @Override
            public void setWriteListener(WriteListener writeListener) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void write(int value) throws IOException {
                output.write(value);
            }
        };
    }
}
