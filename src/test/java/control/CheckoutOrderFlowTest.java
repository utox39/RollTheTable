package control;

import model.bean.AddressBean;
import model.bean.CartBean;
import model.bean.CustomerBean;
import model.bean.InvoiceBean;
import model.bean.OrdersBean;
import model.bean.PaymentMethodBean;
import model.bean.ProductBean;
import model.dao.AddressDAO;
import model.dao.CartDAO;
import model.dao.InvoiceDAO;
import model.dao.OrdersDAO;
import model.dao.PaymentMethodDAO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedConstruction;

import javax.servlet.RequestDispatcher;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CheckoutOrderFlowTest {
    @Test
    void checkoutLoadsCartAddressesAndPaymentMethodsForCustomer() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        CustomerBean customer = new CustomerBean();
        customer.setCustomerId(7);
        CartBean cart = new CartBean();
        AddressBean address = new AddressBean();
        PaymentMethodBean payment = new PaymentMethodBean();
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn(customer);
        when(request.getRequestDispatcher("/views/secure/checkout.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<CartDAO> cartDaos = mockConstruction(
                     CartDAO.class,
                     (dao, context) -> when(dao.retrieveCart(customer)).thenReturn(cart));
             MockedConstruction<AddressDAO> addressDaos = mockConstruction(
                     AddressDAO.class,
                     (dao, context) -> when(dao.doRetrieveAllByCustomerId(7))
                             .thenReturn(Collections.singletonList(address)));
             MockedConstruction<PaymentMethodDAO> paymentDaos = mockConstruction(
                     PaymentMethodDAO.class,
                     (dao, context) -> when(dao.doRetrieveAllByCustomerId(7))
                             .thenReturn(Collections.singletonList(payment)))) {
            new CheckoutController().doGet(request, response);
        }

        verify(session).setAttribute("cart", cart);
        verify(session).setAttribute("addresses", Collections.singletonList(address));
        verify(session).setAttribute("paymentMethods", Collections.singletonList(payment));
        verify(dispatcher).forward(request, response);
    }

    @Test
    void orderSummaryAppliesDiscountCalculatesInvoiceAndClearsCart() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        CustomerBean customer = new CustomerBean();
        customer.setCustomerId(7);
        CartBean cart = new CartBean();
        ProductBean discounted = product("book-1", 10.00, 25);
        ProductBean fullPrice = product("book-2", 5.50, 0);
        cart.add(discounted, 2);
        cart.add(fullPrice, 1);
        PaymentMethodBean payment = new PaymentMethodBean();
        AddressBean address = new AddressBean();
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn(customer);
        when(session.getAttribute("cart")).thenReturn(cart);
        when(request.getParameter("paymentMethod")).thenReturn("3");
        when(request.getParameter("shippingAddress")).thenReturn("4");
        when(request.getParameter("billingAddress")).thenReturn("5");
        when(request.getParameter("shipping-option")).thenReturn("2.50");
        when(request.getRequestDispatcher("/views/secure/orderSummary.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<PaymentMethodDAO> ignoredPayment = mockConstruction(
                     PaymentMethodDAO.class,
                     (dao, context) -> when(dao.doRetriveById(3)).thenReturn(payment));
             MockedConstruction<AddressDAO> ignoredAddress = mockConstruction(
                     AddressDAO.class,
                     (dao, context) -> when(dao.doRetrieveById(any(Integer.class))).thenReturn(address));
             MockedConstruction<OrdersDAO> ordersDaos = mockConstruction(
                     OrdersDAO.class,
                     (dao, context) -> when(dao.doSave(any(OrdersBean.class))).thenReturn(11));
             MockedConstruction<InvoiceDAO> invoiceDaos = mockConstruction(InvoiceDAO.class);
             MockedConstruction<CartDAO> cartDaos = mockConstruction(CartDAO.class)) {
            new OrderController().doGet(request, response);

            ArgumentCaptor<OrdersBean> orderCaptor = ArgumentCaptor.forClass(OrdersBean.class);
            verify(ordersDaos.constructed().get(0)).doSave(orderCaptor.capture());
            OrdersBean savedOrder = orderCaptor.getValue();
            assertEquals(11, savedOrder.getOrderId());
            assertEquals(7, savedOrder.getCustomerId());
            assertEquals(2.50, savedOrder.getShippingPrice());
            assertEquals(7.50, savedOrder.getProducts().get(discounted).getPriceAtPurchase());
            assertEquals(5.50, savedOrder.getProducts().get(fullPrice).getPriceAtPurchase());

            ArgumentCaptor<InvoiceBean> invoiceCaptor = ArgumentCaptor.forClass(InvoiceBean.class);
            verify(invoiceDaos.constructed().get(0)).doSave(invoiceCaptor.capture());
            assertEquals(new BigDecimal("20.5"), invoiceCaptor.getValue().getTaxable());
            assertEquals(new BigDecimal("4.51"), invoiceCaptor.getValue().getTax());
            verify(cartDaos.constructed().get(0)).clearCart(cart.getCartId());
        }

        verify(session).setAttribute("paymentMethod", payment);
        verify(session).setAttribute("shippingAddress", address);
        verify(session).setAttribute("billingAddress", address);
        verify(session).setAttribute("cart", null);
        verify(dispatcher).forward(request, response);
    }

    private ProductBean product(String id, double salePrice, double discount) {
        ProductBean product = new ProductBean();
        product.setProductId(id);
        product.setSalePrice(salePrice);
        product.setDiscount(discount);
        return product;
    }
}
