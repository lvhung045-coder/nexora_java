<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ include file="/includes/admin/adminHeader.jsp" %>

<c:url var="exportUrl" value="/admin/reviews">
    <c:param name="action" value="export"/>
    <c:if test="${not empty selectedStar}"><c:param name="star" value="${selectedStar}"/></c:if>
    <c:if test="${not empty selectedProductId}"><c:param name="productId" value="${selectedProductId}"/></c:if>
    <c:if test="${not empty keyword}"><c:param name="q" value="${keyword}"/></c:if>
</c:url>

<div class="admin-topbar">
    <h1><i class="fas fa-star" style="color:#D4AF37;margin-right:10px;"></i>Quản lý Đánh giá Sản phẩm</h1>
    <a href="${exportUrl}" class="btn-nx btn-gold">
        <i class="fas fa-file-excel"></i> Xuất file Excel (.xlsx)
    </a>
</div>

<div class="row-stats">
    <div class="stat-card">
        <div class="stat-icon gold"><i class="fas fa-comments"></i></div>
        <div class="stat-info"><h3>${totalReviews}</h3><p>Tổng đánh giá</p></div>
    </div>
    <div class="stat-card">
        <div class="stat-icon blue"><i class="fas fa-star-half-alt"></i></div>
        <div class="stat-info"><h3>${avgStar} / 5</h3><p>Điểm trung bình</p></div>
    </div>
    <div class="stat-card">
        <div class="stat-icon green"><i class="fas fa-award"></i></div>
        <div class="stat-info"><h3>${fiveStarCount}</h3><p>Đánh giá 5 sao</p></div>
    </div>
    <div class="stat-card">
        <div class="stat-icon red"><i class="fas fa-exclamation-circle"></i></div>
        <div class="stat-info"><h3>${lowStarCount}</h3><p>Đánh giá 1 - 2 sao</p></div>
    </div>
</div>

<div class="card-box">
    <form action="${pageContext.request.contextPath}/admin/reviews" method="GET"
          class="reviews-filter-form"
          style="display:grid;grid-template-columns:2fr 1fr 2fr auto auto;gap:12px;align-items:end;">
        <div class="admin-form-group" style="margin-bottom:0;">
            <label>Sản phẩm</label>
            <select name="productId" style="background:#161616;">
                <option value="">-- Tất cả sản phẩm --</option>
                <c:forEach var="p" items="${products}">
                    <option value="${p.productId}" ${selectedProductId == p.productId ? 'selected' : ''}>
                        <c:out value="${p.productName}"/>
                    </option>
                </c:forEach>
            </select>
        </div>
        <div class="admin-form-group" style="margin-bottom:0;">
            <label>Số sao</label>
            <select name="star" style="background:#161616;">
                <option value="">-- Tất cả --</option>
                <option value="5" ${selectedStar == 5 ? 'selected' : ''}>5 sao</option>
                <option value="4" ${selectedStar == 4 ? 'selected' : ''}>4 sao</option>
                <option value="3" ${selectedStar == 3 ? 'selected' : ''}>3 sao</option>
                <option value="2" ${selectedStar == 2 ? 'selected' : ''}>2 sao</option>
                <option value="1" ${selectedStar == 1 ? 'selected' : ''}>1 sao</option>
            </select>
        </div>
        <div class="admin-form-group" style="margin-bottom:0;">
            <label>Từ khóa bình luận / khách hàng</label>
            <input type="text" name="q" value="<c:out value='${keyword}'/>" placeholder="Nhập tên khách, sản phẩm hoặc nội dung...">
        </div>
        <button type="submit" class="btn-nx btn-outline" style="height:40px;">
            <i class="fas fa-filter"></i> Lọc
        </button>
        <a href="${pageContext.request.contextPath}/admin/reviews" class="btn-nx btn-outline" style="height:40px;">
            <i class="fas fa-redo"></i> Đặt lại
        </a>
    </form>
</div>

<div class="card-box">
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:14px;">
        <div class="card-box-title" style="margin-bottom:0;">
            <i class="fas fa-list"></i> Danh sách bình luận đánh giá (${totalReviews})
        </div>
        <a href="${exportUrl}" class="btn-nx btn-outline" style="padding:7px 14px;font-size:0.78rem;">
            <i class="fas fa-download"></i> Tải Excel theo bộ lọc hiện tại
        </a>
    </div>
    <div style="overflow-x:auto;">
        <table class="admin-table">
            <thead>
                <tr>
                    <th>ID</th>
                    <th>Sản phẩm</th>
                    <th>Khách hàng</th>
                    <th>Số sao</th>
                    <th>Nội dung bình luận</th>
                    <th>Ngày đánh giá</th>
                    <th>Thao tác</th>
                </tr>
            </thead>
            <tbody>
                <c:choose>
                    <c:when test="${not empty reviews}">
                        <c:forEach var="r" items="${reviews}">
                            <tr>
                                <td style="color:#555;">#${r.id}</td>
                                <td style="color:#F5F0E8;font-weight:600;max-width:220px;">
                                    <a href="${pageContext.request.contextPath}/product?id=${r.productId}" target="_blank"
                                       style="color:#F5F0E8;text-decoration:none;">
                                        <c:choose>
                                            <c:when test="${not empty r.productName}"><c:out value="${r.productName}"/></c:when>
                                            <c:otherwise>SP #${r.productId}</c:otherwise>
                                        </c:choose>
                                    </a>
                                </td>
                                <td>
                                    <div style="font-weight:600;color:#E8E8E8;">
                                        <c:choose>
                                            <c:when test="${not empty r.fullname}"><c:out value="${r.fullname}"/></c:when>
                                            <c:otherwise>Khách #${r.userId}</c:otherwise>
                                        </c:choose>
                                    </div>
                                    <c:if test="${not empty r.email}">
                                        <div style="font-size:0.75rem;color:#666;"><c:out value="${r.email}"/></div>
                                    </c:if>
                                </td>
                                <td style="white-space:nowrap;">
                                    <span style="color:#D4AF37;">
                                        <c:forEach begin="1" end="${r.star}">&#9733;</c:forEach>
                                    </span>
                                    <span style="color:#666;font-size:0.78rem;margin-left:4px;">(${r.star}/5)</span>
                                </td>
                                <td style="max-width:360px;line-height:1.5;"><c:out value="${r.content}"/></td>
                                <td style="color:#666;font-size:0.8rem;white-space:nowrap;">
                                    <c:if test="${not empty r.createdAt}">
                                        <fmt:formatDate value="${r.createdAt}" pattern="dd/MM/yyyy HH:mm"/>
                                    </c:if>
                                </td>
                                <td>
                                    <a href="${pageContext.request.contextPath}/admin/reviews?action=delete&id=${r.id}"
                                       class="btn-nx btn-red" style="padding:6px 12px;font-size:0.75rem;"
                                       onclick="return confirm('Xóa bình luận đánh giá này?')">
                                        <i class="fas fa-trash"></i>
                                    </a>
                                </td>
                            </tr>
                        </c:forEach>
                    </c:when>
                    <c:otherwise>
                        <tr>
                            <td colspan="7" style="text-align:center;padding:30px;color:#555;">
                                Không có bình luận đánh giá nào phù hợp.
                            </td>
                        </tr>
                    </c:otherwise>
                </c:choose>
            </tbody>
        </table>
    </div>
</div>

<style>
@media(max-width:992px){.reviews-filter-form{grid-template-columns:1fr!important;}}
</style>
<%@ include file="/includes/admin/adminFooter.jsp" %>
