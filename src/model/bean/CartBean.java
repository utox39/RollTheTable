package model.bean;

import java.io.Serializable;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/*@ nullable_by_default @*/
public class CartBean implements Serializable {
    private int id;
    //@ non_null
    /*@ spec_public @*/
    private Map<ProductBean, Integer> cart = new ConcurrentHashMap<>();

    public CartBean() {
    }

    // Getter
    /*@ public normal_behavior
      @ assignable \nothing;
      @ ensures \result == cart;
      @*/
    public Map<ProductBean, Integer> getCart() {
        return cart;
    }

    /*@ private normal_behavior
      @ assignable \nothing;
      @ ensures \result == id;
      @*/
    public int getCartId() {
        return id;
    }

    /*@ public behavior
      @ requires cart != null;
      @ ensures \result >= 0;
      @ ensures \result == cart.size();
      @ also
      @ private exceptional_behavior
      @ requires cart == null;
      @ signals_only NullPointerException;
      @*/
    public int getQuantity() {
        int quantity = cart.size();
        if (quantity < 0) {
            throw new IllegalStateException("Cart size cannot be negative");
        }
        return quantity;
    }

    // Setter
    /*@ private normal_behavior
      @ assignable this.id;
      @ ensures this.id == id;
      @*/
    public void setId(int id) {
        this.id = id;
    }

    /*@ public normal_behavior
      @ assignable this.cart;
      @ requires cart != null;
      @ ensures this.cart == cart;
      @*/
    public void setCart(Map<ProductBean, Integer> cart) {
        this.cart = cart;
    }

    /*@ public behavior
      @ requires cart != null && product != null && product.productId != null;
      @ requires (\forall ProductBean key; cart.containsKey(key);
      @       key != null && key.productId != null
      @       && cart.get(key) != null && cart.get(key) > 0);
      @ requires (\forall ProductBean key1, key2;
      @       cart.containsKey(key1) && cart.containsKey(key2) && key1 != key2;
      @       !key1.productId.equals(key2.productId));
      @ assignable cart.*;
      @ ensures (\forall ProductBean key; \old(cart.containsKey(key));
      @       cart.containsKey(key)
      @       && cart.get(key) == \old(cart.get(key))
      @          + (key.productId.equals(product.productId) ? 1 : 0));
      @ ensures (\forall ProductBean key; cart.containsKey(key);
      @       \old(cart.containsKey(key)));
      @ ensures cart.size() == \old(cart.size())
      @       + ((\exists ProductBean key; \old(cart.containsKey(key))
      @             && key.productId.equals(product.productId)) ? 0 : 1);
      @ ensures (\forall ProductBean key; cart.containsKey(key)
      @       && !\old(cart.containsKey(key)); cart.get(key) == 1);
      @*/
    public void add(ProductBean product) {
        //@ loop_writes \everything;
        for (Map.Entry<ProductBean, Integer>productEntry : this.cart.entrySet()) {
            ProductBean existingProduct = productEntry.getKey();
            Integer existingQuantity = productEntry.getValue();
            if (existingProduct != null && existingProduct.getProductId() != null
                    && existingQuantity != null
                    && existingProduct.getProductId().equals(product.getProductId())) {
                if (existingQuantity == Integer.MAX_VALUE) {
                    throw new IllegalStateException("Product quantity exceeds the maximum value");
                }
                productEntry.setValue(existingQuantity + 1);
                return;
            }
        }

        this.cart.put(product, 1);
    }

    /*@ public behavior
      @ requires cart != null && product != null && product.productId != null;
      @ requires quantity > 0;
      @ requires (\forall ProductBean key; cart.containsKey(key);
      @       key != null && key.productId != null
      @       && cart.get(key) != null && cart.get(key) > 0);
      @ requires (\forall ProductBean key1, key2;
      @       cart.containsKey(key1) && cart.containsKey(key2) && key1 != key2;
      @       !key1.productId.equals(key2.productId));
      @ assignable cart.*;
      @ ensures (\forall ProductBean key; \old(cart.containsKey(key));
      @       cart.containsKey(key)
      @       && cart.get(key) == (key.productId.equals(product.productId)
      @          ? quantity : \old(cart.get(key))));
      @ ensures (\forall ProductBean key; cart.containsKey(key);
      @       \old(cart.containsKey(key)));
      @ ensures cart.size() == \old(cart.size())
      @       + ((\exists ProductBean key; \old(cart.containsKey(key))
      @             && key.productId.equals(product.productId)) ? 0 : 1);
      @ ensures (\forall ProductBean key; cart.containsKey(key)
      @       && !\old(cart.containsKey(key)); cart.get(key) == quantity);
      @*/
    public void add(ProductBean product, int quantity) {
        //@ loop_writes \everything;
        for (Map.Entry<ProductBean, Integer>productEntry : this.cart.entrySet()) {
            ProductBean existingProduct = productEntry.getKey();
            if (existingProduct != null && existingProduct.getProductId() != null
                    && existingProduct.getProductId().equals(product.getProductId())) {
                productEntry.setValue(quantity);
                return;
            }
        }

        this.cart.put(product, quantity);
    }

