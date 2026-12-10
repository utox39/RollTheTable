package control;

import model.bean.CustomerBean;
import model.dao.CustomerDAO;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import util.HashUtil;

import javax.servlet.RequestDispatcher;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LoginControllerTest {
    @Test
    void blankCredentialsReturnToLoginForm() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(request.getParameter("login")).thenReturn("  ");
        when(request.getParameter("password")).thenReturn("secret");
        when(request.getRequestDispatcher("/views/login.jsp")).thenReturn(dispatcher);

        new LoginController().doPost(request, response);

        verify(dispatcher).forward(request, response);
    }

    @Test
    void invalidCredentialsSetAnErrorAndReturnToLoginForm() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(request.getParameter("login")).thenReturn("ada");
        when(request.getParameter("password")).thenReturn("wrong");
        when(request.getRequestDispatcher("/views/login.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<CustomerDAO> ignored = mockConstruction(
                CustomerDAO.class,
                (dao, context) -> when(dao.authenticate(
                        "ada",
                        HashUtil.hashToHexString(HashUtil.digest("wrong"))
                )).thenReturn(null))) {
            new LoginController().doPost(request, response);
        }

        verify(request).setAttribute("loginError", "Username o Password incorrette.");
        verify(dispatcher).forward(request, response);
    }

    @Test
    void successfulLoginReplacesSessionAndRemovesPasswordHash() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession oldSession = mock(HttpSession.class);
        HttpSession newSession = mock(HttpSession.class);
        CustomerBean customer = new CustomerBean();
        customer.setPswHash("secret-hash");
        when(request.getParameter("login")).thenReturn("ada");
        when(request.getParameter("password")).thenReturn("secret");
        when(request.getSession()).thenReturn(oldSession);
        when(request.getSession(true)).thenReturn(newSession);
        when(request.getContextPath()).thenReturn("/shop");
        when(oldSession.getAttribute("cart")).thenReturn(null);

        try (MockedConstruction<CustomerDAO> ignored = mockConstruction(
                CustomerDAO.class,
                (dao, context) -> when(dao.authenticate(
                        "ada",
                        HashUtil.hashToHexString(HashUtil.digest("secret"))
                )).thenReturn(customer))) {
            new LoginController().doPost(request, response);
        }

        assertEquals("", customer.getPswHash());
        verify(oldSession).removeAttribute("loggedUser");
        verify(oldSession).invalidate();
        verify(newSession).setAttribute("loggedUser", customer);
        verify(response).sendRedirect("/shop/");
    }
}
