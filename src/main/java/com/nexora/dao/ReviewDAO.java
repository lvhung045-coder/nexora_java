package com.nexora.dao;

import com.nexora.db.DBUtil;
import com.nexora.model.Review;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ReviewDAO {
    public List<Review> getByProduct(int productId) {
        List<Review> list = new ArrayList<>();
        String sql = "SELECT d.*, n.fullname FROM danhgia d JOIN nguoidung n ON d.user_id=n.user_id WHERE d.product_id=? ORDER BY d.id DESC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public boolean addReview(int productId, int userId, int star, String content) {
        String sql = "INSERT INTO danhgia (product_id, user_id, star, content) VALUES (?,?,?,?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ps.setInt(2, userId);
            ps.setInt(3, star);
            ps.setString(4, content);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public List<Review> getAll() {
        return getAllForAdmin(null, null, null);
    }

    /**
     * Lấy danh sách đánh giá kèm thông tin sản phẩm & khách hàng cho trang quản trị và xuất Excel.
     */
    public List<Review> getAllForAdmin(Integer star, Integer productId, String keyword) {
        List<Review> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT d.*, n.fullname, n.email, p.product_name " +
            "FROM danhgia d " +
            "LEFT JOIN nguoidung n ON d.user_id = n.user_id " +
            "LEFT JOIN products p ON d.product_id = p.product_id " +
            "WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();

        if (star != null && star >= 1 && star <= 5) {
            sql.append(" AND d.star = ?");
            params.add(star);
        }
        if (productId != null && productId > 0) {
            sql.append(" AND d.product_id = ?");
            params.add(productId);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            String like = "%" + keyword.trim() + "%";
            sql.append(" AND (n.fullname LIKE ? OR n.email LIKE ? OR p.product_name LIKE ? OR d.content LIKE ?)");
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        sql.append(" ORDER BY d.id DESC");

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public boolean delete(int id) {
        String sql = "DELETE FROM danhgia WHERE id=?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public int count() {
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM danhgia");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }

    private Review mapRow(ResultSet rs) throws SQLException {
        Review r = new Review();
        r.setId(rs.getInt("id"));
        r.setProductId(rs.getInt("product_id"));
        r.setUserId(rs.getInt("user_id"));
        r.setStar(rs.getInt("star"));
        r.setContent(rs.getString("content"));
        r.setCreatedAt(rs.getTimestamp("created_at"));
        try { r.setFullname(rs.getString("fullname")); } catch (SQLException ignored) {}
        try { r.setEmail(rs.getString("email")); } catch (SQLException ignored) {}
        try { r.setProductName(rs.getString("product_name")); } catch (SQLException ignored) {}
        return r;
    }
}