package util;

import model.bean.CustomerBean;
import model.bean.InvoiceBean;
import model.bean.OrdersBean;
import model.bean.ProductBean;
import model.dao.CustomerDAO;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.when;

class InvoicePDFGeneratorTest {
    @Test
    void generatesReadablePdfForInvoiceAndOrder() throws Exception {
        CustomerBean customer = new CustomerBean();
        customer.setName("Ada");
        customer.setSurname("Lovelace");
        customer.setEmail("ada@example.test");
        customer.setPhone("123456789");
        InvoiceBean invoice = new InvoiceBean();
        invoice.setCustomerId(7);
        invoice.setPurchaseId(9);
        invoice.setIva(new BigDecimal("22"));
        OrdersBean order = new OrdersBean();
        order.setPurchaseDate(new Date(0));
        ProductBean product = new ProductBean();
        product.setProductId("42");
        product.setName("Test Book");
        order.addProducts(product, 2, 12.50);

        try (MockedConstruction<CustomerDAO> ignored = mockConstruction(
                CustomerDAO.class,
                (dao, context) -> when(dao.doRetriveById(7)).thenReturn(customer))) {
            ByteArrayOutputStream output = InvoicePDFGenerator.generateInvoicePDF(invoice, order);
            assertNotNull(output);
            assertTrue(output.size() > 0);
            try (PDDocument document = Loader.loadPDF(output.toByteArray())) {
                assertTrue(document.getNumberOfPages() > 0);
                String text = new PDFTextStripper().getText(document);
                assertTrue(text.indexOf("Codice") < text.indexOf("Test Book"));
                assertTrue(text.indexOf("Test Book") < text.indexOf("Totale senza IVA"));
                assertTrue(text.indexOf("Totale senza IVA") < text.indexOf("Totale Fattura"));
            }
        }
    }

    @Test
    void generatesReadablePdfFromProvidedCustomer() throws Exception {
        CustomerBean customer = new CustomerBean();
        customer.setName("Ada");
        customer.setSurname("Lovelace");
        InvoiceBean invoice = new InvoiceBean();
        invoice.setPurchaseId(9);
        invoice.setIva(new BigDecimal("22"));
        OrdersBean order = new OrdersBean();
        ProductBean product = new ProductBean();
        product.setProductId("42");
        product.setName("Test Book");
        order.addProducts(product, 2, 12.50);

        ByteArrayOutputStream output = InvoicePDFGenerator.generateInvoicePDF(invoice, order, customer);

        assertNotNull(output);
        try (PDDocument document = Loader.loadPDF(output.toByteArray())) {
            assertTrue(new PDFTextStripper().getText(document).contains("Test Book"));
        }
    }

    @Test
    void returnsNullWhenCustomerLookupFails() throws Exception {
        InvoiceBean invoice = new InvoiceBean();
        invoice.setCustomerId(7);
        OrdersBean order = new OrdersBean();

        try (MockedConstruction<CustomerDAO> ignored = mockConstruction(
                CustomerDAO.class,
                (dao, context) -> when(dao.doRetriveById(7))
                        .thenThrow(new java.sql.SQLException("database unavailable")))) {
            assertTrue(InvoicePDFGenerator.generateInvoicePDF(invoice, order) == null);
        }
    }
}
