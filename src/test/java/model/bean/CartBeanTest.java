package model.bean;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CartBeanTest {
    private CartBean cart;

    @BeforeEach
    void setUp() {
        cart = new CartBean();
    }

    @Test
    void addNewProductStartsWithQuantityOne() {
        ProductBean product = product("book-1");

        cart.add(product);

        assertEquals(1, cart.getCart().get(product));
        assertEquals(1, cart.getQuantity());
    }

    @Test
    void emptyCartHasZeroQuantity() {
        assertEquals(0, cart.getQuantity());
    }

    @Test
    void addProductWithExistingIdIncrementsItsQuantity() {
        ProductBean original = product("book-1");
        cart.add(original);

        cart.add(product("book-1"));

        assertEquals(1, cart.getCart().size());
        assertSame(original, cart.getCart().keySet().iterator().next());
        assertEquals(2, cart.getCart().get(original));
    }

    @Test
    void addWithQuantityReplacesQuantityForExistingProductId() {
        ProductBean original = product("book-1");
        cart.add(original);

        cart.add(product("book-1"), 4);

        assertEquals(1, cart.getCart().size());
        assertEquals(4, cart.getCart().get(original));
    }

    @Test
    void addRejectsQuantityOverflow() {
        ProductBean product = product("book-1");
        cart.add(product, Integer.MAX_VALUE);

        assertThrows(IllegalStateException.class, () -> cart.add(product));

        assertEquals(Integer.MAX_VALUE, cart.getCart().get(product));
    }

    @Test
    void removeAcceptsDifferentProductBeanWithSameId() {
        ProductBean original = product("book-1");
        cart.add(original);

        cart.remove(product("book-1"));

        assertTrue(cart.getCart().isEmpty());
    }

    @Test
    void decreaseQuantityRemovesProductWhenQuantityReachesZeroUsingEquivalentBean() {
        ProductBean original = product("book-1");
        cart.add(original);

        cart.decreaseQuantity(product("book-1"));

        assertTrue(cart.getCart().isEmpty());
    }

    @Test
    void decreaseQuantityReducesQuantityWhenMoreThanOne() {
        ProductBean product = product("book-1");
        cart.add(product, 3);

        cart.decreaseQuantity(product("book-1"));

        assertEquals(2, cart.getCart().get(product));
    }

    @Test
    void decreaseQuantityDoesNotChangeZeroQuantityEntry() {
        ProductBean product = product("book-1");
        Map<ProductBean, Integer> entries = new HashMap<>();
        entries.put(product, 0);
        cart.setCart(entries);

        cart.decreaseQuantity(product("book-1"));

        assertEquals(0, cart.getCart().get(product));
    }

    @Test
    void removingProductNotInCartDoesNotChangeCart() {
        ProductBean product = product("book-1");
        cart.add(product);

        cart.remove(product("book-2"));

        assertEquals(1, cart.getCart().size());
        assertTrue(cart.getCart().containsKey(product));
        assertFalse(cart.getCart().containsKey(product("book-2")));
    }

    @Test
    void addWithQuantityStartsANewProductAtThatQuantity() {
        ProductBean product = product("book-1");

        cart.add(product, 3);

        assertEquals(3, cart.getCart().get(product));
    }

    @Test
    void setCartAndIdReplaceTheirValues() {
        ProductBean product = product("book-1");
        java.util.Map<ProductBean, Integer> replacement = new java.util.HashMap<>();
        replacement.put(product, 2);

        cart.setId(9);
        cart.setCart(replacement);

        assertEquals(9, cart.getCartId());
        assertSame(replacement, cart.getCart());
        assertTrue(cart.toString().contains("book-1"));
    }

    @Test
    void decreasingQuantityForMissingProductDoesNothing() {
        ProductBean existing = product("book-1");
        cart.add(existing, 2);

        cart.decreaseQuantity(product("book-2"));

        assertEquals(2, cart.getCart().get(existing));
    }

    @Test
    void cartOperationsSafelySkipMalformedEntries() {
        Map<ProductBean, Integer> entries = new HashMap<>();
        ProductBean missingId = product(null);
        ProductBean missingQuantity = product("missing-quantity");
        ProductBean zeroQuantity = product("zero-quantity");
        ProductBean negativeQuantity = product("negative-quantity");
        entries.put(null, 4);
        entries.put(missingId, 3);
        entries.put(missingQuantity, null);
        entries.put(zeroQuantity, 0);
        entries.put(negativeQuantity, -1);
        cart.setCart(entries);

        ProductBean book = product("book-1");
        cart.add(book);
        cart.add(product("book-1"), 3);
        cart.remove(product("not-in-cart"));
        cart.decreaseQuantity(product("not-in-cart"));
        cart.decreaseQuantity(book);

        assertEquals(2, cart.getCart().get(book));
        assertEquals(6, cart.getCart().size());
        assertEquals(0, cart.getCart().get(zeroQuantity));
        assertEquals(-1, cart.getCart().get(negativeQuantity));
    }

    private ProductBean product(String id) {
        ProductBean product = new ProductBean();
        product.setProductId(id);
        return product;
    }
}
