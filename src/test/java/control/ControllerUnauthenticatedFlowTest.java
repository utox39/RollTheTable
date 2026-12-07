package control;

import model.bean.CartBean;
import org.junit.jupiter.api.Test;

import javax.servlet.RequestDispatcher;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ControllerUnauthenticatedFlowTest {
    @Test
    void checkoutRedirectsUnauthenticatedUser() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        when(request.getSession()).thenReturn(session);

        new CheckoutController().doGet(request, response);

        verify(response).sendRedirect("views/fallback.jsp");
        verify(request, never()).getRequestDispatcher(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void orderSummaryRedirectsWhenUserOrCartIsMissing() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn(null);
        when(session.getAttribute("cart")).thenReturn(new CartBean());

        new OrderController().doGet(request, response);

        verify(response).sendRedirect("views/login.jsp");
        verify(request, never()).getRequestDispatcher(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void orderSummaryRedirectsWhenCartIsMissing() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn(new model.bean.CustomerBean());
        when(session.getAttribute("cart")).thenReturn(null);

        new OrderController().doGet(request, response);

        verify(response).sendRedirect("views/login.jsp");
    }

    @Test
    void paymentMethodControllerRedirectsUnauthenticatedUser() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn(null);

        new PaymentMethodController().doPost(request, response);

        verify(response).sendRedirect("views/login.jsp");
    }

    @Test
    void customerUpdateRedirectsWhenThereIsNoLoggedInCustomer() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn(null);

        new CustomerController().doPost(request, response);

        verify(response).sendRedirect("views/fallback.jsp");
        verify(request, never()).getParameter(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void cartDoesNothingForAnAdminSession() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("isAdmin")).thenReturn(true);

        new CartController().doGet(request, response);

        verify(response, never()).sendRedirect(org.mockito.ArgumentMatchers.anyString());
        verify(request, never()).getRequestDispatcher(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void searchRejectsMissingOrBlankQuery() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getParameter("query")).thenReturn("   ");

        new SearchController().doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_BAD_REQUEST);
        verify(response).sendRedirect("views/fallback.jsp");
    }

    @Test
    void registerShowsFormWhenCredentialCheckIsNotRequested() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(request.getRequestDispatcher("/views/register.jsp")).thenReturn(dispatcher);

        new RegisterController().doGet(request, response);

        verify(dispatcher).forward(request, response);
    }

    @Test
    void registerRedirectsWhenARequiredFieldIsMissing() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getParameter("name")).thenReturn(null);

        new RegisterController().doPost(request, response);

        verify(response).sendRedirect("views/register.jsp");
        verify(request, never()).getSession();
    }

    @Test
    void generateInvoiceRejectsMalformedOrderId() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getParameter("orderId")).thenReturn("not-a-number");

        new GenerateInvoiceController().doGet(request, response);

        verify(response).sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid orderId format.");
    }

    @Test
    void generateInvoiceRedirectsWhenSessionIsMissing() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getParameter("orderId")).thenReturn(null);
        when(request.getSession(false)).thenReturn(null);

        new GenerateInvoiceController().doGet(request, response);

        verify(response).sendRedirect("views/login.jsp");
    }
}
