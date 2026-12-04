package com.nexora.servlet.admin;

import com.nexora.dao.ProductDAO;
import com.nexora.dao.ReviewDAO;
import com.nexora.model.Review;
import com.nexora.util.ExcelExporter;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.OutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * AdminReviewServlet - Quản lý bình luận đánh giá sản phẩm và xuất file Excel (.xlsx)
 */
@WebServlet("/admin/reviews")
public class AdminReviewServlet extends HttpServlet {
    private ReviewDAO reviewDAO;
    private ProductDAO productDAO;

    @Override
    public void init() {
        reviewDAO = new ReviewDAO();
        productDAO = new ProductDAO();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String action = req.getParameter("action");
        Integer starFilter = parseOptionalInt(req.getParameter("star"));
        Integer productIdFilter = parseOptionalInt(req.getParameter("productId"));
        String keyword = req.getParameter("q");

        if ("export".equals(action)) {
            List<Review> reviews = reviewDAO.getAllForAdmin(starFilter, productIdFilter, keyword);
            byte[] xlsxBytes = ExcelExporter.exportReviews(reviews);

            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String filename = "danh_gia_san_pham_" + timestamp + ".xlsx";

            resp.reset();
            resp.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            resp.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
            resp.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
            resp.setContentLength(xlsxBytes.length);

            try (OutputStream out = resp.getOutputStream()) {
                out.write(xlsxBytes);
                out.flush();
            }
            return;
        }

        if ("delete".equals(action)) {
            Integer id = parseOptionalInt(req.getParameter("id"));
            if (id != null && reviewDAO.delete(id)) {
                setToast(req.getSession(), "success", "Đã xóa", "Đánh giá #" + id + " đã được xóa.");
            } else {
                setToast(req.getSession(), "error", "Thất bại", "Không tìm thấy đánh giá để xóa.");
            }
            resp.sendRedirect(req.getContextPath() + "/admin/reviews");
            return;
        }

        List<Review> reviews = reviewDAO.getAllForAdmin(starFilter, productIdFilter, keyword);

        long starSum = 0;
        int fiveStarCount = 0;
        int lowStarCount = 0;
        for (Review r : reviews) {
            starSum += r.getStar();
            if (r.getStar() == 5) fiveStarCount++;
            if (r.getStar() <= 2) lowStarCount++;
        }
        double avgStar = reviews.isEmpty() ? 0.0 : (double) starSum / reviews.size();

        req.setAttribute("reviews", reviews);
        req.setAttribute("products", productDAO.getAll());
        req.setAttribute("selectedStar", starFilter);
        req.setAttribute("selectedProductId", productIdFilter);
        req.setAttribute("keyword", keyword != null ? keyword : "");
        req.setAttribute("totalReviews", reviews.size());
        req.setAttribute("avgStar", String.format("%.1f", avgStar));
        req.setAttribute("fiveStarCount", fiveStarCount);
        req.setAttribute("lowStarCount", lowStarCount);

        req.getRequestDispatcher("/views/admin/reviews.jsp").forward(req, resp);
    }

    private Integer parseOptionalInt(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void setToast(HttpSession s, String type, String title, String msg) {
        s.setAttribute("toast_type", type);
        s.setAttribute("toast_title", title);
        s.setAttribute("toast_msg", msg);
    }
}
