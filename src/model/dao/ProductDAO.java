package model.dao;

import db.DatabaseConnectionPool;
import model.idao.ProductModel;
import model.bean.ProductBean;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ProductDAO implements ProductModel {
    public synchronized List<ProductBean> searchProduct(String query) throws SQLException {
        List<ProductBean> results = new ArrayList<>();
        Connection connection = null;
        PreparedStatement ps = null;

        String researchQuery = "SELECT product_id, name FROM product WHERE " +
                "((name LIKE ?)) OR ((vendor LIKE ?)) OR ((category LIKE ?))";

        try {
            connection = DatabaseConnectionPool.getConnection();
            ps = connection.prepareStatement(researchQuery);
            ps.setString(1, "%" + query + "%");
            ps.setString(2, "%" + query + "%");
            ps.setString(3, "%" + query + "%");

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                ProductBean p = new ProductBean();
                p.setProductId(String.valueOf(rs.getInt("product_id")));
                p.setName(rs.getString("name"));
                results.add(p);
            }
        } finally {
            if (ps != null) {
                ps.close();
            }

            DatabaseConnectionPool.releaseConnection(connection);
        }
        return results;
    }

    @Override
    public synchronized ProductBean doRetrieveById(String id) throws SQLException {
        Connection connection = null;
        ProductBean productBean = null;

        PreparedStatement preparedStatement = null;
        String sql = "SELECT product_id, name, category, purchase_price, barcode, sale_price, description, " +
                "stock_quantity, discount, minimum_age, vendor, iva, images_path, sale_status " +
                "FROM product WHERE product_id = ?";

        try {
            connection = DatabaseConnectionPool.getConnection();
            preparedStatement = connection.prepareStatement(sql);

            try {
                preparedStatement.setInt(1, Integer.parseInt(id));
            } catch (NumberFormatException e) {
                throw new SQLException("Invalid product id: " + id, e);
            }

            ResultSet resultSet = preparedStatement.executeQuery();
            if (resultSet.next()) {
                productBean = new ProductBean();
                productBean.setProductId(resultSet.getString("product_id"));
                productBean.setName(resultSet.getString("name"));
                productBean.setCategory(resultSet.getString("category"));
                productBean.setPurchasePrice(resultSet.getDouble("purchase_price"));
                productBean.setBarcode(resultSet.getString("barcode"));
                productBean.setSalePrice(resultSet.getDouble("sale_price"));
                productBean.setDescription(resultSet.getString("description"));
                productBean.setStockQuantity(resultSet.getInt("stock_quantity"));
                productBean.setDiscount(resultSet.getDouble("discount"));
                productBean.setMinimumAge(resultSet.getInt("minimum_age"));
                productBean.setVendor(resultSet.getString("vendor"));
                productBean.setIva(resultSet.getDouble("iva"));
                productBean.setImagesPath(resultSet.getString("images_path"));

                productBean.setSalesStatus(ProductBean.SaleStatus.valueOf(resultSet.getString("sale_status").toUpperCase()));
            }
        } finally {
            if (preparedStatement != null) {
                preparedStatement.close();
            }
            DatabaseConnectionPool.releaseConnection(connection);
        }

        return productBean;
    }

    @Override
    public synchronized List<ProductBean> doRetriveAll() throws SQLException {
        Connection connection = null;

        List<ProductBean> products = null;

        PreparedStatement preparedStatement = null;
        String sql = "SELECT product_id, name, category, purchase_price, barcode, sale_price, description, " +
                "stock_quantity, discount, minimum_age, vendor, iva, images_path, sale_status " +
                "FROM product";

        try {
            connection = DatabaseConnectionPool.getConnection();
            products = new ArrayList<>();

            preparedStatement = connection.prepareStatement(sql);
            ResultSet resultSet = preparedStatement.executeQuery();

            while (resultSet.next()) {
                ProductBean productBean = new ProductBean();
                productBean.setProductId(resultSet.getString("product_id"));
                productBean.setName(resultSet.getString("name"));
                productBean.setCategory(resultSet.getString("category"));
                productBean.setPurchasePrice(resultSet.getDouble("purchase_price"));
                productBean.setBarcode(resultSet.getString("barcode"));
                productBean.setSalePrice(resultSet.getDouble("sale_price"));
                productBean.setDescription(resultSet.getString("description"));
                productBean.setStockQuantity(resultSet.getInt("stock_quantity"));
                productBean.setDiscount(resultSet.getDouble("discount"));
                productBean.setMinimumAge(resultSet.getInt("minimum_age"));
                productBean.setVendor(resultSet.getString("vendor"));
                productBean.setIva(resultSet.getDouble("iva"));
                productBean.setImagesPath(resultSet.getString("images_path"));

                productBean.setSalesStatus(ProductBean.SaleStatus.valueOf(resultSet.getString("sale_status").toUpperCase()));

                products.add(productBean);
            }

        } finally {
            if (preparedStatement != null) {
                preparedStatement.close();
            }
            DatabaseConnectionPool.releaseConnection(connection);
        }

        return products;
    }

    @Override
    public synchronized void doSave(ProductBean productBean) throws SQLException {
        Connection connection = null;
        PreparedStatement preparedStatement = null;

        String sql = "INSERT INTO product" +
                "(name, purchase_price, iva, sale_price, images_path, description, vendor, stock_quantity, " +
                "discount, category, minimum_age, barcode, sale_status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try {
            connection = DatabaseConnectionPool.getConnection();
            preparedStatement = connection.prepareStatement(sql);

            preparedStatement.setString(1, productBean.getName());
            preparedStatement.setDouble(2, productBean.getPurchasePrice());
            preparedStatement.setDouble(3, productBean.getIva());
            preparedStatement.setDouble(4, productBean.getSalePrice());
            preparedStatement.setString(5, productBean.getImagesPath());
            preparedStatement.setString(6, productBean.getDescription());
            preparedStatement.setString(7, productBean.getVendor());
            preparedStatement.setInt(8, productBean.getStockQuantity());
            preparedStatement.setDouble(9, productBean.getDiscount());
            preparedStatement.setString(10, productBean.getCategory());
            preparedStatement.setInt(11, productBean.getMinimumAge());
            preparedStatement.setString(12, productBean.getBarcode());
            preparedStatement.setString(13, productBean.getSalesStatus().toString());

            preparedStatement.executeUpdate();
            connection.commit();
        } finally {
            if (preparedStatement != null) {
                preparedStatement.close();
            }

            DatabaseConnectionPool.releaseConnection(connection);
        }
    }

    @Override
    public synchronized void doUpdate(ProductBean productBean, int productId) throws SQLException {
        Connection connection = null;
        PreparedStatement preparedStatement = null;

        String sql = "UPDATE product " +
                "SET name = ?, purchase_price = ?, iva = ?, barcode = ?, sale_price = ?, images_path = ?, description = ?, vendor = ?, stock_quantity = ?, " +
                "discount = ?, category = ?, minimum_age = ?, barcode = ?, sale_status = ? " +
                "WHERE product_id = ?";

        try {
            connection = DatabaseConnectionPool.getConnection();
            preparedStatement = connection.prepareStatement(sql);

            preparedStatement.setString(1, productBean.getName());
            preparedStatement.setDouble(2, productBean.getPurchasePrice());
            preparedStatement.setDouble(3, productBean.getIva());
            preparedStatement.setString(4, productBean.getBarcode());
            preparedStatement.setDouble(5, productBean.getSalePrice());
            preparedStatement.setString(6, productBean.getImagesPath());
            preparedStatement.setString(7, productBean.getDescription());
            preparedStatement.setString(8, productBean.getVendor());
            preparedStatement.setInt(9, productBean.getStockQuantity());
            preparedStatement.setDouble(10, productBean.getDiscount());
            preparedStatement.setString(11, productBean.getCategory());
            preparedStatement.setInt(12, productBean.getMinimumAge());
            preparedStatement.setString(13, productBean.getBarcode());
            preparedStatement.setString(14, productBean.getSalesStatus().toString().toLowerCase());
            preparedStatement.setInt(15, productId);

            preparedStatement.executeUpdate();
            connection.commit();
        } finally {
            if (preparedStatement != null) {
                preparedStatement.close();
            }

            DatabaseConnectionPool.releaseConnection(connection);
        }
    }

    @Override
    public synchronized void doDelete(int id) throws SQLException {
        Connection connection = null;
        PreparedStatement preparedStatement = null;

        String sql = "DELETE FROM product WHERE product_id = ?";

        try {
            connection = DatabaseConnectionPool.getConnection();
            preparedStatement = connection.prepareStatement(sql);
            preparedStatement.setInt(1, id);

            preparedStatement.executeUpdate();
            connection.commit();
        } finally {
            if (preparedStatement != null) {
                preparedStatement.close();
            }

            DatabaseConnectionPool.releaseConnection(connection);
        }
    }

    public synchronized List<ProductBean> retrieveDiscountedProducts() throws SQLException {
        List<ProductBean> discountedProducts = new ArrayList<>();
        Connection connection = null;
        PreparedStatement preparedStatement = null;

        String sql = "SELECT product_id, `name`, category, purchase_price, barcode, sale_price, description, " +
                "stock_quantity, discount, minimum_age, vendor, iva, images_path, sale_status " +
                "FROM product WHERE discount > 0.0";

        try {
            connection = DatabaseConnectionPool.getConnection();
            preparedStatement = connection.prepareStatement(sql);

            ResultSet resultSet = preparedStatement.executeQuery();
            while (resultSet.next()) {
                ProductBean productBean = new ProductBean();
                productBean.setProductId(resultSet.getString("product_id"));
                productBean.setName(resultSet.getString("name"));
                productBean.setCategory(resultSet.getString("category"));
                productBean.setPurchasePrice(resultSet.getDouble("purchase_price"));
                productBean.setBarcode(resultSet.getString("barcode"));
                productBean.setSalePrice(resultSet.getDouble("sale_price"));
                productBean.setDescription(resultSet.getString("description"));
                productBean.setStockQuantity(resultSet.getInt("stock_quantity"));
                productBean.setDiscount(resultSet.getDouble("discount"));
                productBean.setMinimumAge(resultSet.getInt("minimum_age"));
                productBean.setVendor(resultSet.getString("vendor"));
                productBean.setIva(resultSet.getDouble("iva"));
                productBean.setImagesPath(resultSet.getString("images_path"));
                productBean.setSalesStatus(ProductBean.SaleStatus.valueOf(
                        resultSet.getString("sale_status").toUpperCase()
                ));

                discountedProducts.add(productBean);
            }
        } finally {
            if (preparedStatement != null) {
                preparedStatement.close();
            }
            DatabaseConnectionPool.releaseConnection(connection);
        }

        return discountedProducts;
    }

    public synchronized List<ProductBean> retrieveLatestProducts() throws SQLException {
        List<ProductBean> latestProducts = new ArrayList<>();
        Connection connection = null;
        PreparedStatement preparedStatement = null;

        String retrieveLatestProductsQuery = "SELECT product_id, `name`, category, purchase_price, barcode, sale_price, description, " +
                "stock_quantity, discount, minimum_age, vendor, iva, images_path, sale_status " +
                "FROM product ORDER BY product_id DESC LIMIT 5";

        try {
            connection = DatabaseConnectionPool.getConnection();
            preparedStatement = connection.prepareStatement(retrieveLatestProductsQuery);

            ResultSet resultSet = preparedStatement.executeQuery();
            while (resultSet.next()) {
                ProductBean productBean = new ProductBean();
                productBean.setProductId(resultSet.getString("product_id"));
                productBean.setName(resultSet.getString("name"));
                productBean.setCategory(resultSet.getString("category"));
                productBean.setPurchasePrice(resultSet.getDouble("purchase_price"));
                productBean.setBarcode(resultSet.getString("barcode"));
                productBean.setSalePrice(resultSet.getDouble("sale_price"));
                productBean.setDescription(resultSet.getString("description"));
                productBean.setStockQuantity(resultSet.getInt("stock_quantity"));
                productBean.setDiscount(resultSet.getDouble("discount"));
                productBean.setMinimumAge(resultSet.getInt("minimum_age"));
                productBean.setVendor(resultSet.getString("vendor"));
                productBean.setIva(resultSet.getDouble("iva"));
                productBean.setImagesPath(resultSet.getString("images_path"));
                productBean.setSalesStatus(ProductBean.SaleStatus.valueOf(
                        resultSet.getString("sale_status").toUpperCase()
                ));

                latestProducts.add(productBean);
            }
        } finally {
            if (preparedStatement != null) {
                preparedStatement.close();
            }

            DatabaseConnectionPool.releaseConnection(connection);
        }

        return latestProducts;
    }

    public synchronized List<ProductBean> retrieveMostPurchasedProducts() throws SQLException {
        List<ProductBean> mostPurchasedProducts = new ArrayList<>();

        Connection connection = null;
        PreparedStatement preparedStatement = null;

        String retrieveMostPurchasedProductsQuery = "SELECT product_id FROM purchase_items " +
                "GROUP BY product_id " +
                "ORDER BY SUM(quantity) DESC " +
                "LIMIT 10";

        try {
            connection = DatabaseConnectionPool.getConnection();
            preparedStatement = connection.prepareStatement(retrieveMostPurchasedProductsQuery);
            ResultSet resultSet = preparedStatement.executeQuery();
            while (resultSet.next()) {
                ProductBean productBean;
                int productId = resultSet.getInt("product_id");

                productBean = doRetrieveById(String.valueOf(productId));
                mostPurchasedProducts.add(productBean);
            }
        } finally {
            if (preparedStatement != null) {
                preparedStatement.close();
            }

            DatabaseConnectionPool.releaseConnection(connection);
        }

        return mostPurchasedProducts;
    }

}