    /*@ public behavior
      @ requires cart != null && product != null && product.productId != null;
      @ requires (\forall ProductBean key; cart.containsKey(key);
      @       key != null && key.productId != null
      @       && cart.get(key) != null && cart.get(key) > 0);
      @ requires (\forall ProductBean key1, key2;
      @       cart.containsKey(key1) && cart.containsKey(key2) && key1 != key2;
      @       !key1.productId.equals(key2.productId));
      @ assignable cart.*;
      @ ensures (\forall ProductBean key; \old(cart.containsKey(key))
      @       && key.productId.equals(product.productId);
      @       !cart.containsKey(key));
      @ ensures (\forall ProductBean key; \old(cart.containsKey(key))
      @       && !key.productId.equals(product.productId);
      @       cart.containsKey(key) && cart.get(key) == \old(cart.get(key)));
      @ ensures (\forall ProductBean key; cart.containsKey(key);
      @       \old(cart.containsKey(key)));
      @ ensures cart.size() == \old(cart.size())
      @       - ((\exists ProductBean key; \old(cart.containsKey(key))
      @             && key.productId.equals(product.productId)) ? 1 : 0);
      @*/
    public void remove(ProductBean product) {
        //@ loop_writes \everything;
        for (Map.Entry<ProductBean, Integer>productEntry : this.cart.entrySet()) {
            ProductBean existingProduct = productEntry.getKey();
            if (existingProduct != null && existingProduct.getProductId() != null
                    && existingProduct.getProductId().equals(product.getProductId())) {
                this.cart.remove(existingProduct);
                break;
            }
        }
    }

    /*@ public behavior
      @ requires cart != null && product != null && product.productId != null;
      @ requires (\forall ProductBean key; cart.containsKey(key);
      @       key != null && key.productId != null
      @       && cart.get(key) != null && cart.get(key) > 0);
      @ requires (\forall ProductBean key1, key2;
      @       cart.containsKey(key1) && cart.containsKey(key2) && key1 != key2;
      @       !key1.productId.equals(key2.productId));
      @ assignable cart.*;
      @ ensures (\forall ProductBean key; \old(cart.containsKey(key))
      @       && key.productId.equals(product.productId);
      @       \old(cart.get(key)) == 1
      @          ? !cart.containsKey(key)
      @          : cart.containsKey(key)
      @            && cart.get(key) == \old(cart.get(key)) - 1);
      @ ensures (\forall ProductBean key; \old(cart.containsKey(key))
      @       && !key.productId.equals(product.productId);
      @       cart.containsKey(key) && cart.get(key) == \old(cart.get(key)));
      @ ensures (\forall ProductBean key; cart.containsKey(key);
      @       \old(cart.containsKey(key)));
      @*/
    public void decreaseQuantity(ProductBean product) {
        //@ loop_writes \everything;
        for (Map.Entry<ProductBean, Integer>productEntry : this.cart.entrySet()) {
            ProductBean existingProduct = productEntry.getKey();
            Integer existingQuantity = productEntry.getValue();
            if (existingProduct != null && existingProduct.getProductId() != null
                    && existingQuantity != null && existingQuantity > 0
                    && existingProduct.getProductId().equals(product.getProductId())) {
                if (existingQuantity == 1) {
                    this.cart.remove(existingProduct);
                } else {
                    productEntry.setValue(existingQuantity - 1);
                }

                break;
            }
        }
    }

    /*@ also
      @ private behavior
      @ ensures \result != null;
      @*/
    @Override
    public String toString() {
        return "CartBean{" +
                "cart=" + cart +
                '}';
    }
}
